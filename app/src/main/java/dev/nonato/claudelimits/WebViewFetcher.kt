package dev.nonato.claudelimits

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Loads a claude.ai API URL in an invisible WebView and returns the JSON it shows.
 *
 * claude.ai sits behind a bot check that can turn away plain HTTP clients; a real
 * browser engine with the signed-in cookies passes it, so this is the fallback
 * when [UsageApi] gets an HTML 403. Never call it from the main thread.
 */
object WebViewFetcher {

    private const val TIMEOUT_SECONDS = 30L

    @SuppressLint("SetJavaScriptEnabled")
    fun get(context: Context, url: String): String {
        check(Looper.myLooper() != Looper.getMainLooper()) { "WebViewFetcher blocks; use a worker thread" }

        val latch = CountDownLatch(1)
        var body: String? = null
        var webView: WebView? = null
        val main = Handler(Looper.getMainLooper())

        main.post {
            val wv = WebView(context.applicationContext)
            webView = wv
            wv.settings.javaScriptEnabled = true
            wv.settings.domStorageEnabled = true
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, loadedUrl: String) {
                    // The bot check page reloads itself onto the real URL; wait for JSON.
                    view.evaluateJavascript("document.body ? document.body.innerText : ''") { raw ->
                        val text = try {
                            JSONArray("[$raw]").optString(0)
                        } catch (_: Exception) {
                            ""
                        }.trim()
                        if (body == null && (text.startsWith("{") || text.startsWith("["))) {
                            body = text
                            latch.countDown()
                        }
                    }
                }
            }
            wv.loadUrl(url)
        }

        val done = latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        main.post {
            webView?.stopLoading()
            webView?.destroy()
        }
        val text = body
        if (!done || text == null) throw Exception("claude.ai didn't answer in the WebView")

        // Errors come back as {"type":"error","error":{...}} with the HTTP status hidden.
        if (text.startsWith("{")) {
            val obj = JSONObject(text)
            if (obj.optString("type") == "error" || obj.has("error") && !obj.has("five_hour")) {
                val kind = obj.optJSONObject("error")?.optString("type").orEmpty()
                when {
                    kind.contains("rate_limit") -> throw RateLimitException("claude.ai is rate limiting")
                    kind.contains("not_found") -> throw NotFoundException(url)
                    else -> throw AuthException("claude.ai refused the session ($kind)")
                }
            }
        }
        return text
    }
}
