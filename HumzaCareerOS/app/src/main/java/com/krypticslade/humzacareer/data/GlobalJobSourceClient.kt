package com.krypticslade.humzacareer.data

import android.content.Context
import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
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

        return GlobalJobDiscoveryResult(
            jobs = jobs.distinctBy { it.url }.take(600).sortedByDescending { it.matchScore },
            sourceCounts = counts,
            errors = errors
        )
    }

    fun sync(context: Context, workspaceId: String = "owner"): Int {
        val manager = WorkspaceManager(context)
        val prefs = context.getSharedPreferences(manager.preferencesName(workspaceId), Context.MODE_PRIVATE)
        if (!prefs.getBoolean("global_job_discovery_enabled", true)) return 0

        val roles = prefs.getString("profile_roles", "").orEmpty()
            .split(',', ';').map { it.trim() }.filter { it.isNotBlank() }
        val skills = prefs.getString("profile_skills", "").orEmpty()
            .split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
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
        var added = sync(context, workspaceId)
        val manager = WorkspaceManager(context)
        val prefs = context.getSharedPreferences(manager.preferencesName(workspaceId), Context.MODE_PRIVATE)
        val boards = CareerBoardStore.decode(prefs.getString(CareerBoardStore.PREF_KEY, null))
        val roles = prefs.getString("profile_roles", "").orEmpty()
            .split(',', ';').map { it.trim() }.filter { it.isNotBlank() }
        val skills = prefs.getString("profile_skills", "").orEmpty()
            .split(',', ';', '\\n').map { it.trim() }.filter { it.isNotBlank() }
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
        val description = Html.fromHtml(rawDescription, Html.FROM_HTML_MODE_LEGACY)
            .toString().replace(Regex("\\s+"), " ").trim().take(18_000)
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
