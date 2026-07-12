package com.cleverclone.keyboard

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Thin client for the ASP.NET Core backend. Keep this dumb - all the actual AI logic
 * lives server-side (WritingAssistant.cs) so you can change prompts/models without
 * shipping a new app version.
 */
class WritingApiClient(
    private val baseUrl: String = "https://api.cleverclone.app",
    private val tokenProvider: () -> String = { AuthStore.getJwt() } // store JWT from your auth flow
) {
    private val client = OkHttpClient()
    private val jsonMedia = "application/json".toMediaType()

    suspend fun fixGrammar(text: String): String = callApi("grammar", text)
    suspend fun rewriteTone(text: String, tone: String): String = callApi("tone", text, mapOf("tone" to tone))
    suspend fun paraphrase(text: String): String = callApi("paraphrase", text)
    suspend fun translate(text: String, targetLanguage: String): String = callApi("translate", text, mapOf("targetLanguage" to targetLanguage))

    private suspend fun callApi(endpoint: String, text: String, extraParams: Map<String, String> = emptyMap()): String = withContext(Dispatchers.IO) {
        val json = JSONObject().put("text", text)
        extraParams.forEach { (k, v) -> json.put(k, v) }
        
        val body = json.toString().toRequestBody(jsonMedia)
        val request = Request.Builder()
            .url("$baseUrl/api/writing/$endpoint")
            .addHeader("Authorization", "Bearer ${tokenProvider()}")
            .post(body)
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext text
            val responseJson = JSONObject(resp.body?.string() ?: "{}")
            responseJson.optString("result", text)
        }
    }
}

object AuthStore {
    fun getJwt(): String = "" // TODO: read from EncryptedSharedPreferences after login
}
