package dev.nonato.claudelimits

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

class ConfigActivity : Activity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private lateinit var account: TextView
    private lateinit var login: Button
    private lateinit var logout: TextView
    private lateinit var status: TextView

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

        account = findViewById(R.id.txt_account)
        login = findViewById(R.id.btn_login)
        logout = findViewById(R.id.btn_logout)
        status = findViewById(R.id.txt_result)

        login.setOnClickListener {
            if (Prefs.isConnected(this) && Prefs.lastError(this) != Prefs.ERROR_AUTH) {
                finishConfigured()
            } else {
                startLogin()
            }
        }
        logout.setOnClickListener { signOut() }

        val openClaude = findViewById<TextView>(R.id.btn_open_claude)
        if (ClaudeApp.launchIntent(this) == null) {
            openClaude.setText(R.string.config_get_claude)
        }
        openClaude.setOnClickListener {
            startActivity(ClaudeApp.launchIntent(this) ?: ClaudeApp.storeIntent())
        }

        setUpTokenCard()
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val connected = Prefs.isConnected(this)
        val expired = Prefs.lastError(this) == Prefs.ERROR_AUTH
        account.text = when {
            !connected -> getString(R.string.config_account_none)
            expired -> getString(R.string.config_account_expired)
            Prefs.authMode(this) == Prefs.MODE_TOKEN -> getString(R.string.config_account_token)
            else -> Prefs.orgName(this)?.let { getString(R.string.config_account_web_named, it) }
                ?: getString(R.string.config_account_web)
        }
        login.setText(
            when {
                !connected -> R.string.config_login
                expired -> R.string.config_login_again
                else -> R.string.config_done
            }
        )
        logout.visibility = if (connected) View.VISIBLE else View.GONE
    }

    private fun startLogin() {
        status.text = ""
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(this, LoginActivity::class.java), REQUEST_LOGIN)
    }

    @Deprecated("Plain Activity has no result API without AndroidX.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_LOGIN || resultCode != RESULT_OK) return
        verify { UsageApi.fetchWeb(this) }
    }

    /** Runs a first fetch so problems show up here rather than on the widget. */
    private fun verify(fetch: () -> Usage) {
        login.isEnabled = false
        status.text = getString(R.string.config_checking)
        Thread {
            try {
                Prefs.saveUsage(this, fetch())
                runOnUiThread { finishConfigured() }
            } catch (e: AuthException) {
                runOnUiThread {
                    login.isEnabled = true
                    status.text = getString(R.string.config_error_auth)
                    render()
                }
            } catch (e: RateLimitException) {
                // Throttled, but signed in fine: the worker will catch up.
                runOnUiThread { finishConfigured() }
            } catch (e: Exception) {
                runOnUiThread {
                    login.isEnabled = true
                    status.text = getString(R.string.config_error_network)
                    render()
                }
            }
        }.start()
    }

    private fun signOut() {
        Prefs.signOut(this)
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Throwable) {
        }
        UsageWorker.cancelPeriodic(this)
        ClaudeLimitWidget.updateAll(this)
        findViewById<EditText>(R.id.input_token).setText("")
        status.text = getString(R.string.config_signed_out)
        render()
    }

    private fun setUpTokenCard() {
        val card = findViewById<View>(R.id.token_card)
        val toggle = findViewById<TextView>(R.id.btn_toggle_token)
        val input = findViewById<EditText>(R.id.input_token)
        val save = findViewById<Button>(R.id.btn_save)
        val skipCheck = findViewById<TextView>(R.id.btn_save_anyway)

        if (Prefs.authMode(this) == Prefs.MODE_TOKEN) {
            Prefs.token(this)?.let { input.setText(it) }
            card.visibility = View.VISIBLE
        }
        toggle.setOnClickListener {
            card.visibility = if (card.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        save.setOnClickListener {
            val token = input.text.toString().trim()
            if (token.isEmpty()) {
                status.text = getString(R.string.config_error_empty)
                return@setOnClickListener
            }
            verify {
                try {
                    UsageApi.fetchWithToken(token).also { Prefs.setToken(this, token) }
                } catch (e: RateLimitException) {
                    // Throttling says nothing about the token, so keep it.
                    Prefs.setToken(this, token)
                    throw e
                }
            }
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

    companion object {
        private const val REQUEST_LOGIN = 1
    }
}
