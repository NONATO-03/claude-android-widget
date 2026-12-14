package dev.nonato.claudelimits

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.text.DateFormat
import java.util.Date

class ClaudeLimitWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, buildViews(context)) }
        UsageWorker.fetchNow(context)
    }

    override fun onEnabled(context: Context) {
        UsageWorker.schedulePeriodic(context)
    }

    override fun onDisabled(context: Context) {
        UsageWorker.cancelPeriodic(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            UsageWorker.fetchNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "dev.nonato.claudelimits.action.REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ClaudeLimitWidget::class.java))
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_claude_limits)

            val connected = Prefs.isConnected(context)
            val authError = Prefs.lastError(context) == Prefs.ERROR_AUTH

            // The gear always opens setup.
            val configIntent = Intent(context, ConfigActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val configPending = PendingIntent.getActivity(
                context, 0, configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_settings, configPending)

            // Tapping the widget opens the Claude app once signed in, setup otherwise.
            val claudeIntent = if (connected && !authError) ClaudeApp.launchIntent(context) else null
            views.setOnClickPendingIntent(
                R.id.widget_root,
                if (claudeIntent == null) configPending
                else PendingIntent.getActivity(
                    context, 2, claudeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // The refresh glyph re-fetches usage.
            val refreshIntent = Intent(context, ClaudeLimitWidget::class.java)
                .setAction(ACTION_REFRESH)
            views.setOnClickPendingIntent(
                R.id.btn_refresh,
                PendingIntent.getBroadcast(
                    context, 1, refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val usage = Prefs.usage(context)

            if (!connected || usage == null) {
                views.setViewVisibility(R.id.content, View.GONE)
                views.setViewVisibility(R.id.empty, View.VISIBLE)
                val hint = when {
                    !connected -> R.string.empty_hint_no_token
                    authError -> authErrorText(context)
                    Prefs.lastError(context) == Prefs.ERROR_NETWORK -> R.string.status_offline
                    else -> R.string.empty_hint_loading
                }
                views.setTextViewText(R.id.empty_hint, context.getString(hint))
                return views
            }

            views.setViewVisibility(R.id.content, View.VISIBLE)
            views.setViewVisibility(R.id.empty, View.GONE)

            bindMeter(
                context, views, usage.session,
                R.id.session_meta, R.id.session_pct, R.id.session_bar, R.id.session_bar_hot
            )
            bindMeter(
                context, views, usage.weekly,
                R.id.weekly_meta, R.id.weekly_pct, R.id.weekly_bar, R.id.weekly_bar_hot
            )

            val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(usage.fetchedAt))
            views.setTextViewText(R.id.txt_updated, time)
            views.setTextViewText(R.id.txt_status, statusLine(context, usage))
            return views
        }

        private fun bindMeter(
            context: Context,
            views: RemoteViews,
            window: LimitWindow?,
            metaId: Int,
            pctId: Int,
            barId: Int,
            hotBarId: Int
        ) {
            if (window == null) {
                views.setTextViewText(pctId, context.getString(R.string.value_unknown))
                views.setTextViewText(metaId, "")
                views.setProgressBar(barId, 100, 0, false)
                views.setViewVisibility(barId, View.VISIBLE)
                views.setViewVisibility(hotBarId, View.GONE)
                return
            }

            views.setTextViewText(pctId, context.getString(R.string.percent_format, window.utilization))
            views.setTextViewText(metaId, window.resetLabel(context) ?: "")

            // RemoteViews can't swap a ProgressBar's drawable, so a warm and a hot
            // bar are stacked and toggled instead.
            views.setViewVisibility(barId, if (window.isHot) View.GONE else View.VISIBLE)
            views.setViewVisibility(hotBarId, if (window.isHot) View.VISIBLE else View.GONE)
            views.setProgressBar(barId, 100, window.utilization, false)
            views.setProgressBar(hotBarId, 100, window.utilization, false)
            views.setTextColor(
                pctId,
                context.getColor(if (window.isHot) R.color.claude_hot else R.color.claude_ink)
            )
        }

        private fun authErrorText(context: Context): Int =
            if (Prefs.authMode(context) == Prefs.MODE_WEB) R.string.status_session_expired
            else R.string.status_auth_error

        private fun statusLine(context: Context, usage: Usage): String {
            when (Prefs.lastError(context)) {
                Prefs.ERROR_AUTH -> return context.getString(authErrorText(context))
                Prefs.ERROR_RATE_LIMIT -> return context.getString(R.string.status_rate_limited)
                Prefs.ERROR_NETWORK -> return context.getString(R.string.status_offline)
            }
            val peak = maxOf(usage.session?.utilization ?: 0, usage.weekly?.utilization ?: 0)
            val res = when {
                peak < 40 -> R.string.status_calm
                peak < 70 -> R.string.status_warming
                peak < LimitWindow.HOT_THRESHOLD -> R.string.status_hot
                else -> R.string.status_redline
            }
            return context.getString(res)
        }
    }
}
