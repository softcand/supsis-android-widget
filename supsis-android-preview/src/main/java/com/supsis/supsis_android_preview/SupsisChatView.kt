package com.supsis.supsis_android_preview

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import com.google.gson.Gson
import java.net.URLEncoder
import java.util.Locale

class SupsisChatView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val webView: WebView
    private val gson = Gson()
    private var domainName: String = ""
    private var isInitialized = false
    private var isPageLoaded = false

    // Commands sent before the visitor page finishes loading would be dropped by the
    // WebView, so they are queued and flushed once the page is ready.
    private val pendingScripts = mutableListOf<String>()

    init {
        LayoutInflater.from(context).inflate(R.layout.view_supsischat, this, true)
        webView = findViewById(R.id.webView)
        setupWebView()
    }

    private fun setupWebView() {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                isPageLoaded = true
                flushPendingScripts()
            }
        }
        webView.webChromeClient = WebChromeClient()
    }

    /**
     * Loads the visitor chat.
     *
     * [domainName] is the site's Supsis subdomain (e.g. `fillon`). The panel address
     * (`fillon.supsis.live`), the visitor address (`fillon.visitor.supsis.live`) or the
     * full embed script URL are accepted too and reduced to the subdomain.
     *
     * [channel] opens a specific channel, mirroring the web embed's
     * `loader.js?channel=<channel_id>`; null or blank shows the site's default channel.
     */
    @JvmOverloads
    fun initialize(domainName: String, channel: String? = null) {
        this.domainName = normalizeDomainName(domainName)
        require(this.domainName.isNotEmpty()) { "SupsisChatView domainName is empty: '$domainName'" }
        isPageLoaded = false
        webView.loadUrl(buildVisitorUrl(this.domainName, channel))
        isInitialized = true
    }

    fun open() {
        if (!isInitialized) {
            throw IllegalStateException("SupsisChatView is not initialized. Call initialize() first.")
        }
        this.visibility = VISIBLE
    }

    fun close() {
        this.visibility = GONE
    }

    fun setUserData(userData: Map<String, String>) {
        sendCommand("set-user-data", gson.toJson(userData))
    }

    fun setDepartment(department: String) {
        sendCommand("set-department", gson.toJson(department))
    }

    private fun sendCommand(command: String, jsonPayload: String) {
        val script = """
            window.postMessage({
                command: '$command',
                payload: $jsonPayload
            });
        """.trimIndent()
        post {
            if (isPageLoaded) {
                webView.evaluateJavascript(script, null)
            } else {
                pendingScripts.add(script)
            }
        }
    }

    private fun flushPendingScripts() {
        val scripts = pendingScripts.toList()
        pendingScripts.clear()
        scripts.forEach { webView.evaluateJavascript(it, null) }
    }

    companion object {
        private const val VISITOR_HOST_SUFFIX = ".visitor.supsis.live"
        private const val CHANNEL_QUERY_PARAMETER = "channel"

        // Longest suffixes first so "x.betavisitor.supsis.live" is not cut at ".supsis.live".
        private val KNOWN_HOST_SUFFIXES = listOf(
            ".betavisitor.supsis.live",
            ".visitor.supsis.live",
            ".beta.supsis.live",
            ".supsis.live",
        )

        internal fun normalizeDomainName(input: String): String {
            val host = input.trim()
                .substringAfter("://")
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .lowercase(Locale.ROOT)
            val suffix = KNOWN_HOST_SUFFIXES.firstOrNull { host.endsWith(it) }
            return if (suffix != null) host.removeSuffix(suffix) else host
        }

        internal fun buildVisitorUrl(domainName: String, channel: String? = null): String {
            val baseUrl = "https://${normalizeDomainName(domainName)}$VISITOR_HOST_SUFFIX"
            val trimmedChannel = channel?.trim()
            if (trimmedChannel.isNullOrEmpty()) {
                return baseUrl
            }
            val encodedChannel = URLEncoder.encode(trimmedChannel, Charsets.UTF_8.name())
            return "$baseUrl/?$CHANNEL_QUERY_PARAMETER=$encodedChannel"
        }
    }
}
