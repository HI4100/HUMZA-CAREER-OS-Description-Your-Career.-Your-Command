package com.krypticslade.humzacareer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PublicCareerBoardClientTest {
    @Test
    fun detectsGreenhouseBoardFromOfficialCareersUrl() {
        val board = PublicCareerBoardClient.parseBoardUrl("Example Company", "https://boards.greenhouse.io/example")
        assertEquals("Greenhouse", board.provider)
        assertEquals("example", board.slug)
    }

    @Test
    fun detectsLeverBoardFromOfficialCareersUrl() {
        val board = PublicCareerBoardClient.parseBoardUrl("Example Company", "https://jobs.lever.co/example-team")
        assertEquals("Lever", board.provider)
        assertEquals("example-team", board.slug)
    }

    @Test
    fun rejectsHttpAndUnsupportedCareerSites() {
        assertThrows(IllegalArgumentException::class.java) {
            PublicCareerBoardClient.parseBoardUrl("Example", "http://jobs.lever.co/example")
        }
        assertThrows(IllegalArgumentException::class.java) {
            PublicCareerBoardClient.parseBoardUrl("Example", "https://careers.example.com/jobs")
        }
    }

    @Test
    fun acceptsOnlySupportedHostedCareerBoards() {
        val board = PublicCareerBoardClient.parseBoardUrl(
            "Example Company",
            "https://jobs.ashbyhq.com/example"
        )
        assertEquals("Ashby", board.provider)
        assertEquals("example", board.slug)
    }
    @Test
    fun detectsLeverEuBoardUrl() {
        val board = PublicCareerBoardClient.parseBoardUrl(
            "Example EU",
            "https://jobs.eu.lever.co/example-eu"
        )
        assertEquals("Lever", board.provider)
        assertEquals("example-eu", board.slug)
    }

}
