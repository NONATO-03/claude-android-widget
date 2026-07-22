package dev.nonato.claudelimits

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

class ConfigActivity : Activity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If the launcher cancels configuration, no widget should be added.
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED, resultIntent())
        }

        val input = findViewById<EditText>(R.id.input_token)
        val save = findViewById<Button>(R.id.btn_save)
        val skipCheck = findViewById<TextView>(R.id.btn_save_anyway)
        val status = findViewById<TextView>(R.id.txt_result)

        Prefs.token(this)?.let { input.setText(it) }

        save.setOnClickListener {
            val token = input.text.toString().trim()
            if (token.isEmpty()) {
                status.text = getString(R.string.config_error_empty)
                return@setOnClickListener
            }
            save.isEnabled = false
            status.text = getString(R.string.config_checking)
            Thread {
                try {
                    val usage = UsageApi.fetch(token)
                    Prefs.setToken(this, token)
                    Prefs.saveUsage(this, usage)
                    runOnUiThread { finishConfigured() }
                } catch (e: AuthException) {
                    runOnUiThread {
                        save.isEnabled = true
                        status.text = getString(R.string.config_error_auth)
                    }
                } catch (e: RateLimitException) {
                    // Endpoint is throttling; the token may still be fine, so keep it.
                    Prefs.setToken(this, token)
                    runOnUiThread { finishConfigured() }
                } catch (e: Exception) {
                    runOnUiThread {
                        save.isEnabled = true
                        status.text = getString(R.string.config_error_network)
                    }
                }
            }.start()
        }

        skipCheck.setOnClickListener {
            val token = input.text.toString().trim()
            if (token.isEmpty()) {
                status.text = getString(R.string.config_error_empty)
                return@setOnClickListener
            }
            Prefs.setToken(this, token)
            finishConfigured()
        }
    }

    private fun finishConfigured() {
        UsageWorker.schedulePeriodic(this)
        UsageWorker.fetchNow(this)
        ClaudeLimitWidget.updateAll(this)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, resultIntent())
        }
        finish()
    }

    private fun resultIntent(): Intent =
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
