package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class IntentionCategory(val label: String) {
    ABUNDANCE("Abundance"),
    CLARITY("Clarity"),
    LOVE("Love"),
    HEALTH("Health"),
    PURPOSE("Purpose"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String?): IntentionCategory {
            if (raw.isNullOrBlank()) return CUSTOM
            return entries.firstOrNull { it.name == raw } ?: CUSTOM
        }
    }
}

enum class RitualPhase(
    val title: String,
    val subtitle: String,
    val targetCount: Int,
    val windowLabel: String
) {
    MORNING("Dawn Ignition", "Morning Focus", 3, "05:00 – 12:00"),
    AFTERNOON("Solar Resonance", "Afternoon Momentum", 6, "12:00 – 18:00"),
    EVENING("Astral Integration", "Evening Alignment", 9, "18:00 – 00:00")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val strictTypingMode: Boolean = false,
    val totalRepetitions: Long = 0L,
    val completedCycles: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Intention(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = IntentionCategory.ABUNDANCE.name,
    val digitalRoot: Long = 9L,
    val activeFlag: Boolean = false,
    val archivedFlag: Boolean = false,
    val targetDays: Long = 33L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: IntentionCategory
        get() = IntentionCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class RitualLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val intentionId: String = "",
    val intentionTitle: String = "",
    val dateKey: String = "",
    val morningCount: Long = 0L,
    val afternoonCount: Long = 0L,
    val eveningCount: Long = 0L,
    val reflectionNote: String = "",
    val completedFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalToday: Int
        get() = (morningCount + afternoonCount + eveningCount).toInt().coerceIn(0, 18)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
