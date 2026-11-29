package com.krypticslade.humzacareer.data

/**
 * Central guardrails for the application lifecycle. External submissions are
 * never performed by this class: only the user can confirm a real submission.
 */
object ApplicationWorkflow {
    private val postSubmissionStages = setOf(
        "Submitted", "Assessment", "Interview", "Offer", "Rejected", "Withdrawn"
    )

    fun requiresSubmissionEvidence(targetStatus: String): Boolean =
        targetStatus == "Submitted"

    fun canPrepare(currentStatus: String): Boolean =
        currentStatus in setOf("Discovered", "Shortlisted", "Preparing", "Awaiting Approval", "Follow-up Required")

    fun canMoveToApproval(currentStatus: String): Boolean =
        currentStatus == "Preparing" || currentStatus == "Awaiting Approval"

    fun canOpenOfficialApplyPage(applicationUrl: String): Boolean =
        applicationUrl.startsWith("https://", ignoreCase = true) ||
            applicationUrl.startsWith("http://", ignoreCase = true)

    fun isSubmissionStage(status: String): Boolean =
        status in postSubmissionStages

    fun canMove(currentStatus: String, targetStatus: String): Boolean {
        if (currentStatus == targetStatus) return true
        if (targetStatus == "Submitted") {
            return currentStatus in setOf("Preparing", "Awaiting Approval", "Follow-up Required")
        }
        if (targetStatus in postSubmissionStages) {
            return currentStatus in postSubmissionStages
        }
        return targetStatus in ApplicationStatus.all
    }

    fun canConfirmSubmission(
        currentStatus: String,
        userAcknowledged: Boolean,
        confirmationEvidence: String
    ): Boolean =
        canMove(currentStatus, "Submitted") &&
            userAcknowledged &&
            confirmationEvidence.trim().length >= 3

    fun submissionBlockedReason(
        currentStatus: String,
        userAcknowledged: Boolean,
        confirmationEvidence: String
    ): String? = when {
        !canMove(currentStatus, "Submitted") ->
            "Move the application to Preparing or Awaiting Approval before confirming a submission."
        !userAcknowledged ->
            "You must personally confirm that the application was submitted."
        confirmationEvidence.trim().length < 3 ->
            "Add a confirmation reference or a brief note describing the submission evidence."
        else -> null
    }
}
