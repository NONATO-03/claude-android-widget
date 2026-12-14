package dev.nonato.claudelimits

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AuthException(message: String) : Exception(message)
class RateLimitException(message: String) : Exception(message)
class NotConnectedException : Exception("Not signed in")
class NotFoundException(message: String) : Exception(message)
class BotCheckException(message: String) : Exception(message)

/**
 * Reads the 5-hour session window and the 7-day weekly window.
 *
 * Two sources report the same numbers:
 *  - claude.ai's own Settings → Usage page, using the session of the account
 *    the person signed into inside this app (no key needed);
 *  - the endpoint behind Claude Code's /usage, with a pasted OAuth token.
 */
object UsageApi {

    const val CLAUDE_AI = "https://claude.ai"
    private const val OAUTH_ENDPOINT = "https://api.anthropic.com/api/oauth/usage"

    /** Fetches with whichever sign-in the person set up. */
    fun fetch(context: Context): Usage = when (Prefs.authMode(context)) {
        Prefs.MODE_WEB -> fetchWeb(context)
        Prefs.MODE_TOKEN -> fetchWithToken(Prefs.token(context) ?: throw NotConnectedException())
        else -> throw NotConnectedException()
    }

    // --- claude.ai session ---------------------------------------------------

    fun fetchWeb(context: Context): Usage {
        val cookies = currentCookies(context) ?: throw NotConnectedException()
        val userAgent = Prefs.webUserAgent(context) ?: defaultUserAgent(context)
        return try {
            fetchWebWith(context, cookies) { webGet(it, cookies, userAgent) }
        } catch (e: BotCheckException) {
            // Plain HTTP was turned away by the site's bot check: ask a real browser engine.
            fetchWebWith(context, cookies) { WebViewFetcher.get(context, it) }
        }
    }

    private fun fetchWebWith(context: Context, cookies: String, get: (String) -> String): Usage {
        val orgId = Prefs.orgId(context) ?: resolveOrg(context, cookies, get)
        return try {
            Usage.parse(get(usageUrl(orgId)))
        } catch (e: NotFoundException) {
            // The cached organization is gone (plan change, left a team): pick again once.
            Prefs.setOrg(context, null, null)
            Usage.parse(get(usageUrl(resolveOrg(context, cookies, get))))
        }
    }

    private fun usageUrl(orgId: String) = "$CLAUDE_AI/api/organizations/$orgId/usage"

    /** Picks the organization whose plan has the limits, remembering it. */
    private fun resolveOrg(context: Context, cookies: String, get: (String) -> String): String {
        val orgs = JSONArray(get("$CLAUDE_AI/api/organizations"))
        if (orgs.length() == 0) throw AuthException("No organizations on this account")

        val lastActive = cookieValue(cookies, "lastActiveOrg")
        var best: JSONObject? = null
        var bestScore = -1
        for (i in 0 until orgs.length()) {
            val org = orgs.getJSONObject(i)
            val caps = org.optJSONArray("capabilities")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it) }
            } ?: emptyList()
            var score = 0
            if ("chat" in caps) score += 1
            if (caps.any { it.startsWith("claude_pro") || it.startsWith("claude_max") }) score += 2
            if (org.optString("uuid") == lastActive) score += 4
            if (score > bestScore) {
                best = org
                bestScore = score
            }
        }
        val chosen = best ?: orgs.getJSONObject(0)
        val id = chosen.getString("uuid")
        Prefs.setOrg(context, id, chosen.optString("name").ifEmpty { null })
        return id
    }


    private fun webGet(url: String, cookies: String, userAgent: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Cookie", cookies)
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Referer", "$CLAUDE_AI/settings/usage")

            val code = connection.responseCode
            val isJson = connection.contentType?.contains("json") == true
            return when {
                code == HttpURLConnection.HTTP_OK ->
                    connection.inputStream.bufferedReader().use { it.readText() }
                code == HttpURLConnection.HTTP_UNAUTHORIZED ->
                    throw AuthException("Session rejected (HTTP $code)")
                // A JSON 403 is claude.ai refusing the session; an HTML one is the
                // site's bot check, which a browser engine passes.
                code == HttpURLConnection.HTTP_FORBIDDEN && isJson ->
                    throw AuthException("Session refused (HTTP $code)")
                code == HttpURLConnection.HTTP_FORBIDDEN || code == 503 ->
                    throw BotCheckException("Bot check (HTTP $code)")
                code in 300..399 ->
                    throw AuthException("Redirected to sign-in (HTTP $code)")
                code == HttpURLConnection.HTTP_NOT_FOUND -> throw NotFoundException(url)
                code == 429 -> throw RateLimitException("claude.ai is rate limiting (HTTP 429)")
                else -> throw Exception("Unexpected response (HTTP $code)")
            }
        } finally {
            connection.disconnect()
        }
    }

    /** The WebView's cookies are freshest; the stored copy is the fallback. */
    private fun currentCookies(context: Context): String? {
        val live = try {
            CookieManager.getInstance().getCookie(CLAUDE_AI)
        } catch (_: Throwable) {
            null
        }
        if (live != null && live.contains("sessionKey=")) {
            Prefs.updateWebCookies(context, live)
            return live
        }
        return Prefs.webCookies(context)
    }

    private fun defaultUserAgent(context: Context): String = try {
        WebSettings.getDefaultUserAgent(context)
    } catch (_: Throwable) {
        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 (KHTML, like Gecko) Chrome Mobile Safari/537.36"
    }

    private fun cookieValue(cookies: String, name: String): String? =
        cookies.split(';').map { it.trim() }
            .firstOrNull { it.startsWith("$name=") }
            ?.substringAfter('=')

    // --- Claude Code token -----------------------------------------------------

    fun fetchWithToken(token: String): Usage {
        val connection = URL(OAUTH_ENDPOINT).openConnection() as HttpURLConnection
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
