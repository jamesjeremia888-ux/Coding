package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.NumerologyEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RitualRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeIntentions(userId: String): Flow<List<Intention>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/intentions"
        emitAll(
            db.collection("users").document(uid).collection("intentions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Intention::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRitualLogs(userId: String): Flow<List<RitualLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/ritual_logs"
        emitAll(
            db.collection("users").document(uid).collection("ritual_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RitualLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Seeker" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "strictTypingMode" to false,
                    "totalRepetitions" to 0L,
                    "completedCycles" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStrictTypingMode(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "strictTypingMode" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createIntention(
        userId: String,
        title: String,
        category: IntentionCategory,
        targetDays: Long,
        makeActive: Boolean,
        existingIntentions: List<Intention>
    ): Result<String> {
        var docPath = "users/$userId/intentions"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(180)
            require(safeTitle.isNotEmpty()) { "Intention text cannot be empty." }
            val safeTargetDays = targetDays.coerceIn(1L, 369L)
            val root = NumerologyEngine.analyzeText(safeTitle).digitalRoot.toLong().coerceIn(1L, 9L)

            val intentionsCol = db.collection("users").document(uid).collection("intentions")
            val newDocRef = intentionsCol.document()
            docPath = newDocRef.path

            val batch = db.batch()
            if (makeActive) {
                existingIntentions.filter { it.activeFlag }.forEach { other ->
                    batch.update(
                        intentionsCol.document(other.id),
                        mapOf(
                            "activeFlag" to false,
                            "archivedFlag" to other.archivedFlag,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "category" to category.name,
                "digitalRoot" to root,
                "activeFlag" to makeActive,
                "archivedFlag" to false,
                "targetDays" to safeTargetDays,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(newDocRef, payload)
            batch.commit().await()
            Result.success(newDocRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateIntentionDetails(
        userId: String,
        intentionId: String,
        title: String,
        category: IntentionCategory,
        targetDays: Long
    ): Result<Unit> {
        val docPath = "users/$userId/intentions/$intentionId"
        return try {
            val uid = requireUserId(userId)
            require(intentionId.isNotBlank()) { "Intention ID must not be blank." }
            val safeTitle = title.trim().take(180)
            require(safeTitle.isNotEmpty()) { "Intention text cannot be empty." }
            val safeTargetDays = targetDays.coerceIn(1L, 369L)
            val root = NumerologyEngine.analyzeText(safeTitle).digitalRoot.toLong().coerceIn(1L, 9L)

            db.collection("users").document(uid)
                .collection("intentions").document(intentionId)
                .update(
                    mapOf(
                        "title" to safeTitle,
                        "category" to category.name,
                        "digitalRoot" to root,
                        "targetDays" to safeTargetDays,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setActiveIntention(
        userId: String,
        intentionId: String,
        allIntentions: List<Intention>
    ): Result<Unit> {
        val docPath = "users/$userId/intentions/$intentionId"
        return try {
            val uid = requireUserId(userId)
            require(intentionId.isNotBlank()) { "Intention ID must not be blank." }
            val intentionsCol = db.collection("users").document(uid).collection("intentions")
            val batch = db.batch()
            allIntentions.forEach { item ->
                val shouldBeActive = item.id == intentionId
                val shouldBeArchived = if (shouldBeActive) false else item.archivedFlag
                if (item.activeFlag != shouldBeActive || item.archivedFlag != shouldBeArchived) {
                    batch.update(
                        intentionsCol.document(item.id),
                        mapOf(
                            "activeFlag" to shouldBeActive,
                            "archivedFlag" to shouldBeArchived,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setArchivedIntention(
        userId: String,
        intentionId: String,
        archived: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/intentions/$intentionId"
        return try {
            val uid = requireUserId(userId)
            require(intentionId.isNotBlank()) { "Intention ID must not be blank." }
            db.collection("users").document(uid)
                .collection("intentions").document(intentionId)
                .update(
                    mapOf(
                        "activeFlag" to false,
                        "archivedFlag" to archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteIntention(userId: String, intentionId: String): Result<Unit> {
        val docPath = "users/$userId/intentions/$intentionId"
        return try {
            val uid = requireUserId(userId)
            require(intentionId.isNotBlank()) { "Intention ID must not be blank." }
            db.collection("users").document(uid)
                .collection("intentions").document(intentionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordRepetition(
        userId: String,
        displayName: String,
        intention: Intention,
        dateKey: String,
        phase: RitualPhase,
        currentLog: RitualLog?
    ): Result<Boolean> {
        val logId = "${dateKey}_${intention.id}"
        val docPath = "users/$userId/ritual_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(intention.id.isNotBlank()) { "Intention ID must not be blank." }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid dateKey format." }

            val curMorning = (currentLog?.morningCount ?: 0L).coerceIn(0L, 3L)
            val curAfternoon = (currentLog?.afternoonCount ?: 0L).coerceIn(0L, 6L)
            val curEvening = (currentLog?.eveningCount ?: 0L).coerceIn(0L, 9L)

            val newMorning = if (phase == RitualPhase.MORNING) (curMorning + 1L).coerceAtMost(3L) else curMorning
            val newAfternoon = if (phase == RitualPhase.AFTERNOON) (curAfternoon + 1L).coerceAtMost(6L) else curAfternoon
            val newEvening = if (phase == RitualPhase.EVENING) (curEvening + 1L).coerceAtMost(9L) else curEvening

            if (newMorning == curMorning && newAfternoon == curAfternoon && newEvening == curEvening) {
                return Result.success(false)
            }

            // Ensure profile document exists before batch incrementing stats
            ensureUserProfile(uid, displayName).getOrThrow()

            val wasCompleted = currentLog?.completedFlag == true
            val nowCompleted = newMorning == 3L && newAfternoon == 6L && newEvening == 9L
            val cycleDelta = if (!wasCompleted && nowCompleted) 1L else 0L

            val userRef = db.collection("users").document(uid)
            val logRef = userRef.collection("ritual_logs").document(logId)

            val batch = db.batch()
            if (currentLog == null) {
                val safeTitle = intention.title.trim().take(180).ifBlank { "Intention" }
                batch.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "intentionId" to intention.id,
                        "intentionTitle" to safeTitle,
                        "dateKey" to dateKey,
                        "morningCount" to newMorning,
                        "afternoonCount" to newAfternoon,
                        "eveningCount" to newEvening,
                        "reflectionNote" to "",
                        "completedFlag" to nowCompleted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    logRef,
                    mapOf(
                        "morningCount" to newMorning,
                        "afternoonCount" to newAfternoon,
                        "eveningCount" to newEvening,
                        "completedFlag" to nowCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.update(
                userRef,
                mapOf(
                    "totalRepetitions" to FieldValue.increment(1L),
                    "completedCycles" to FieldValue.increment(cycleDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(nowCompleted && !wasCompleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveReflectionNote(
        userId: String,
        intention: Intention,
        dateKey: String,
        note: String,
        currentLog: RitualLog?
    ): Result<Unit> {
        val logId = "${dateKey}_${intention.id}"
        val docPath = "users/$userId/ritual_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(intention.id.isNotBlank()) { "Intention ID must not be blank." }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid dateKey format." }
            val safeNote = note.trim().take(500)

            val logRef = db.collection("users").document(uid)
                .collection("ritual_logs").document(logId)

            if (currentLog == null) {
                val safeTitle = intention.title.trim().take(180).ifBlank { "Intention" }
                logRef.set(
                    mapOf(
                        "userId" to uid,
                        "intentionId" to intention.id,
                        "intentionTitle" to safeTitle,
                        "dateKey" to dateKey,
                        "morningCount" to 0L,
                        "afternoonCount" to 0L,
                        "eveningCount" to 0L,
                        "reflectionNote" to safeNote,
                        "completedFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                logRef.update(
                    mapOf(
                        "reflectionNote" to safeNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
