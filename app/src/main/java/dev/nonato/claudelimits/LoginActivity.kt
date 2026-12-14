package dev.nonato.claudelimits

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

/**
 * Signs in to claude.ai inside the app, the same way as in a browser.
 * Once claude.ai has set its session cookie, the session is kept for the
 * widget and this screen closes — no key or token to copy.
 */
class LoginActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private var finished = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        webView = findViewById(R.id.web)
        progress = findViewById(R.id.progress)

        findViewById<TextView>(R.id.btn_close).setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
        findViewById<TextView>(R.id.btn_paste_link).setOnClickListener { openLinkFromClipboard() }

        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportMultipleWindows(false)
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.INVISIBLE else View.VISIBLE
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = uri.scheme ?: return false
                if (scheme == "http" || scheme == "https") return false
                // mailto:, intent:, market: … belong to other apps.
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: Exception) {
                }
                return true
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                checkSignedIn(url)
            }

            override fun onPageFinished(view: WebView, url: String) {
                checkSignedIn(url)
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                // claude.ai is a single-page app: route changes land here, not in onPageFinished.
                checkSignedIn(url)
            }
        }

        // A magic link opened with this app (or shared to it) signs in directly.
        val start = linkFromIntent(intent) ?: "${UsageApi.CLAUDE_AI}/login"
        webView.loadUrl(start)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        linkFromIntent(intent)?.let { webView.loadUrl(it) }
    }

    private fun linkFromIntent(intent: Intent?): String? {
        val text = intent?.dataString ?: intent?.getStringExtra(Intent.EXTRA_TEXT)
        return text?.let { extractClaudeLink(it) }
    }

    private fun openLinkFromClipboard() {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(this)?.toString()
        val link = text?.let { extractClaudeLink(it) }
        if (link == null) {
            Toast.makeText(this, R.string.login_no_link, Toast.LENGTH_LONG).show()
            return
        }
        webView.loadUrl(link)
    }

    /** Finds a claude.ai link in arbitrary text (a whole email may be pasted). */
    private fun extractClaudeLink(text: String): String? {
        val match = Regex("https://claude\\.ai/\\S+").find(text) ?: return null
        val url = match.value.trimEnd('.', ',', ')', '>', '"', '\'')
        return url.takeIf { Uri.parse(it).host == "claude.ai" }
    }

    private fun checkSignedIn(url: String) {
        if (finished) return
        val uri = Uri.parse(url)
        if (uri.host != "claude.ai") return
        val path = uri.path ?: ""
        if (path.startsWith("/login") || path.startsWith("/magic-link") || path.startsWith("/onboarding")) return

        val cookies = CookieManager.getInstance().getCookie(UsageApi.CLAUDE_AI) ?: return
        if (!cookies.contains("sessionKey=")) return

        finished = true
        CookieManager.getInstance().flush()
        Prefs.setWebSession(this, cookies, webView.settings.userAgentString)
        if (callingActivity == null) {
            // Opened by a shared link rather than the setup screen: refresh from here.
            UsageWorker.schedulePeriodic(this)
            UsageWorker.fetchNow(this)
            Toast.makeText(this, R.string.login_done, Toast.LENGTH_SHORT).show()
        }
        setResult(RESULT_OK)
        finish()
    }

    @Deprecated("Still the simplest back handling for a plain Activity.")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}
