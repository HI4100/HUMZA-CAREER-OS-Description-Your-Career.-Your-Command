package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpportunityIntelligenceTest {
    @Test
    fun matchEstimateStaysWithinPublishedRange() {
        val inputs = listOf(
            Triple("Data Analyst Intern", "SQL Power BI Excel", "Mumbai, India"),
            Triple("Writer", "Social media", "Mars"),
            Triple("QA", "Software testing Python", "Remote")
        )

        inputs.forEach { (role, description, location) ->
            val score = OpportunityIntelligence.estimateMatch(role, description, location)
            assertTrue("Score $score should stay between 10 and 95", score in 10..95)
        }
    }

    @Test
    fun relevantOpportunityScoresAboveUnrelatedOpportunity() {
        val relevant = OpportunityIntelligence.estimateMatch(
            role = "Data Analyst Intern",
            description = "SQL, Power BI and Excel reporting",
            location = "Mumbai, India"
        )
        val unrelated = OpportunityIntelligence.estimateMatch(
            role = "Content Writer",
            description = "Social media copywriting",
            location = "Mars"
        )

        assertTrue("Relevant terms should increase the heuristic score", relevant > unrelated)
    }

    @Test
    fun paymentLanguageRaisesCautionFlag() {
        val result = OpportunityIntelligence.assessRisk(
            description = "Pay registration fee before the interview",
            stipend = "₹8,000 per month"
        )

        assertEquals("High risk", result.first)
        assertTrue(result.second.contains("registration fee"))
        assertTrue(result.second.contains("Do not pay"))
    }

    @Test
    fun absenceOfPaymentFlagsIsNotPresentedAsVerification() {
        val result = OpportunityIntelligence.assessRisk(
            description = "Data analysis internship with mentorship",
            stipend = "₹15,000 per month"
        )

        assertEquals("Not verified", result.first)
        assertTrue(result.second.contains("No automated check can prove"))
    }
}

class ApplicationStatusTest {
    @Test
    fun statusCatalogContainsUniqueValues() {
        assertEquals(ApplicationStatus.all.size, ApplicationStatus.all.toSet().size)
        assertEquals(11, ApplicationStatus.all.size)
    }

    @Test
    fun onlyPostSubmissionStagesAreCountedAsSubmitted() {
        val submittedStages = listOf("Submitted", "Assessment", "Interview", "Offer", "Rejected", "Withdrawn")
        val preSubmissionStages = listOf("Discovered", "Shortlisted", "Preparing", "Awaiting Approval", "Follow-up Required")

        submittedStages.forEach { assertTrue("$it should count as submitted", ApplicationStatus.isSubmitted(it)) }
        preSubmissionStages.forEach { assertFalse("$it must not count as submitted", ApplicationStatus.isSubmitted(it)) }
    }

    @Test
    fun unknownOrCaseChangedStatusIsNotSilentlyAccepted() {
        assertFalse(ApplicationStatus.isSubmitted("submitted"))
        assertFalse(ApplicationStatus.isSubmitted("Unknown"))
    }

    @Test
    fun opportunityHasConservativeDefaults() {
        val opportunity = Opportunity(company = "Example", role = "QA Intern")

        assertEquals("Not specified", opportunity.location)
        assertEquals("Not disclosed", opportunity.stipend)
        assertEquals("Manual", opportunity.source)
        assertEquals("Discovered", opportunity.status)
        assertEquals("Not checked", opportunity.riskLevel)
        assertEquals(0, opportunity.matchScore)
        assertTrue(opportunity.createdAt > 0L)
        assertTrue(opportunity.updatedAt > 0L)
    }
}
