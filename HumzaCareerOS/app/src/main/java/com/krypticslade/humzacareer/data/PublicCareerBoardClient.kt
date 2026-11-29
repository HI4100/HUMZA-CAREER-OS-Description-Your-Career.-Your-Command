package com.krypticslade.humzacareer.data

import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class CompanyCareerBoard(val company: String, val provider: String, val slug: String, val pageUrl: String)

/** Read-only public career-board connectors; they do not authenticate or submit applications. */
object PublicCareerBoardClient {
    fun parseBoardUrl(company: String, rawUrl: String): CompanyCareerBoard {
        val cleanCompany = company.trim()
        require(cleanCompany.length in 2..80) { "Enter the company name." }
        val uri = runCatching { URI(rawUrl.trim()) }.getOrElse {
            throw IllegalArgumentException("Enter a valid career-board URL.")
        }
        require(uri.scheme.equals("https", true)) { "Career-board URLs must use HTTPS." }
        val host = uri.host?.lowercase().orEmpty()
        val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        val provider: String
        val slug: String
        when {
            host == "boards.greenhouse.io" || host == "boards-api.greenhouse.io" -> {
                provider = "Greenhouse"
                slug = segments.lastOrNull { it !in setOf("jobs", "v1", "boards") }
                    ?: throw IllegalArgumentException("The Greenhouse URL must include its board name.")
            }
            host == "jobs.lever.co" || host == "jobs.eu.lever.co" || host == "api.lever.co" || host == "api.eu.lever.co" -> {
                provider = "Lever"
                slug = segments.firstOrNull { it !in setOf("v0", "postings") }
                    ?: throw IllegalArgumentException("The Lever URL must include its company site name.")
            }
            host == "jobs.ashbyhq.com" || host == "api.ashbyhq.com" -> {
                provider = "Ashby"
                slug = segments.firstOrNull { it !in setOf("posting-api", "job-board") }
                    ?: throw IllegalArgumentException("The Ashby URL must include its job-board name.")
            }
            else -> throw IllegalArgumentException("Supports Greenhouse, Lever and Ashby public career-board URLs.")
        }
        require(slug.matches(Regex("[A-Za-z0-9._-]{1,100}"))) { "The board name in this URL is not valid." }
        return CompanyCareerBoard(cleanCompany, provider, slug, uri.toString())
    }

    fun fetch(board: CompanyCareerBoard, targetRoles: List<String>, skills: List<String>, preferredLocation: String): List<Opportunity> {
        val endpoint = when (board.provider) {
            "Greenhouse" -> "https://boards-api.greenhouse.io/v1/boards/${board.slug}/jobs?content=true"
            "Lever" -> {
                val host = if (board.pageUrl.contains("eu.lever.co")) "api.eu.lever.co" else "api.lever.co"
                "https://$host/v0/postings/${board.slug}?mode=json"
            }
            "Ashby" -> "https://api.ashbyhq.com/posting-api/job-board/${board.slug}?includeCompensation=true"
            else -> error("Unsupported career-board provider.")
        }
        val body = getJson(endpoint)
        val rows = when (board.provider) {
            "Greenhouse" -> parseGreenhouse(body, board, targetRoles, skills, preferredLocation)
            "Lever" -> parseLever(body, board, targetRoles, skills, preferredLocation)
            "Ashby" -> parseAshby(body, board, targetRoles, skills, preferredLocation)
            else -> emptyList()
        }
        return rows.distinctBy { it.url }.take(500)
    }

