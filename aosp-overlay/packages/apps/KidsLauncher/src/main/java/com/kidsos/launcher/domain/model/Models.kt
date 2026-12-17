package com.kidsos.launcher.domain.model

enum class AssignmentStatus {
    PENDING,
    SUBMITTED,
    CORRECTION_REQUESTED,
    ACCEPTED
}

enum class ContentCategory {
    VIDEOS,
    GAMES,
    LIBRARY,
    TASKS
}

data class Assignment(
    val id: String,
    val title: String,
    val description: String,
    val subject: String,
    val deadlineMillis: Long,
    val status: AssignmentStatus = AssignmentStatus.PENDING,
    val studentNote: String = "",
    val teacherFeedback: String = ""
) {
    fun isOverdue(nowMillis: Long): Boolean =
        nowMillis > deadlineMillis && status != AssignmentStatus.ACCEPTED
}

data class ApprovedAppConfig(
    val packageName: String,
    val displayName: String,
    val approved: Boolean,
    val lockableOnOverdue: Boolean = true
)

data class ScreenTimeState(
    val dayKey: String,
    val dailyLimitMinutes: Int,
    val usedSecondsToday: Long,
    val parentBonusMinutesToday: Int = 0
)

data class HomeTileItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ContentCategory? = null,
    val packageName: String? = null,
    val locked: Boolean = false
)
