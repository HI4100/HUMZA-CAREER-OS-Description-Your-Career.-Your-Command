package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerSalaryIntelligenceTest {
    @Test
    fun convertsExplicitInrMonthlyRange() {
        val result = CareerSalaryIntelligence.parseMonthlyInr("₹8,000 - ₹12,000 per month")
        assertEquals(8000L, result?.minimumMonthly)
        assertEquals(12000L, result?.maximumMonthly)
        assertEquals("monthly", result?.sourcePeriod)
    }

    @Test
    fun normalizesDailyAndWeeklyCompensation() {
        assertEquals(7800L, CareerSalaryIntelligence.parseMonthlyInr("INR 300 per day")?.minimumMonthly)
        assertEquals(4333L, CareerSalaryIntelligence.parseMonthlyInr("Rs. 1,000 per week")?.minimumMonthly)
    }

    @Test
    fun refusesToGuessCurrencyOrUnspecifiedPeriod() {
        assertNull(CareerSalaryIntelligence.parseMonthlyInr("$500 per month"))
        assertNull(CareerSalaryIntelligence.parseMonthlyInr("₹12,000"))
    }
}

class CareerEmailIntelligenceTest {
    @Test
    fun classifiesApplicationReceiptAndExtractsReference() {
        val result = CareerEmailIntelligence.analyze(
            "Thank you for applying. We have received your application. Application ID: APP-2026-41."
        )
        assertEquals("Application received", result.category)
        assertEquals("Submitted", result.suggestedStatus)
        assertEquals("APP-2026-41", result.reference)
        assertTrue(result.confidence > 0)
    }

    @Test
    fun detectsInterviewAssessmentOfferAndRejection() {
        assertEquals("Interview", CareerEmailIntelligence.analyze("We would like to schedule a call for your interview.").suggestedStatus)
        assertEquals("Assessment", CareerEmailIntelligence.analyze("Please complete the coding test and assessment.").suggestedStatus)
        assertEquals("Offer", CareerEmailIntelligence.analyze("We are pleased to offer you the position. See your offer letter.").suggestedStatus)
        assertEquals("Rejected", CareerEmailIntelligence.analyze("We regret to inform you that you were not selected.").suggestedStatus)
    }

    @Test
    fun unclearMessageIsNotForcedIntoAStatus() {
        val result = CareerEmailIntelligence.analyze("A quick update about the company website and our team.")
        assertEquals("Unclassified update", result.category)
        assertNull(result.suggestedStatus)
        assertEquals(0, result.confidence)
    }
}

class ResumeJobIntelligenceTest {
    @Test
    fun findsPresentAndPotentiallyMissingKeywords() {
        val result = ResumeJobIntelligence.analyze(
            "SQL Power BI Excel Python dashboard reporting stakeholder communication",
            "Built Power BI dashboards using SQL and Excel for reporting."
        )
        assertTrue(result.matchedKeywords.contains("sql"))
        assertTrue(result.matchedKeywords.contains("power bi").not() || result.matchedKeywords.contains("power"))
        assertTrue(result.coveragePercent in 0..100)
        assertTrue(result.missingKeywords.isNotEmpty())
    }

    @Test
    fun emptyJobDescriptionDoesNotCreateAnArtificialScore() {
        val result = ResumeJobIntelligence.analyze("", "Python SQL")
        assertEquals(0, result.coveragePercent)
        assertTrue(result.matchedKeywords.isEmpty())
        assertTrue(result.missingKeywords.isEmpty())
    }
}

class CompanyIntelligenceTest {
    @Test
    fun neverLabelsUnverifiedEmployerAsVerified() {
        val result = CompanyIntelligence.assess(
            Opportunity(company = "Example", role = "Intern", url = "https://example.com/apply")
        )
        assertEquals("example.com", result.domain)
        assertFalse(result.warnings.isEmpty())
        assertTrue(result.warnings.any { it.contains("not independently verified") })
    }
}
