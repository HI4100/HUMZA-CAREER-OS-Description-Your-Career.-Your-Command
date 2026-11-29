package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeProfileExtractorTest {
    @Test
    fun extractsContactAndRecognizedSections() {
        val input = """
            Amina Khan
            amina@example.com
            +91 98765 43210
            Location: Mumbai, India

            SUMMARY
            IT diploma student interested in software quality.

            EDUCATION
            Diploma in Information Technology

            SKILLS
            Kotlin, SQL, Manual Testing

            PROJECTS
            Built a student project app.

            CERTIFICATIONS
            Intro to SQL
        """.trimIndent()
        val profile = ResumeProfileExtractor.extract(input)
        assertEquals("Amina Khan", profile.name)
        assertEquals("amina@example.com", profile.email)
        assertEquals("Mumbai, India", profile.location)
        assertTrue(profile.education.contains("Diploma in Information Technology"))
        assertTrue(profile.skills.contains("Kotlin"))
        assertTrue(profile.projects.contains("student project"))
    }

    @Test
    fun preservesOriginalTextWhenHeadingsAreUnknown() {
        val input = "Sam Example\nsam@example.com\nBuilt two learning projects with Python and SQL."
        val profile = ResumeProfileExtractor.extract(input)
        assertEquals(input, profile.rawText)
        assertEquals("sam@example.com", profile.email)
        assertTrue(profile.warnings.isNotEmpty())
    }

    @Test
    fun doesNotInventMissingContactDetails() {
        val profile = ResumeProfileExtractor.extract("Taylor Morgan\nEDUCATION\nBachelor of Science")
        assertEquals("", profile.email)
        assertEquals("", profile.phone)
        assertEquals("", profile.location)
    }
}
