package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicationWorkflowTest {
    @Test
    fun submissionCannotBeConfirmedWithoutUserAcknowledgement() {
        assertFalse(ApplicationWorkflow.canConfirmSubmission("Preparing", false, "REF-123"))
    }

    @Test
    fun submissionCannotBeConfirmedWithoutEvidence() {
        assertFalse(ApplicationWorkflow.canConfirmSubmission("Awaiting Approval", true, " "))
    }

    @Test
    fun validSubmissionRequiresReadyStageAcknowledgementAndEvidence() {
        assertTrue(ApplicationWorkflow.canConfirmSubmission("Awaiting Approval", true, "REF-123"))
        assertNull(ApplicationWorkflow.submissionBlockedReason("Awaiting Approval", true, "REF-123"))
    }

    @Test
    fun postSubmissionStagesCannotBeSkippedBeforeSubmission() {
        assertFalse(ApplicationWorkflow.canMove("Discovered", "Interview"))
        assertFalse(ApplicationWorkflow.canMove("Shortlisted", "Offer"))
        assertTrue(ApplicationWorkflow.canMove("Submitted", "Interview"))
    }

    @Test
    fun submissionBlockExplainsMissingEvidence() {
        assertEquals(
            "Add a confirmation reference or a brief note describing the submission evidence.",
            ApplicationWorkflow.submissionBlockedReason("Preparing", true, "")
        )
    }
}
