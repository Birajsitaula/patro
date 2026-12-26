package np.com.patro.offline.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import np.com.patro.offline.R
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.data.newsSource
import np.com.patro.offline.databinding.ActivityReaderBinding
import np.com.patro.offline.engine.RashifalEngine

internal fun View.openPublisher(url: String, nepali: Boolean) {
    context.startActivity(Intent(context, ReaderActivity::class.java)
        .putExtra("url", url).putExtra("nepali", nepali))
}

internal fun publisher(url: String): String? =
    newsSource(url) ?: if (url in RashifalEngine.dailyLinks) "Hamro Patro" else null

class ReaderActivity : AppCompatActivity() {
    private var web: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        if (AppPreferences(this).themeMode == AppThemeMode.LIGHT_PAPER) {
            setTheme(R.style.Theme_Patro_LightPaper)
        }
        super.onCreate(savedInstanceState)
        val original = intent.getStringExtra("url").orEmpty()
        val source = publisher(original) ?: return finish()
        val np = intent.getBooleanExtra("nepali", true)
        val b = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(b.root)
        val page = b.page
        web = page
        b.source.text = source
        b.closeReader.contentDescription = if (np) "बन्द गर्नुहोस्" else "Close reader"
        b.closeReader.setOnClickListener { finish() }
        b.reload.contentDescription = if (np) "फेरि खोल्नुहोस्" else "Reload"
        b.reload.setOnClickListener { page.loadUrl(original) }
        b.zoom.contentDescription = if (np) "अक्षरको आकार बदल्नुहोस्" else "Change text size"
        fun zoom(percent: Int) {
            page.settings.textZoom = percent
            b.zoom.text = if (percent >= 150) "A−" else "A+"
        }
        zoom(savedInstanceState?.getInt("zoom") ?: 100)
        b.zoom.setOnClickListener { zoom(if (page.settings.textZoom >= 150) 100 else page.settings.textZoom + 25) }
        page.settings.apply {
            javaScriptEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        fun error() {
            b.loading.visibility = View.GONE
            page.visibility = View.INVISIBLE
            b.problem.visibility = View.VISIBLE
            b.problem.text = if (np) "पृष्ठ खुल्न सकेन। इन्टरनेट जाँचेर माथिको रिफ्रेस बटन थिच्नुहोस्।"
                else "Page unavailable. Check your connection and tap reload."
        }
        page.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                publisher(request.url.toString()) != source

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (publisher(url) != source) {
                    view.stopLoading()
                    error()
                    return
                }
                b.problem.visibility = View.GONE
                page.visibility = View.VISIBLE
                b.loading.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String) {
                b.loading.visibility = View.GONE
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, problem: WebResourceError) {
                if (request.isForMainFrame) error()
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame) error()
            }
        }
        onBackPressedDispatcher.addCallback(this) {
            if (page.canGoBack()) page.goBack() else finish()
        }
        if (savedInstanceState == null || page.restoreState(savedInstanceState) == null) page.loadUrl(original)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web?.let {
            outState.putInt("zoom", it.settings.textZoom)
            it.saveState(outState)
        }
    }

    override fun onDestroy() {
        web?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        web = null
        super.onDestroy()
    }
}
