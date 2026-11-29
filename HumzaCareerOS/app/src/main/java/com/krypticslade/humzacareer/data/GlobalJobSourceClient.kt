package com.krypticslade.humzacareer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class GlobalJobDiscoveryResult(
    val jobs: List<Opportunity>,
    val sourceCounts: Map<String, Int>,
    val errors: List<String>
)

/**
 * Aggregates supported public job feeds without logging into or scraping
 * private job portals. Source names and original job URLs are retained.
 */
object GlobalJobSourceClient {
    private const val HOUR = 60L * 60L * 1000L

    fun discover(
        context: Context,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): GlobalJobDiscoveryResult {
        val jobs = mutableListOf<Opportunity>()
        val errors = mutableListOf<String>()
        val counts = linkedMapOf<String, Int>()

        runCatching {
            val json = cachedGet(context, "hco_jobicy.json", HOUR, "https://jobicy.com/api/jobs?count=200")
            parseJobicy(json, roles, skills, preferredLocation)
        }.onSuccess {
            jobs += it
            counts["Jobicy"] = it.size
        }.onFailure {
            errors += "Jobicy: " + (it.message ?: "unavailable")
        }

        runCatching {
            val json = cachedGet(context, "hco_remotive.json", 6L * HOUR, "https://remotive.com/api/remote-jobs?limit=100")
            parseRemotive(json, roles, skills, preferredLocation)
        }.onSuccess {
            jobs += it
            counts["Remotive"] = it.size
        }.onFailure {
            errors += "Remotive: " + (it.message ?: "unavailable")
        }

        runCatching {
            val json = cachedGet(context, "hco_remoteok.json", 3L * HOUR, "https://remoteok.com/api")
            parseRemoteOk(json, roles, skills, preferredLocation)
        }.onSuccess {
            jobs += it
            counts["Remote OK"] = it.size
        }.onFailure {
            errors += "Remote OK: " + (it.message ?: "unavailable")
        }

        runCatching {
            fetchYouth4work(context, roles, skills, preferredLocation)
        }.onSuccess {
            jobs += it
            counts["Youth4work"] = it.size
        }.onFailure {
            errors += "Youth4work: " + (it.message ?: "unavailable")
        }

        return GlobalJobDiscoveryResult(
            jobs = jobs.distinctBy { it.url }.take(600).sortedByDescending { it.matchScore },
            sourceCounts = counts,
            errors = errors
        )
    }

    fun sync(context: Context, workspaceId: String = "owner"): Int {
        val manager = WorkspaceManager(context)
        val prefs = context.getSharedPreferences(manager.preferencesName(workspaceId), Context.MODE_PRIVATE)
        // Do not import broad, unfiltered job feeds before the candidate completes setup.
        if (!prefs.getBoolean("onboarding_complete", false)) return 0
        if (!prefs.getBoolean("global_job_discovery_enabled", true)) return 0

        val roles = prefs.getString("profile_roles", "").orEmpty()
            .split(',', ';').map { it.trim() }.filter { it.isNotBlank() }
        val skills = prefs.getString("profile_skills", "").orEmpty()
            .split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
        if (roles.isEmpty() && skills.isEmpty()) return 0
        val location = prefs.getString("profile_location", "").orEmpty()
        val database = CareerDatabase(context, workspaceId)
        val result = discover(context, roles, skills, location)
        var added = 0
        result.jobs.forEach { job ->
            if (!database.existsUrl(job.url) && database.insert(job) > 0) added++
        }
        return added
    }

    fun syncConfiguredSources(context: Context, workspaceId: String = "owner"): Int {
        val manager = WorkspaceManager(context)
        val prefs = context.getSharedPreferences(manager.preferencesName(workspaceId), Context.MODE_PRIVATE)
        if (!prefs.getBoolean("onboarding_complete", false)) return 0
        if (prefs.getString("profile_roles", "").orEmpty().isBlank() &&
            prefs.getString("profile_skills", "").orEmpty().isBlank()) return 0
        var added = sync(context, workspaceId)
        val boards = CareerBoardStore.decode(prefs.getString(CareerBoardStore.PREF_KEY, null))
        val roles = prefs.getString("profile_roles", "").orEmpty()
            .split(',', ';').map { it.trim() }.filter { it.isNotBlank() }
        val skills = prefs.getString("profile_skills", "").orEmpty()
            .split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
        val location = prefs.getString("profile_location", "").orEmpty()
        val database = CareerDatabase(context, workspaceId)
        boards.forEach { board ->
            runCatching { PublicCareerBoardClient.fetch(board, roles, skills, location) }
                .getOrDefault(emptyList())
                .forEach { job ->
                    if (!database.existsUrl(job.url) && database.insert(job) > 0) added++
                }
        }
        return added
    }

