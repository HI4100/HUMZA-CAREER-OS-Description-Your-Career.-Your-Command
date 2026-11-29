package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicationWorkflowTest {
    @Test
    fun assistedPreparationIsLimitedToActiveApplicationStages() {
        assertTrue(ApplicationWorkflow.canPrepare("Discovered"))
        assertTrue(ApplicationWorkflow.canPrepare("Shortlisted"))
        assertFalse(ApplicationWorkflow.canPrepare("Offer"))
        assertFalse(ApplicationWorkflow.canPrepare("Rejected"))
    }

    @Test
    fun externalApplyLinkMustBeHttpOrHttps() {
        assertTrue(ApplicationWorkflow.canOpenOfficialApplyPage("https://example.com/apply"))
        assertFalse(ApplicationWorkflow.canOpenOfficialApplyPage("http://example.com/apply"))
        assertFalse(ApplicationWorkflow.canOpenOfficialApplyPage("javascript:alert(1)"))
        assertFalse(ApplicationWorkflow.canOpenOfficialApplyPage(""))
    }

    @Test
    fun approvalStageOnlyFollowsPreparation() {
        assertTrue(ApplicationWorkflow.canMoveToApproval("Preparing"))
        assertFalse(ApplicationWorkflow.canMoveToApproval("Discovered"))
        assertFalse(ApplicationWorkflow.canMoveToApproval("Submitted"))
    }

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
