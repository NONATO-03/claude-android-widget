package dev.nonato.claudelimits

import java.net.HttpURLConnection
import java.net.URL

class AuthException(message: String) : Exception(message)
class RateLimitException(message: String) : Exception(message)

/**
 * Client for the endpoint that backs Claude Code's own /usage command.
 * It reports utilization (0–100) and reset time for the 5-hour session
 * window and the 7-day weekly window.
 */
object UsageApi {

    private const val ENDPOINT = "https://api.anthropic.com/api/oauth/usage"

    fun fetch(token: String): Usage {
        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("anthropic-beta", "oauth-2025-04-20")
            connection.setRequestProperty("Accept", "application/json")

            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    return Usage.parse(body)
                }
                HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                    throw AuthException("Token rejected (HTTP $code)")
                429 ->
                    throw RateLimitException("Usage endpoint is rate limiting (HTTP 429)")
                else ->
                    throw Exception("Unexpected response (HTTP $code)")
            }
        } finally {
            connection.disconnect()
        }
    }
}
