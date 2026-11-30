package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Intention
import com.example.data.IntentionCategory
import com.example.data.RitualLog
import com.example.data.RitualPhase
import com.example.data.RitualRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SanctuaryDashboard(
    val profile: UserProfile?,
    val intentions: List<Intention>,
    val logs: List<RitualLog>,
    val activeIntention: Intention?,
    val todayKey: String,
    val todayLog: RitualLog?,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedDaysCount: Int,
    val recommendedPhase: RitualPhase
)

class RitualViewModel(
    private val repository: RitualRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    private val _selectedPhase = MutableStateFlow(currentRecommendedPhase())
    val selectedPhase: StateFlow<RitualPhase> = _selectedPhase.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _cycleCompletedBanner = MutableStateFlow(false)
    val cycleCompletedBanner: StateFlow<Boolean> = _cycleCompletedBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
        }
    }

    val dashboardState: StateFlow<UiState<SanctuaryDashboard>> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeIntentions(currentUserId),
        repository.observeRitualLogs(currentUserId)
    ) { profile, intentions, logs ->
        val todayKey = todayDateKey()
        val sortedIntentions = intentions.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        val activeIntention = sortedIntentions.firstOrNull { it.activeFlag && !it.archivedFlag }
            ?: sortedIntentions.firstOrNull { !it.archivedFlag }
            ?: sortedIntentions.firstOrNull()

        val sortedLogs = logs.sortedByDescending { it.dateKey }
        val todayLog = if (activeIntention != null) {
            sortedLogs.firstOrNull { it.dateKey == todayKey && it.intentionId == activeIntention.id }
        } else {
            null
        }

        val completedDateKeys = sortedLogs
            .filter { it.completedFlag }
            .map { it.dateKey }
            .toSet()

        val (currentStreak, bestStreak) = computeStreaks(completedDateKeys, todayKey)

        SanctuaryDashboard(
            profile = profile,
            intentions = sortedIntentions,
            logs = sortedLogs,
            activeIntention = activeIntention,
            todayKey = todayKey,
            todayLog = todayLog,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            completedDaysCount = completedDateKeys.size,
            recommendedPhase = currentRecommendedPhase()
        )
    }
        .mapSuccess()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing sanctuary dashboard", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync your 369 sanctuary."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun kotlinx.coroutines.flow.Flow<SanctuaryDashboard>.mapSuccess(): kotlinx.coroutines.flow.Flow<UiState<SanctuaryDashboard>> =
        kotlinx.coroutines.flow.flow {
            collect { value -> emit(UiState.Success(value)) }
        }

    fun selectPhase(phase: RitualPhase) {
        _selectedPhase.value = phase
    }

    fun dismissCycleBanner() {
        _cycleCompletedBanner.value = false
    }

    fun toggleStrictTypingMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateStrictTypingMode(currentUserId, enabled)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update preference.") }
        }
    }

    fun createIntention(
        title: String,
        category: IntentionCategory,
        targetDays: Long,
        makeActive: Boolean = true,
        onCreated: () -> Unit = {}
    ) {
        val currentIntentions = (dashboardState.value as? UiState.Success)?.data?.intentions.orEmpty()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createIntention(
                userId = currentUserId,
                title = title,
                category = category,
                targetDays = targetDays,
                makeActive = makeActive,
                existingIntentions = currentIntentions
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Intention anchored to your 369 sanctuary.")
                onCreated()
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not save intention.")
            }
        }
    }

    fun updateIntention(
        intentionId: String,
        title: String,
        category: IntentionCategory,
        targetDays: Long,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateIntentionDetails(
                userId = currentUserId,
                intentionId = intentionId,
                title = title,
                category = category,
                targetDays = targetDays
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Intention updated.")
                onUpdated()
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not update intention.")
            }
        }
    }

    fun activateIntention(intentionId: String) {
        val currentIntentions = (dashboardState.value as? UiState.Success)?.data?.intentions.orEmpty()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.setActiveIntention(currentUserId, intentionId, currentIntentions)
            _isMutating.value = false
            result.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not switch active intention.")
            }
        }
    }

    fun archiveIntention(intentionId: String, archived: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.setArchivedIntention(currentUserId, intentionId, archived)
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit(if (archived) "Intention archived." else "Intention restored.")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not update archive status.")
            }
        }
    }

    fun deleteIntention(intentionId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteIntention(currentUserId, intentionId)
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Intention deleted.")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not delete intention.")
            }
        }
    }

    fun recordRepetition(phase: RitualPhase) {
        val snapshot = (dashboardState.value as? UiState.Success)?.data ?: return
        val intention = snapshot.activeIntention ?: return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.recordRepetition(
                userId = currentUserId,
                displayName = displayName,
                intention = intention,
                dateKey = snapshot.todayKey,
                phase = phase,
                currentLog = snapshot.todayLog
            )
            _isMutating.value = false
            result.onSuccess { newlyCompletedDay ->
                if (newlyCompletedDay) {
                    _cycleCompletedBanner.value = true
                    _events.tryEmit("3 · 6 · 9 Vortex Complete for today!")
                }
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not record repetition.")
            }
        }
    }

    fun saveReflectionNote(note: String) {
        val snapshot = (dashboardState.value as? UiState.Success)?.data ?: return
        val intention = snapshot.activeIntention ?: return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveReflectionNote(
                userId = currentUserId,
                intention = intention,
                dateKey = snapshot.todayKey,
                note = note,
                currentLog = snapshot.todayLog
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Synchronicity note saved.")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not save note.")
            }
        }
    }

    companion object {
        private const val TAG = "RitualVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun todayDateKey(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date())
        }

        fun currentRecommendedPhase(): RitualPhase {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when {
                hour < 12 -> RitualPhase.MORNING
                hour < 18 -> RitualPhase.AFTERNOON
                else -> RitualPhase.EVENING
            }
        }

        fun computeStreaks(completedDates: Set<String>, todayKey: String): Pair<Int, Int> {
            if (completedDates.isEmpty()) return 0 to 0
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

            // Calculate current streak ending today or yesterday
            var currentStreak = 0
            val cal = Calendar.getInstance()
            val todayDate = fmt.parse(todayKey)
            if (todayDate != null) {
                cal.time = todayDate
                if (!completedDates.contains(todayKey)) {
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                while (completedDates.contains(fmt.format(cal.time))) {
                    currentStreak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
            }

            // Calculate best consecutive streak
            val sortedDates = completedDates.mapNotNull { runCatching { fmt.parse(it) }.getOrNull() }
                .sorted()
            var bestStreak = 0
            var run = 0
            var prevMillis: Long? = null
            for (d in sortedDates) {
                if (prevMillis == null) {
                    run = 1
                } else {
                    val diffDays = ((d.time - prevMillis) / (24L * 60L * 60L * 1000L)).toInt()
                    run = if (diffDays == 1) run + 1 else 1
                }
                if (run > bestStreak) bestStreak = run
                prevMillis = d.time
            }
            return currentStreak to bestStreak
        }
    }
}
