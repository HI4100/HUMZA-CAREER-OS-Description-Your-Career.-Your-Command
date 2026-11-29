package com.krypticslade.humzacareer.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.krypticslade.humzacareer.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import java.time.Instant
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class CloudSyncReport(
    val applicationsPushed: Int,
    val applicationsPulled: Int,
    val interviewsPushed: Int,
    val interviewsPulled: Int
) {
    fun summary(): String =
        applicationsPushed.toString() + " application record(s) uploaded, " +
            applicationsPulled + " downloaded; " +
            interviewsPushed + " interview(s) uploaded, " +
            interviewsPulled + " downloaded."
}

private data class StoredAccount(
    val email: String,
    val userId: String,
    val refreshToken: String
)

/**
 * Supabase Auth and PostgREST adapter.
 * Only the public publishable key belongs in the Android client. RLS is the
 * security boundary; a secret/service-role key must never ship in this application.
 * Refresh tokens are encrypted with a workspace-specific Android Keystore key.
 * Resume files and extracted resume text remain local to the phone.
 */
class HcoAccountRepository(context: Context, workspaceId: String = "owner") {
    private val baseUrl = BuildConfig.HCO_SUPABASE_URL.trim().trimEnd('/')
    private val publicApiKey = BuildConfig.HCO_SUPABASE_PUBLISHABLE_KEY.trim()
    private val prefs = context.applicationContext.getSharedPreferences(
        "hco_auth_secure_" + safeWorkspace(workspaceId),
        Context.MODE_PRIVATE
    )
    private val keyAlias = "hco_auth_" + safeWorkspace(workspaceId)

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && publicApiKey.isNotBlank()

    fun accountEmail(): String? = readStoredAccount()?.email?.takeIf { it.isNotBlank() }

    fun signUp(email: String, password: String): String {
        requireConfigured()
        val cleanEmail = email.trim()
        require(cleanEmail.contains("@")) { "Enter a valid email address." }
        require(password.length >= 8) { "Use a password with at least 8 characters." }
        val response = JSONObject(api(
            "/auth/v1/signup",
            "POST",
            JSONObject().put("email", cleanEmail).put("password", password).toString()
        ))
        val user = response.optJSONObject("user")
        val access = response.optString("access_token")
        val refresh = response.optString("refresh_token")
        if (user != null && access.isNotBlank() && refresh.isNotBlank()) {
            saveStoredAccount(
                StoredAccount(user.optString("email", cleanEmail), user.optString("id"), refresh)
            )
            return "Account created and signed in."
        }
        return "Account created. Verify your email, then sign in here."
    }

    fun signIn(email: String, password: String) {
        requireConfigured()
        val cleanEmail = email.trim()
        require(cleanEmail.contains("@")) { "Enter a valid email address." }
        require(password.isNotEmpty()) { "Enter your password." }
        val response = JSONObject(api(
            "/auth/v1/token?grant_type=password",
            "POST",
            JSONObject().put("email", cleanEmail).put("password", password).toString()
        ))
        val user = response.optJSONObject("user")
            ?: error("The authentication response did not include a user.")
        val refresh = response.optString("refresh_token")
        require(refresh.isNotBlank()) { "Sign-in did not return a refresh token." }
        saveStoredAccount(
            StoredAccount(user.optString("email", cleanEmail), user.optString("id"), refresh)
        )
    }

    fun requestPasswordReset(email: String) {
        requireConfigured()
        val cleanEmail = email.trim()
        require(cleanEmail.contains("@")) { "Enter a valid email address." }
        api("/auth/v1/recover", "POST", JSONObject().put("email", cleanEmail).toString())
    }