    internal fun parseJobicy(
        raw: String,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): List<Opportunity> {
        val jobs = JSONObject(raw).optJSONArray("jobs") ?: JSONArray()
        return (0 until jobs.length()).mapNotNull { index ->
            val item = jobs.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("jobTitle").trim()
            val company = item.optString("companyName").trim()
            val url = item.optString("url").trim()
            if (title.isBlank() || company.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            createOpportunity(
                company, title,
                item.optString("jobGeo").ifBlank { "Remote / location not specified" },
                item.optString("annualSalaryMin"),
                url,
                item.optString("jobDescription").ifBlank { item.optString("jobExcerpt") },
                "Jobicy public job feed", roles, skills, preferredLocation
            )
        }
    }

    internal fun parseRemotive(
        raw: String,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): List<Opportunity> {
        val jobs = JSONObject(raw).optJSONArray("jobs") ?: JSONArray()
        return (0 until jobs.length()).mapNotNull { index ->
            val item = jobs.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("title").trim()
            val company = item.optString("company_name").trim()
            val url = item.optString("url").trim()
            if (title.isBlank() || company.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            createOpportunity(
                company, title,
                item.optString("candidate_required_location").ifBlank { "Remote" },
                item.optString("salary"),
                url,
                item.optString("description"),
                "Remotive public job feed", roles, skills, preferredLocation
            )
        }
    }

    internal fun parseRemoteOk(
        raw: String,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): List<Opportunity> {
        val jobs = JSONArray(raw)
        return (0 until jobs.length()).mapNotNull { index ->
            val item = jobs.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("position").trim()
            val company = item.optString("company").trim()
            val url = item.optString("url").trim()
            if (title.isBlank() || company.isBlank() || !url.startsWith("https://")) return@mapNotNull null
            val tags = item.optJSONArray("tags")?.let { array ->
                (0 until array.length()).joinToString(" ") { array.optString(it) }
            }.orEmpty()
            createOpportunity(
                company, title,
                item.optString("location").ifBlank { "Remote" },
                item.optString("salary"),
                url,
                item.optString("description") + " " + tags,
                "Remote OK public job feed", roles, skills, preferredLocation
            )
        }
    }

    internal fun fetchYouth4work(
        context: Context,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): List<Opportunity> {
        val terms = (roles + skills + listOf("internship"))
            .map { it.trim().take(80) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
            .ifEmpty { listOf("internship") }
        val city = preferredLocation.trim().takeIf {
            it.isNotBlank() && !it.contains("remote", true) &&
                !it.contains("india", true) && !it.contains("/")
        }?.substringBefore(",")?.trim().orEmpty()
        val cacheDir = File(context.cacheDir, "hco-youth4work")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val ttl = 30L * 60L * 1000L
        val types = listOf("internship", "full-time", "part-time", "work-from-home")
        val discovered = mutableListOf<Opportunity>()

        terms.forEach { term ->
            types.forEach { type ->
                for (page in 1..4) {
                    val request = JSONObject()
                        .put("query", term)
                        .put("type", type)
                        .put("page", page)
                    if (city.isNotBlank()) request.put("city", city)
                    val cacheKey = (term + "|" + type + "|" + city + "|" + page)
                        .hashCode().toUInt().toString(16)
                    val cache = File(cacheDir, cacheKey + ".json")
                    val raw = if (cache.exists() && System.currentTimeMillis() - cache.lastModified() < ttl) {
                        cache.readText(Charsets.UTF_8)
                    } else {
                        val fresh = postJson(
                            "https://mcp.youth4work.com/api/v1/public/tools/search_jobs",
                            request.toString()
                        )
                        require(fresh.length <= 4_000_000) { "Youth4work response exceeded the safety limit." }
                        cache.writeText(fresh, Charsets.UTF_8)
                        fresh
                    }
                    val parsedPage = parseYouth4workSearchResult(raw, roles, skills, preferredLocation, type)
                    discovered += parsedPage.first
                    if (!parsedPage.second || parsedPage.first.isEmpty()) break
                }
            }
        }
        return discovered.distinctBy { it.url }
    }

    internal fun parseYouth4workSearchResult(
        raw: String,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String,
        fallbackType: String = "internship"
    ): Pair<List<Opportunity>, Boolean> {
        val result = JSONObject(raw)
        val rows = result.optJSONArray("results") ?: JSONArray()
        val parsed = (0 until rows.length()).mapNotNull { index ->
            val item = rows.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").trim()
            val title = item.optString("title").trim()
            val company = item.optString("company").trim()
            val url = item.optString("url").trim()
            if (id.isBlank() || title.isBlank() || company.isBlank() || !url.startsWith("https://")) {
                return@mapNotNull null
            }
            val posted = item.optString("posted")
            val category = item.optString("type").ifBlank { fallbackType }
            val experience = item.optString("experienceYears")
            val listedSkills = item.optString("skills")
            val salary = item.optString("salaryLakhsPerYear").takeIf { it.isNotBlank() }
                ?.let { "₹" + it + " LPA" } ?: "Not disclosed"
            val details = buildString {
                append("Youth4work job ID: ")
                append(id)
                append(" · Type: ")
                append(category)
                if (experience.isNotBlank()) append(" · Experience: " + experience + " year(s)")
                if (posted.isNotBlank()) append(" · Posted: " + posted)
                if (listedSkills.isNotBlank()) append(" · Skills: " + listedSkills)
            }
            val risk = OpportunityIntelligence.assessRisk(details, salary)
            Opportunity(
                company = company.take(160),
                role = title.take(240),
                location = item.optString("city").ifBlank { "India" }.take(200),
                stipend = salary,
                duration = category,
                source = "Youth4work",
                url = url,
                description = details,
                matchScore = OpportunityIntelligence.estimateMatch(
                    title, details, item.optString("city"), roles, skills, preferredLocation
                ),
                riskLevel = risk.first,
                riskNotes = risk.second
            )
        }
        return parsed to result.optBoolean("hasMore", false)
    }

    private fun postJson(endpoint: String, body: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "HCO-Android/3.0 public job discovery")
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("Youth4work returned HTTP " + status)
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun createOpportunity(
        company: String,
        title: String,
        location: String,
        compensation: String,
        url: String,
        rawDescription: String,
        source: String,
        roles: List<String>,
        skills: List<String>,
        preferredLocation: String
    ): Opportunity {
        val description = Jsoup.parse(rawDescription).text()
            .replace(Regex("\\s+"), " ").trim().take(18_000)
        val risk = OpportunityIntelligence.assessRisk(description, compensation)
        return Opportunity(
            company = company.take(160),
            role = title.take(240),
            location = location.take(200),
            stipend = compensation.ifBlank { "Not disclosed" }.take(180),
            source = source,
            url = url,
            description = description,
            matchScore = OpportunityIntelligence.estimateMatch(
                title, description, location, roles, skills, preferredLocation
            ),
            riskLevel = risk.first,
            riskNotes = risk.second
        )
    }

    private fun cachedGet(
        context: Context,
        name: String,
        ttlMillis: Long,
        endpoint: String
    ): String {
        val cache = File(context.filesDir, name)
        if (cache.exists() && System.currentTimeMillis() - cache.lastModified() < ttlMillis) {
            return cache.readText(Charsets.UTF_8)
        }
        return try {
            val fresh = get(endpoint)
            require(fresh.length <= 8_000_000) { "The public feed exceeded the 8 MB safety limit." }
            cache.writeText(fresh, Charsets.UTF_8)
            fresh
        } catch (error: Exception) {
            if (cache.exists() && cache.length() <= 8_000_000) {
                cache.readText(Charsets.UTF_8)
            } else {
                throw error
            }
        }
    }

    private fun get(endpoint: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HCO-Android/3.0 public job feed reader")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("HTTP " + status)
            return body
        } finally {
            connection.disconnect()
        }
    }
}
