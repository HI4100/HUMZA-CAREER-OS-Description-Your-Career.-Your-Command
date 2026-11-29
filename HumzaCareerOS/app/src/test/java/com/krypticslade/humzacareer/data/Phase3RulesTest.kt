package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3RulesTest {
    @Test
    fun interviewDurationIsBounded() {
        assertTrue(InterviewRules.isValidDuration(45))
        assertTrue(InterviewRules.isValidDuration(240))
        assertFalse(InterviewRules.isValidDuration(0))
        assertFalse(InterviewRules.isValidDuration(241))
    }

    @Test
    fun completedInterviewCannotBeReopened() {
        assertTrue(InterviewRules.canMove("Scheduled", "Completed"))
        assertTrue(InterviewRules.canMove("Scheduled", "Cancelled"))
        assertFalse(InterviewRules.canMove("Completed", "Scheduled"))
    }

    @Test
    fun upcomingRequiresFutureScheduledAndNonDeletedEvent() {
        val now = 100_000L
        val future = InterviewEvent(company = "Example", role = "Analyst", scheduledAt = now + 10_000L)
        assertTrue(InterviewRules.isUpcoming(future, now))
        assertFalse(InterviewRules.isUpcoming(future.copy(status = "Completed"), now))
        assertFalse(InterviewRules.isUpcoming(future.copy(deletedAt = 1L), now))
        assertFalse(InterviewRules.isUpcoming(future.copy(scheduledAt = now - 1L), now))
    }

    @Test
    fun youth4workPublicSearchParsesAttributionAndOriginalLink() {
        val raw = """{"results":[{"id":247843,"title":"Junior Kotlin Developer","company":"Example Labs","city":"Mumbai","type":"internship","experienceYears":0,"skills":"Kotlin, Android","salaryLakhsPerYear":"3.0","posted":"2026-11-28","url":"https://www.youth4work.com/jobs/247843"}],"hasMore":false}"""
        val rows = GlobalJobSourceClient.parseJobicy(
            """{"jobs":[]}""", emptyList(), emptyList(), ""
        )
        val parsed = GlobalJobSourceClient.fetchYouth4workFromJsonForTest(
            raw, listOf("Android Developer"), listOf("Kotlin", "Android"), "Mumbai"
        )
        assertTrue(rows.isEmpty())
        assertEquals(1, parsed.size)
        assertEquals("Youth4work", parsed.first().source)
        assertTrue(parsed.first().url.contains("/jobs/247843"))
        assertTrue(parsed.first().description.contains("247843"))
        assertTrue(parsed.first().matchScore >= 0)
    }

    @Test
    fun remotiveParserKeepsSourceAndOfficialLink() {
        val raw = """{"jobs":[{"title":"QA Intern","company_name":"Test Co","url":"https://remotive.com/remote-jobs/qa/test-1","candidate_required_location":"Worldwide","salary":"INR 12000/month","description":"<p>Testing Android apps</p>"}]}"""
        val parsed = GlobalJobSourceClient.parseRemotive(raw, listOf("QA"), listOf("Android"), "")
        assertEquals(1, parsed.size)
        assertEquals("Remotive public job feed", parsed.first().source)
        assertEquals("https://remotive.com/remote-jobs/qa/test-1", parsed.first().url)
        assertTrue(parsed.first().description.contains("Testing Android apps"))
    }
}
