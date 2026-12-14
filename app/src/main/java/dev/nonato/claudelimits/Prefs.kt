package dev.nonato.claudelimits

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "claude_limits"
    private const val KEY_AUTH_MODE = "auth_mode"
    private const val KEY_TOKEN = "oauth_token"
    private const val KEY_COOKIES = "web_cookies"
    private const val KEY_USER_AGENT = "web_user_agent"
    private const val KEY_ORG_ID = "web_org_id"
    private const val KEY_ORG_NAME = "web_org_name"
    private const val KEY_USAGE = "usage_json"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val KEY_ERROR = "last_error"

    /** Signed in to claude.ai inside the app — no key needed. */
    const val MODE_WEB = "web"

    /** Pasted Claude Code OAuth token (advanced fallback). */
    const val MODE_TOKEN = "token"

    const val ERROR_AUTH = "auth"
    const val ERROR_RATE_LIMIT = "rate_limit"
    const val ERROR_NETWORK = "network"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun authMode(context: Context): String? {
        val p = prefs(context)
        // Installs from before v2 only had a token.
        return p.getString(KEY_AUTH_MODE, null)
            ?: if (p.getString(KEY_TOKEN, null).isNullOrBlank()) null else MODE_TOKEN
    }

    fun isConnected(context: Context): Boolean = when (authMode(context)) {
        MODE_WEB -> webCookies(context) != null
        MODE_TOKEN -> token(context) != null
        else -> false
    }

    // --- Claude Code token -------------------------------------------------

    fun token(context: Context): String? =
        prefs(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun setToken(context: Context, token: String) {
        prefs(context).edit()
            .putString(KEY_AUTH_MODE, MODE_TOKEN)
            .putString(KEY_TOKEN, token.trim())
            .remove(KEY_ERROR)
            .apply()
    }

    // --- claude.ai web session ---------------------------------------------

    fun webCookies(context: Context): String? =
        prefs(context).getString(KEY_COOKIES, null)?.takeIf { it.contains("sessionKey=") }

    fun webUserAgent(context: Context): String? = prefs(context).getString(KEY_USER_AGENT, null)

    fun setWebSession(context: Context, cookies: String, userAgent: String?) {
        prefs(context).edit()
            .putString(KEY_AUTH_MODE, MODE_WEB)
            .putString(KEY_COOKIES, cookies)
            .putString(KEY_USER_AGENT, userAgent)
            .remove(KEY_ORG_ID)
            .remove(KEY_ORG_NAME)
            .remove(KEY_ERROR)
            .apply()
    }

    /** Keeps the stored cookies in step with the WebView's cookie jar. */
    fun updateWebCookies(context: Context, cookies: String) {
        prefs(context).edit().putString(KEY_COOKIES, cookies).apply()
    }

    fun orgId(context: Context): String? = prefs(context).getString(KEY_ORG_ID, null)

    fun orgName(context: Context): String? = prefs(context).getString(KEY_ORG_NAME, null)

    fun setOrg(context: Context, id: String?, name: String?) {
        prefs(context).edit().putString(KEY_ORG_ID, id).putString(KEY_ORG_NAME, name).apply()
    }

    // --- Cached usage --------------------------------------------------------

    fun usage(context: Context): Usage? {
        val json = prefs(context).getString(KEY_USAGE, null) ?: return null
        return try {
            Usage.parse(json, prefs(context).getLong(KEY_FETCHED_AT, 0L))
        } catch (_: Exception) {
            null
        }
    }

    fun saveUsage(context: Context, usage: Usage) {
        prefs(context).edit()
            .putString(KEY_USAGE, usage.toJson())
            .putLong(KEY_FETCHED_AT, usage.fetchedAt)
            .remove(KEY_ERROR)
            .apply()
    }

    fun lastError(context: Context): String? = prefs(context).getString(KEY_ERROR, null)

    fun setError(context: Context, error: String) {
        prefs(context).edit().putString(KEY_ERROR, error).apply()
    }

    /** Forgets every credential and cached number. */
    fun signOut(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
