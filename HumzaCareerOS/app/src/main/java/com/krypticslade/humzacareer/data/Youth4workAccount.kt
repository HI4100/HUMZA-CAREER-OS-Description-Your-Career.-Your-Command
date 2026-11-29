package com.krypticslade.humzacareer.data

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Youth4workApplyOutcome(
    val applied: Boolean,
    val message: String,
    val applicationsUrl: String = ""
)

/**
 * First-party Youth4work connection using OAuth 2.1 authorization code + PKCE.
 * The user signs in on Youth4work's own consent page. HCO never collects the
 * provider password. Apply actions are single-job only and must be confirmed
 * in the application UI before this class is called.
 */
class Youth4workAccountRepository(context: Context, workspaceId: String) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(
        "hco_y4w_secure_" + hashWorkspace(workspaceId),
        Context.MODE_PRIVATE
    )
    private val keyAlias = "hco_y4w_" + hashWorkspace(workspaceId)

    val isConnected: Boolean
        get() = readSecureState().optString("refresh_token").isNotBlank()

    fun connectionLabel(): String =
        readSecureState().optString("account_label").ifBlank {
            if (isConnected) "Youth4work account connected" else ""
        }

    fun connectionPermissions(): String =
        readSecureState().optString("scope").ifBlank {
            if (isConnected) "Youth4work account access" else ""
        }

    fun createAuthorizationUrl(): String {
        val stored = readSecureState()
        val metadata = discoverOAuthMetadata()
        var clientId = stored.optString("client_id")
        if (clientId.isBlank()) {
            val registrationEndpoint = metadata.optString("registration_endpoint")
            require(registrationEndpoint.startsWith("https://")) {
                "Youth4work's OAuth server does not publish a dynamic client-registration endpoint."
            }
            val client = JSONObject(postJson(
                registrationEndpoint,
                JSONObject()
                    .put("client_name", "Humza Career OS")
                    .put("client_uri", "https://www.youth4work.com/")
                    .put("redirect_uris", JSONArray().put(REDIRECT_URI))
                    .put("grant_types", JSONArray().put("authorization_code").put("refresh_token"))
                    .put("response_types", JSONArray().put("code"))
                    .put("token_endpoint_auth_method", "none")
                    .put("scope", DEFAULT_SCOPE)
                    .toString()
            ))
            clientId = client.optString("client_id")
            require(clientId.isNotBlank()) {
                "Youth4work's OAuth registration did not return a client ID."
            }
        }

        val authorizationEndpoint = metadata.optString("authorization_endpoint")
        val tokenEndpoint = metadata.optString("token_endpoint")
        require(authorizationEndpoint.startsWith("https://") && tokenEndpoint.startsWith("https://")) {
            "Youth4work's OAuth metadata did not contain secure authorization and token endpoints."
        }
        val verifier = randomUrlSafe(32)
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val state = randomUrlSafe(24)
        val pending = JSONObject(stored.toString())
            .put("client_id", clientId)
            .put("authorization_endpoint", authorizationEndpoint)
            .put("token_endpoint", tokenEndpoint)
            .put("scope", DEFAULT_SCOPE)
            .put("pending_verifier", verifier)
            .put("pending_state", state)
        writeSecureState(pending)

        return authorizationEndpoint +
            "?response_type=code" +
            "&client_id=" + enc(clientId) +
            "&redirect_uri=" + enc(REDIRECT_URI) +
            "&scope=" + enc(DEFAULT_SCOPE) +
            "&code_challenge=" + enc(challenge) +
            "&code_challenge_method=S256" +
            "&state=" + enc(state)
    }

    private fun discoverOAuthMetadata(): JSONObject {
        val root = "https://mcp.youth4work.com"
        val challengedResourceUrl = readResourceMetadataUrlFromChallenge(root)
        val resourceCandidates = listOfNotNull(
            challengedResourceUrl,
            "$root/.well-known/oauth-protected-resource/mcp",
            "$root/.well-known/oauth-protected-resource"
        ).distinct()
        var resourceMetadata: JSONObject? = null
        var lastError: Exception? = null
        for (candidate in resourceCandidates) {
            try {
                require(candidate.startsWith("https://") && candidate.contains("youth4work.com")) {
                    "Youth4work returned an unexpected resource-metadata URL."
                }
                resourceMetadata = JSONObject(getJson(candidate))
                break
            } catch (error: Exception) {
                lastError = error
            }
        }
        val resource = resourceMetadata ?: throw IllegalStateException(
            "Could not discover Youth4work's OAuth protected-resource metadata.",
            lastError
        )
        val servers = resource.optJSONArray("authorization_servers")
        val issuer = servers?.optString(0).orEmpty()
            .ifBlank { resource.optString("issuer") }
            .trimEnd('/')
        require(issuer.startsWith("https://") && issuer.contains("youth4work.com")) {
            "Youth4work returned an unexpected OAuth issuer. The connection was stopped."
        }
        val standardMetadata = issuer + "/.well-known/oauth-authorization-server"
        return JSONObject(getJson(standardMetadata)).also { metadata ->
            require(metadata.optString("issuer").trimEnd('/') == issuer) {
                "The OAuth metadata issuer did not match the discovered Youth4work issuer."
            }
            require(metadata.optString("authorization_endpoint").startsWith("https://")) {
                "The OAuth authorization endpoint is missing or not secure."
            }
            require(metadata.optString("token_endpoint").startsWith("https://")) {
                "The OAuth token endpoint is missing or not secure."
            }
        }
    }

    private fun readResourceMetadataUrlFromChallenge(root: String): String? {
        val connection = (URL("$root/mcp").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            runCatching { connection.responseCode }
            val challenge = connection.getHeaderField("WWW-Authenticate").orEmpty()
            val match = Regex("""resource_metadata\s*=\s*"?([^",\s]+)""", RegexOption.IGNORE_CASE)
                .find(challenge)
            match?.groupValues?.getOrNull(1)?.takeIf {
                it.startsWith("https://") && it.contains("youth4work.com")
            }
        } finally {
            connection.disconnect()
        }
    }

    fun completeAuthorizationCallback(callbackUrl: String): String {
        val uri = Uri.parse(callbackUrl)
        require(uri.scheme == "hco" && uri.host == "oauth.youth4work" && uri.path == "/callback") {
            "This does not look like a Youth4work sign-in return link."
        }
        val providerError = uri.getQueryParameter("error")
        if (!providerError.isNullOrBlank()) {
            throw IllegalStateException(
                "Youth4work sign-in was not completed: " +
                    (uri.getQueryParameter("error_description") ?: providerError)
            )
        }
        val code = uri.getQueryParameter("code").orEmpty()
        val returnedState = uri.getQueryParameter("state").orEmpty()
        require(code.isNotBlank()) { "Youth4work did not return an authorization code." }

        val stored = readSecureState()
        val expectedState = stored.optString("pending_state")
        require(expectedState.isNotBlank() && constantTimeEquals(expectedState, returnedState)) {
            "The sign-in state did not match. Start the Youth4work connection again."
        }
        val verifier = stored.optString("pending_verifier")
        val clientId = stored.optString("client_id")
        require(verifier.isNotBlank() && clientId.isNotBlank()) {
            "The sign-in request expired. Start the Youth4work connection again."
        }

        val tokenEndpoint = stored.optString("token_endpoint")
        require(tokenEndpoint.startsWith("https://") && tokenEndpoint.contains("youth4work.com")) {
            "The Youth4work sign-in session is missing a trusted token endpoint. Start the connection again."
        }
        val token = JSONObject(postForm(
            tokenEndpoint,
            linkedMapOf(
                "grant_type" to "authorization_code",
                "client_id" to clientId,
                "code" to code,
                "redirect_uri" to REDIRECT_URI,
                "code_verifier" to verifier
            )
        ))
        val access = token.optString("access_token")
        val refresh = token.optString("refresh_token")
        require(access.isNotBlank() && refresh.isNotBlank()) {
            "Youth4work did not return the access and refresh tokens required for a persistent connection."
        }
        val user = token.optJSONObject("user")
        val finalState = JSONObject()
            .put("client_id", clientId)
            .put("token_endpoint", tokenEndpoint)
            .put("scope", token.optString("scope").ifBlank { stored.optString("scope", DEFAULT_SCOPE) })
            .put("access_token", access)
            .put("refresh_token", refresh)
            .put("expires_at", System.currentTimeMillis() + token.optLong("expires_in", 3600L) * 1000L)
            .put("account_label", user?.optString("email").orEmpty().ifBlank { "Youth4work account connected" })
        writeSecureState(finalState)
        return "Youth4work connected. You can now approve individual applications from the HCO queue."
    }

    fun listMyApplications(): List<Opportunity> {
        check(isConnected) { "Connect your Youth4work account in Settings first." }
        val raw = authenticatedPost("/mcp/api/v1/tools/list_my_applications", "{}")
        val root = unwrapToolResult(JSONObject(raw))
        val rows = root.optJSONArray("applications")
            ?: root.optJSONArray("jobs")
            ?: root.optJSONArray("items")
            ?: JSONArray()
        return (0 until rows.length()).mapNotNull { index ->
            val item = rows.optJSONObject(index) ?: return@mapNotNull null
            val jobId = item.optString("jobId")
                .ifBlank { item.optString("job_id") }
                .ifBlank { item.optString("id") }
            val title = item.optString("title").ifBlank { item.optString("role") }
            val company = item.optString("company").ifBlank { item.optString("companyName") }
            if (title.isBlank()) return@mapNotNull null
            val url = item.optString("url")
                .ifBlank { item.optString("jobUrl") }
                .ifBlank {
                    jobId.toIntOrNull()?.let { "https://www.youth4work.com/jobs/" + it } ?: ""
                }
            if (!url.startsWith("https://")) return@mapNotNull null
            val city = item.optString("city").ifBlank { item.optString("location") }
            val appliedOn = item.optString("appliedOn").ifBlank { item.optString("applied_on") }
            val live = item.optBoolean("stillLive", item.optBoolean("still_live", true))
            val proof = "Youth4work list_my_applications confirmed an existing application" +
                (if (appliedOn.isBlank()) "" else " on " + appliedOn) +
                (if (jobId.isBlank()) "" else " · job ID " + jobId)
            Opportunity(
                company = company.ifBlank { "Youth4work employer" },
                role = title,
                location = city.ifBlank { "India / not specified" },
                source = "Youth4work",
                url = url,
                description = "Provider application history. Still live: " + live,
                status = "Submitted",
                confirmation = proof,
                notes = "Synced from your signed-in Youth4work applications list.",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }.distinctBy { it.url }
    }

    fun uploadResume(fileName: String, bytes: ByteArray): String {
        check(isConnected) { "Connect your Youth4work account before uploading a resume." }
        val cleanName = fileName.substringAfterLast('/').trim().take(180)
        val extension = cleanName.substringAfterLast('.', "").lowercase()
        require(extension in setOf("pdf", "doc", "docx", "txt")) {
            "Youth4work accepts PDF, DOC, DOCX or TXT resumes."
        }
        require(bytes.isNotEmpty() && bytes.size <= 5 * 1024 * 1024) {
            "Choose a resume file smaller than 5 MB."
        }
        val payload = JSONObject()
            .put("file_name", cleanName)
            .put("content_base64", Base64.encodeToString(bytes, Base64.NO_WRAP))
        val raw = authenticatedPost(
            "/mcp/api/v1/tools/upload_resume",
            payload.toString()
        )
        val response = unwrapToolResult(JSONObject(raw))
        if (response.has("success") && !response.optBoolean("success")) {
            throw IllegalStateException(
                response.optString("message").ifBlank { "Youth4work did not confirm the resume upload." }
            )
        }
        return response.optString("message").ifBlank {
            "Youth4work accepted the resume upload request. Check your profile's CV section to confirm it is visible."
        }
    }

    fun applyToJob(jobId: Int): Youth4workApplyOutcome {
        require(jobId > 0) { "This Youth4work listing does not include a valid job ID." }
        check(isConnected) { "Connect your Youth4work account in Settings before applying." }
        val responseText = authenticatedPost(
            "/mcp/api/v1/tools/apply_job",
            JSONObject().put("job_id", jobId).toString()
        )
        val response = unwrapToolResult(JSONObject(responseText))
        val applied = response.optBoolean("applied", false) ||
            response.optString("status").equals("applied", ignoreCase = true)
        val message = response.optString("message").ifBlank {
            if (applied) "Youth4work confirmed the application." else "Youth4work did not confirm that the application was submitted."
        }
        return Youth4workApplyOutcome(
            applied = applied,
            message = message,
            applicationsUrl = response.optString("myJobsPage")
                .ifBlank { response.optString("applicationsUrl") }
                .ifBlank { response.optString("url") }
        )
    }

    fun setNativeAutoApply(enabled: Boolean): String {
        check(isConnected) { "Connect your Youth4work account before changing provider settings." }
        val raw = authenticatedPost(
            "/mcp/api/v1/tools/update_settings",
            JSONObject().put("auto_apply", enabled).toString()
        )
        val response = unwrapToolResult(JSONObject(raw))
        if (response.has("success") && !response.optBoolean("success")) {
            throw IllegalStateException(
                response.optString("message").ifBlank { "Youth4work did not confirm the setting change." }
            )
        }
        return response.optString("message").ifBlank {
            "Youth4work accepted the setting request. Check your Youth4work profile settings to verify the final state."
        }
    }

    fun disconnectOnThisDevice() {
        val stored = readSecureState()
        writeSecureState(JSONObject().put("client_id", stored.optString("client_id")))
    }

    private fun authenticatedPost(path: String, body: String): String {
        val state = readSecureState()
        var token = freshAccessToken(state)
        return try {
            postJson("https://mcp.youth4work.com" + path, body, token)
        } catch (error: ProviderHttpException) {
            if (error.statusCode != 401) throw error
            token = refreshAccessToken(readSecureState())
            postJson("https://mcp.youth4work.com" + path, body, token)
        }
    }

    private fun freshAccessToken(state: JSONObject): String {
        val access = state.optString("access_token")
        val expiry = state.optLong("expires_at", 0L)
        if (access.isNotBlank() && expiry > System.currentTimeMillis() + 60_000L) return access
        return refreshAccessToken(state)
    }

    private fun refreshAccessToken(state: JSONObject): String {
        val refresh = state.optString("refresh_token")
        val clientId = state.optString("client_id")
        require(refresh.isNotBlank() && clientId.isNotBlank()) {
            "The Youth4work connection expired. Connect the account again in Settings."
        }
        val tokenEndpoint = state.optString("token_endpoint")
        require(tokenEndpoint.startsWith("https://") && tokenEndpoint.contains("youth4work.com")) {
            "The Youth4work connection is missing its token endpoint. Reconnect in Settings."
        }
        val response = JSONObject(postForm(
            tokenEndpoint,
            linkedMapOf(
                "grant_type" to "refresh_token",
                "client_id" to clientId,
                "refresh_token" to refresh
            )
        ))
        val access = response.optString("access_token")
        val nextRefresh = response.optString("refresh_token").ifBlank { refresh }
        require(access.isNotBlank()) { "Youth4work could not refresh the connection. Reconnect in Settings." }
        val updated = JSONObject(state.toString())
            .put("access_token", access)
            .put("refresh_token", nextRefresh)
            .put("scope", response.optString("scope").ifBlank { state.optString("scope", DEFAULT_SCOPE) })
            .put("expires_at", System.currentTimeMillis() + response.optLong("expires_in", 3600L) * 1000L)
        writeSecureState(updated)
        return access
    }

    private fun unwrapToolResult(root: JSONObject): JSONObject {
        root.optJSONObject("result")?.let { return it }
        val content = root.optJSONArray("content")
        if (content != null) {
            for (index in 0 until content.length()) {
                val text = content.optJSONObject(index)?.optString("text").orEmpty()
                if (text.startsWith("{")) {
                    val parsed = runCatching { JSONObject(text) }.getOrNull()
                    if (parsed != null) return parsed
                }
            }
        }
        return root
    }

    private fun getJson(endpoint: String): String {
        require(endpoint.startsWith("https://")) { "Only HTTPS provider endpoints are allowed." }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HCO-Android/3.0 OAuth metadata discovery")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("OAuth metadata endpoint returned HTTP " + status)
            }
            require(response.length <= 512_000) { "OAuth metadata response exceeded the size limit." }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun postJson(endpoint: String, body: String, accessToken: String? = null): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer " + accessToken)
            }
        }
        return readResponse(connection, body.toByteArray(Charsets.UTF_8))
    }

    private fun postForm(endpoint: String, fields: Map<String, String>): String {
        val body = fields.entries.joinToString("&") {
            enc(it.key) + "=" + enc(it.value)
        }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        return readResponse(connection, body.toByteArray(Charsets.UTF_8))
    }

    private fun readResponse(connection: HttpURLConnection, body: ByteArray): String {
        try {
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    val json = JSONObject(response)
                    json.optString("error_description").ifBlank {
                        json.optString("message").ifBlank { json.optString("error") }
                    }
                }.getOrDefault("")
                throw ProviderHttpException(status, detail)
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun writeSecureState(state: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(state.toString().toByteArray(Charsets.UTF_8))
        prefs.edit().putString(STATE_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    private fun readSecureState(): JSONObject {
        val encoded = prefs.getString(STATE_KEY, null) ?: return JSONObject()
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, bytes.copyOfRange(0, 12))
            )
            JSONObject(String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8))
        }.getOrDefault(JSONObject())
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

    private fun randomUrlSafe(size: Int): String {
        val bytes = ByteArray(size)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
    }

    private fun hashWorkspace(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .take(10)
            .joinToString("") { String.format("%02x", it) }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun constantTimeEquals(expected: String, actual: String): Boolean =
        MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            actual.toByteArray(Charsets.UTF_8)
        )

    private class ProviderHttpException(
        val statusCode: Int,
        message: String
    ) : IllegalStateException(
        "Youth4work returned HTTP " + statusCode +
            if (message.isBlank()) "." else ": " + message.take(240)
    )

    private companion object {
        const val STATE_KEY = "encrypted_youth4work_oauth_state_v1"
        const val REDIRECT_URI = "hco://oauth.youth4work/callback"
        const val DEFAULT_SCOPE = "youth4work offline_access"
    }
}
