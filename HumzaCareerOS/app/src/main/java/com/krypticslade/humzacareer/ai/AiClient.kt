package com.krypticslade.humzacareer.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AiClient(
    private val baseUrl: String,
    private val model: String,
    private val apiKey: String
) {
    suspend fun complete(prompt: String): String = withContext(Dispatchers.IO) {
        require(baseUrl.startsWith("https://", ignoreCase = true)) {
            "AI endpoint must use HTTPS."
        }
        require(apiKey.isNotBlank()) { "Add your AI API key in Settings first." }
        require(model.isNotBlank()) { "Enter a model name in Settings." }

        val endpoint = if (baseUrl.trimEnd('/').endsWith("/chat/completions")) {
            baseUrl.trim()
        } else {
            baseUrl.trimEnd('/') + "/chat/completions"
        }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", 0.35)
                put("messages", JSONArray().put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are a careful career assistant. Never invent user qualifications, employment history, company facts, salary details, or eligibility. Clearly label unknowns.")
                }).put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                }))
            }
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "AI request failed (HTTP $code). Check your endpoint, model and key.")
            }
            val root = JSONObject(body)
            root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("The AI provider returned an empty response.")
        } finally {
            connection.disconnect()
        }
    }
}