    /**
     * Imports only administrator-approved public catalogue records into this user's
     * local discovery CRM. Private candidate records are never sent to the admin plane.
     */
    fun importApprovedPublicListings(database: CareerDatabase): Int {
        requireConfigured()
        val account = readStoredAccount() ?: return 0
        val token = refreshAccessToken(account)
        val rows = JSONArray(api(
            "/rest/v1/hco_global_listings?select=id,company,role,location,salary_text,apply_url,description,expires_at,quality_score,quality_flags&moderation_status=eq.approved&order=quality_score.desc&limit=250",
            "GET",
            accessToken = token
        ))
        var imported = 0
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            val url = row.optString("apply_url").trim()
            if (!url.startsWith("https://") || database.existsUrl(url)) continue
            val flags = row.optJSONArray("quality_flags")?.let { values ->
                (0 until values.length()).joinToString(", ") { values.optString(it) }
            }.orEmpty()
            val expiry = row.optString("expires_at").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val opportunity = Opportunity(
                syncId = "catalogue:" + row.optString("id"),
                company = row.optString("company"),
                role = row.optString("role"),
                location = row.optString("location", "Not specified"),
                stipend = row.optString("salary_text", "Not disclosed"),
                duration = "Not specified",
                source = "HCO Verified Catalogue",
                url = url,
                description = row.optString("description"),
                deadline = expiry,
                status = "Discovered",
                matchScore = 0,
                riskLevel = if (flags.isBlank()) "Reviewed" else "Review flags",
                riskNotes = flags,
                resumeProfile = "Not selected",
                coverLetter = "",
                notes = "Imported from HCO admin-approved public catalogue. Quality score: " + row.optInt("quality_score"),
                nextFollowUp = "",
                confirmation = ""
            )
            if (database.insert(opportunity) > 0) imported++
        }
        return imported
    }

    fun signOut() {
        val account = readStoredAccount()
        if (account != null && isConfigured) {
            runCatching {
                val accessToken = refreshAccessToken(account)
                api("/auth/v1/logout", "POST", accessToken = accessToken)
            }
        }
        prefs.edit().remove(SESSION_KEY).apply()
    }

    fun sync(database: CareerDatabase): CloudSyncReport {
        requireConfigured()
        val account = readStoredAccount() ?: error("Sign in before syncing this workspace.")
        require(account.userId.isNotBlank()) { "The saved account is incomplete. Sign in again." }
        val token = refreshAccessToken(account)

        val remoteApplications = JSONArray(api(
            "/rest/v1/career_opportunities?select=*&order=updated_at.asc&limit=1000",
            "GET",
            accessToken = token
        ))
        var applicationsPulled = 0
        for (index in 0 until remoteApplications.length()) {
            val remote = remoteApplications.optJSONObject(index) ?: continue
            if (database.mergeOpportunityFromCloud(remote.toOpportunity())) applicationsPulled++
        }

        val localApplications = database.allForSync()
        uploadBatches(
            "/rest/v1/career_opportunities?on_conflict=user_id,client_id",
            localApplications.map { it.toCloudJson(account.userId) },
            token
        )

        val remoteInterviews = JSONArray(api(
            "/rest/v1/career_interviews?select=*&order=updated_at.asc&limit=1000",
            "GET",
            accessToken = token
        ))
        var interviewsPulled = 0
        for (index in 0 until remoteInterviews.length()) {
            val remote = remoteInterviews.optJSONObject(index) ?: continue
            if (database.mergeInterviewFromCloud(remote.toInterview())) interviewsPulled++
        }

        val localInterviews = database.allInterviewsForSync()
        uploadBatches(
            "/rest/v1/career_interviews?on_conflict=user_id,client_id",
            localInterviews.map { it.toCloudJson(account.userId) },
            token
        )

        return CloudSyncReport(
            applicationsPushed = localApplications.size,
            applicationsPulled = applicationsPulled,
            interviewsPushed = localInterviews.size,
            interviewsPulled = interviewsPulled
        )
    }

    private fun uploadBatches(path: String, records: List<JSONObject>, token: String) {
        records.chunked(100).forEach { batch ->
            val json = JSONArray()
            batch.forEach { json.put(it) }
            api(path, "POST", json.toString(), token, "resolution=merge-duplicates,return=minimal")
        }
    }

    private fun refreshAccessToken(account: StoredAccount): String {
        val response = JSONObject(api(
            "/auth/v1/token?grant_type=refresh_token",
            "POST",
            JSONObject().put("refresh_token", account.refreshToken).toString()
        ))
        val user = response.optJSONObject("user")
        val nextRefresh = response.optString("refresh_token").ifBlank { account.refreshToken }
        saveStoredAccount(
            StoredAccount(
                user?.optString("email")?.ifBlank { account.email } ?: account.email,
                user?.optString("id")?.ifBlank { account.userId } ?: account.userId,
                nextRefresh
            )
        )
        return response.optString("access_token").also {
            require(it.isNotBlank()) { "The session could not be refreshed. Sign in again." }
        }
    }

    private fun api(
        path: String,
        method: String,
        body: String? = null,
        accessToken: String? = null,
        prefer: String? = null
    ): String {
        requireConfigured()
        val connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("apikey", publicApiKey)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Client-Info", "HCO-Android/3.0")
            if (!accessToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer " + accessToken)
            if (!prefer.isNullOrBlank()) setRequestProperty("Prefer", prefer)
            if (body != null) doOutput = true
        }
        try {
            if (body != null) {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    val json = JSONObject(response)
                    json.optString("msg").ifBlank {
                        json.optString("message").ifBlank { json.optString("error_description") }
                    }
                }.getOrDefault("")
                throw IllegalStateException(
                    "Supabase returned HTTP " + status +
                        (if (detail.isBlank()) "." else ": " + detail.take(240))
                )
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun requireConfigured() {
        check(isConfigured) {
            "Cloud accounts are not configured in this build. Set HCO_SUPABASE_URL and " +
                "HCO_SUPABASE_PUBLISHABLE_KEY, apply the Phase 3 SQL migration, then rebuild."
        }
    }

    private fun saveStoredAccount(account: StoredAccount) {
        val json = JSONObject()
            .put("email", account.email)
            .put("user_id", account.userId)
            .put("refresh_token", account.refreshToken)
            .toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(SESSION_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    private fun readStoredAccount(): StoredAccount? {
        val encoded = prefs.getString(SESSION_KEY, null) ?: return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, bytes.copyOfRange(0, 12))
            )
            val json = JSONObject(String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8))
            StoredAccount(
                json.optString("email"),
                json.optString("user_id"),
                json.optString("refresh_token")
            ).takeIf { it.refreshToken.isNotBlank() }
        }.getOrNull()
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun safeWorkspace(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            .take(10).joinToString("") { String.format("%02x", it) }

    private fun Opportunity.toCloudJson(userId: String): JSONObject = JSONObject()
        .put("user_id", userId)
        .put("client_id", syncId)
        .put("company", company)
        .put("role", role)
        .put("location", location)
        .put("stipend", stipend)
        .put("duration", duration)
        .put("source", source)
        .put("url", url)
        .put("description", description)
        .put("deadline", deadline)
        .put("status", status)
        .put("match_score", matchScore)
        .put("risk_level", riskLevel)
        .put("risk_notes", riskNotes)
        .put("resume_profile", resumeProfile)
        .put("cover_letter", coverLetter)
        .put("notes", notes)
        .put("next_follow_up", nextFollowUp)
        .put("confirmation", confirmation)
        .put("created_at", Instant.ofEpochMilli(createdAt).toString())
        .put("updated_at", Instant.ofEpochMilli(updatedAt).toString())
        .put("deleted_at", if (deletedAt > 0) Instant.ofEpochMilli(deletedAt).toString() else JSONObject.NULL)

    private fun JSONObject.toOpportunity(): Opportunity {
        fun millis(key: String): Long = runCatching {
            Instant.parse(optString(key)).toEpochMilli()
        }.getOrDefault(0L)
        return Opportunity(
            syncId = optString("client_id"),
            company = optString("company"),
            role = optString("role"),
            location = optString("location", "Not specified"),
            stipend = optString("stipend", "Not disclosed"),
            duration = optString("duration", "Not specified"),
            source = optString("source", "Cloud sync"),
            url = optString("url"),
            description = optString("description"),
            deadline = optString("deadline"),
            status = optString("status", "Discovered"),
            matchScore = optInt("match_score"),
            riskLevel = optString("risk_level", "Not checked"),
            riskNotes = optString("risk_notes"),
            resumeProfile = optString("resume_profile", "Not selected"),
            coverLetter = optString("cover_letter"),
            notes = optString("notes"),
            nextFollowUp = optString("next_follow_up"),
            confirmation = optString("confirmation"),
            createdAt = millis("created_at").takeIf { it > 0 } ?: System.currentTimeMillis(),
            updatedAt = millis("updated_at").takeIf { it > 0 } ?: System.currentTimeMillis(),
            deletedAt = millis("deleted_at")
        )
    }

    private fun InterviewEvent.toCloudJson(userId: String): JSONObject = JSONObject()
        .put("user_id", userId)
        .put("client_id", syncId)
        .put("opportunity_client_id", opportunitySyncId)
        .put("company", company)
        .put("role", role)
        .put("scheduled_at", Instant.ofEpochMilli(scheduledAt).toString())
        .put("duration_minutes", durationMinutes)
        .put("mode", mode)
        .put("meeting_link", meetingLink)
        .put("interviewer", interviewer)
        .put("notes", notes)
        .put("status", status)
        .put("outcome", outcome)
        .put("created_at", Instant.ofEpochMilli(createdAt).toString())
        .put("updated_at", Instant.ofEpochMilli(updatedAt).toString())
        .put("deleted_at", if (deletedAt > 0) Instant.ofEpochMilli(deletedAt).toString() else JSONObject.NULL)

    private fun JSONObject.toInterview(): InterviewEvent {
        fun millis(key: String): Long = runCatching {
            Instant.parse(optString(key)).toEpochMilli()
        }.getOrDefault(0L)
        return InterviewEvent(
            syncId = optString("client_id"),
            opportunitySyncId = optString("opportunity_client_id"),
            company = optString("company"),
            role = optString("role"),
            scheduledAt = millis("scheduled_at"),
            durationMinutes = optInt("duration_minutes", 45).coerceIn(5, 240),
            mode = optString("mode", "Online"),
            meetingLink = optString("meeting_link"),
            interviewer = optString("interviewer"),
            notes = optString("notes"),
            status = optString("status", "Scheduled"),
            outcome = optString("outcome"),
            createdAt = millis("created_at").takeIf { it > 0 } ?: System.currentTimeMillis(),
            updatedAt = millis("updated_at").takeIf { it > 0 } ?: System.currentTimeMillis(),
            deletedAt = millis("deleted_at")
        )
    }

    private companion object {
        const val SESSION_KEY = "encrypted_supabase_session_v1"
    }
}