    private fun getJson(endpoint: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HUMZA-CAREER-OS/2.0 (public career-board reader)")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { reader ->
                val output = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    output.append(buffer, 0, count)
                    require(output.length <= 4_000_000) { "Career board response exceeded the 4 MB safety limit." }
                }
                output.toString()
            }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Career board returned HTTP $code. Check the board URL or try again later.")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseGreenhouse(body: String, board: CompanyCareerBoard, targets: List<String>, skills: List<String>, location: String): List<Opportunity> {
        val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
        return (0 until jobs.length()).mapNotNull { index ->
            val job = jobs.optJSONObject(index) ?: return@mapNotNull null
            val title = job.optString("title").trim()
            val url = job.optString("absolute_url").trim()
            if (title.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            val jobLocation = job.optJSONObject("location")?.optString("name").orEmpty().ifBlank { "Not specified" }
            val description = stripHtml(job.optString("content")).take(18_000)
            toOpportunity(board, title, jobLocation, "", url, description, "Greenhouse", targets, skills, location)
        }
    }

    private fun parseLever(body: String, board: CompanyCareerBoard, targets: List<String>, skills: List<String>, location: String): List<Opportunity> {
        val jobs = JSONArray(body)
        return (0 until jobs.length()).mapNotNull { index ->
            val job = jobs.optJSONObject(index) ?: return@mapNotNull null
            val title = job.optString("text").trim()
            val categories = job.optJSONObject("categories")
            val jobLocation = categories?.optString("location").orEmpty().ifBlank {
                job.optString("workplaceType").ifBlank { "Not specified" }
            }
            val url = job.optString("applyUrl").ifBlank { job.optString("hostedUrl") }.trim()
            if (title.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            val description = job.optString("descriptionPlain").ifBlank { job.optString("openingPlain") }.take(18_000)
            val compensation = job.optString("salaryDescriptionPlain")
            toOpportunity(board, title, jobLocation, compensation, url, description, "Lever", targets, skills, location)
        }
    }

    private fun parseAshby(body: String, board: CompanyCareerBoard, targets: List<String>, skills: List<String>, location: String): List<Opportunity> {
        val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
        return (0 until jobs.length()).mapNotNull { index ->
            val job = jobs.optJSONObject(index) ?: return@mapNotNull null
            if (!job.optBoolean("isListed", true)) return@mapNotNull null
            val title = job.optString("title").trim()
            val url = job.optString("applyUrl").ifBlank { job.optString("jobUrl") }.trim()
            if (title.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            val jobLocation = job.optString("location").ifBlank { job.optString("workplaceType").ifBlank { "Not specified" } }
            val compensation = job.optJSONObject("compensation")?.optString("compensationTierSummary").orEmpty()
            val description = job.optString("descriptionPlain").take(18_000)
            toOpportunity(board, title, jobLocation, compensation, url, description, "Ashby", targets, skills, location)
        }
    }

    private fun toOpportunity(board: CompanyCareerBoard, title: String, location: String, compensation: String, url: String,
                              description: String, provider: String, targets: List<String>, skills: List<String>,
                              preferredLocation: String): Opportunity {
        val risk = OpportunityIntelligence.assessRisk(description, compensation)
        return Opportunity(
            company = board.company, role = title, location = location.ifBlank { "Not specified" },
            stipend = compensation.ifBlank { "Not disclosed" }, duration = "Not specified",
            source = "$provider public board", url = url, description = description,
            matchScore = OpportunityIntelligence.estimateMatch(title, description, location, targets, skills, preferredLocation),
            riskLevel = risk.first, riskNotes = risk.second
        )
    }

    private fun stripHtml(value: String): String =
        Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString().replace(Regex("\\s+"), " ").trim()
}

object CareerBoardStore {
    const val PREF_KEY = "career_board_sources"

    fun decode(raw: String?): List<CompanyCareerBoard> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val company = item.optString("company")
                val provider = item.optString("provider")
                val slug = item.optString("slug")
                val url = item.optString("pageUrl")
                if (company.isBlank() || provider !in setOf("Greenhouse", "Lever", "Ashby") || slug.isBlank()) null
                else CompanyCareerBoard(company, provider, slug, url)
            }
        }.getOrDefault(emptyList())
    }

    fun encode(boards: List<CompanyCareerBoard>): String = JSONArray().apply {
        boards.distinctBy { "${it.provider}:${it.slug.lowercase()}" }.forEach { board ->
            put(JSONObject().apply {
                put("company", board.company)
                put("provider", board.provider)
                put("slug", board.slug)
                put("pageUrl", board.pageUrl)
            })
        }
    }.toString()
}
