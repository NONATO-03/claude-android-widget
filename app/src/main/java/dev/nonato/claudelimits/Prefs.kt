package dev.nonato.claudelimits

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "claude_limits"
    private const val KEY_TOKEN = "oauth_token"
    private const val KEY_USAGE = "usage_json"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val KEY_ERROR = "last_error"

    const val ERROR_AUTH = "auth"
    const val ERROR_RATE_LIMIT = "rate_limit"
    const val ERROR_NETWORK = "network"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun token(context: Context): String? =
        prefs(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun setToken(context: Context, token: String) {
        prefs(context).edit()
            .putString(KEY_TOKEN, token.trim())
            .remove(KEY_ERROR)
            .apply()
    }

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
}
