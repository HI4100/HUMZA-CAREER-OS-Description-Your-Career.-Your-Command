package com.krypticslade.humzacareer.data

import java.util.UUID

data class InterviewEvent(
    val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val opportunitySyncId: String = "",
    val company: String,
    val role: String,
    val scheduledAt: Long,
    val durationMinutes: Int = 45,
    val mode: String = "Online",
    val meetingLink: String = "",
    val interviewer: String = "",
    val notes: String = "",
    val status: String = "Scheduled",
    val outcome: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long = 0
)

object InterviewRules {
    val statuses = listOf("Scheduled", "Completed", "Cancelled", "Rescheduled")

    fun isValidDuration(minutes: Int): Boolean = minutes in 5..240

    fun canMove(from: String, to: String): Boolean {
        if (from == to) return true
        if (from !in statuses || to !in statuses) return false
        return from == "Scheduled" || from == "Rescheduled"
    }

    fun isUpcoming(event: InterviewEvent, now: Long = System.currentTimeMillis()): Boolean =
        event.deletedAt == 0L &&
            event.status in setOf("Scheduled", "Rescheduled") &&
            event.scheduledAt >= now
}
