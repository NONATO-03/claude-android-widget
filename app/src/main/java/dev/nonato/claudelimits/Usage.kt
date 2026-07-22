package dev.nonato.claudelimits

import org.json.JSONObject
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** One rate-limit window as reported by the OAuth usage endpoint. */
data class LimitWindow(
    /** Percent of the window already used, 0–100. */
    val utilization: Int,
    /** ISO-8601 timestamp of when the window resets, or null if unknown. */
    val resetsAt: String?
) {
    val isHot: Boolean get() = utilization >= HOT_THRESHOLD

    /** "resets 18:00" for same-day resets, "resets Tue 09:00" otherwise. */
    fun resetLabel(): String? {
        val iso = resetsAt ?: return null
        return try {
            val target = OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
            val hours = Duration.between(ZonedDateTime.now(), target).toHours()
            val pattern = if (hours < 24) "HH:mm" else "EEE HH:mm"
            "resets " + target.format(DateTimeFormatter.ofPattern(pattern))
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val HOT_THRESHOLD = 85

        fun fromJson(obj: JSONObject?): LimitWindow? {
            obj ?: return null
            val utilization = obj.optDouble("utilization", Double.NaN)
            if (utilization.isNaN()) return null
            return LimitWindow(
                utilization = utilization.toInt().coerceIn(0, 100),
                resetsAt = obj.optString("resets_at").ifEmpty { null }
            )
        }
    }
}

/** Snapshot of Claude Code usage limits. */
data class Usage(
    val session: LimitWindow?,
    val weekly: LimitWindow?,
    val fetchedAt: Long
) {
    fun toJson(): String = JSONObject().apply {
        session?.let {
            put("five_hour", JSONObject().put("utilization", it.utilization).put("resets_at", it.resetsAt ?: JSONObject.NULL))
        }
        weekly?.let {
            put("seven_day", JSONObject().put("utilization", it.utilization).put("resets_at", it.resetsAt ?: JSONObject.NULL))
        }
        put("fetched_at", fetchedAt)
    }.toString()

    companion object {
        fun parse(json: String, fetchedAt: Long = System.currentTimeMillis()): Usage {
            val root = JSONObject(json)
            return Usage(
                session = LimitWindow.fromJson(root.optJSONObject("five_hour")),
                weekly = LimitWindow.fromJson(root.optJSONObject("seven_day")),
                fetchedAt = root.optLong("fetched_at", fetchedAt)
            )
        }
    }
}
