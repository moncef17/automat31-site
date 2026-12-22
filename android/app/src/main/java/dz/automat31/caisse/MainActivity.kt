package dz.automat31.caisse

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import java.io.ByteArrayInputStream
import java.io.File

private const val HOST = "appassets.androidplatform.net"
private const val START = "https://$HOST/caisse/index.html"

/**
 * L'écran est la même page que l'app web (assets/caisse), embarquée dans l'APK : tout marche hors ligne.
 * Les comptes restent dans files/caisse.json, le même fichier que la version 1.
 */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var pickCb: ValueCallback<Array<Uri>>? = null
    private var exportText = ""

    private val exportL = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = try {
                val out = contentResolver.openOutputStream(uri, "wt")
                out?.use { it.write(exportText.toByteArray()) }
                out != null
            } catch (_: Exception) { false }
            web.evaluateJavascript("window.caisseExported($ok)", null)
        }
        exportText = ""
    }
    private val pickL = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pickCb?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        pickCb = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        keepOldData()
        web = WebView(this)
        web.setBackgroundColor(Color.TRANSPARENT)
        web.overScrollMode = WebView.OVER_SCROLL_NEVER
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            textZoom = 100
        }
        web.addJavascriptInterface(Bridge(), "CaisseNative")
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse = asset(request.url)
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.url.host != HOST
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                pickCb?.onReceiveValue(null)
                pickCb = cb
                val img = params.acceptTypes.any { it.startsWith("image") }
                return try { pickL.launch(if (img) arrayOf("image/*") else arrayOf("application/json", "text/plain", "*/*")); true } catch (_: Exception) { pickCb = null; false }
            }
        }
        setContentView(web)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (web.canGoBack()) web.goBack() else finish() }
        })
        web.loadUrl(START)
    }

    override fun onDestroy() { web.destroy(); super.onDestroy() }

    /** Sert uniquement les fichiers de l'APK ; rien ne vient d'internet. */
    private fun asset(url: Uri): WebResourceResponse {
        val path = url.path.orEmpty().removePrefix("/")
        if (url.host == HOST && path.startsWith("caisse/")) try {
            val mime = when (path.substringAfterLast('.')) { "html" -> "text/html"; "woff2" -> "font/woff2"; else -> "application/octet-stream" }
            return WebResourceResponse(mime, if (mime == "text/html") "utf-8" else null, assets.open(path))
        } catch (_: Exception) { }
        return WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
    }

    private val data get() = File(filesDir, "caisse.json")

    /** Une copie des comptes de la version 1, faite une seule fois avant d'y toucher. */
    private fun keepOldData() {
        val copy = File(filesDir, "caisse-v1.json")
        if (data.exists() && !copy.exists()) try { data.copyTo(copy) } catch (_: Exception) { }
    }

    inner class Bridge {
        @JavascriptInterface fun load(): String = try { if (data.exists()) data.readText() else "" } catch (_: Exception) { "" }

        @JavascriptInterface @Synchronized fun save(json: String): Boolean = try {
            val tmp = File(filesDir, "caisse.json.tmp")
            tmp.outputStream().use { it.write(json.toByteArray()); it.fd.sync() }
            tmp.renameTo(data)
        } catch (_: Exception) { false }

        /** Photos des voitures : un petit fichier par voiture, à part des comptes. */
        private fun photoFile(id: String) = File(File(filesDir, "photos").apply { mkdirs() }, id.filter { it.isLetterOrDigit() } + ".txt")
        @JavascriptInterface fun photo(id: String): String = try { photoFile(id).let { if (it.exists()) it.readText() else "" } } catch (_: Exception) { "" }
        @JavascriptInterface fun savePhoto(id: String, d: String): Boolean = try { photoFile(id).writeText(d); true } catch (_: Exception) { false }
        @JavascriptInterface fun delPhoto(id: String) { try { photoFile(id).delete() } catch (_: Exception) { } }

        @JavascriptInterface fun pref(k: String): String = getSharedPreferences("caisse", MODE_PRIVATE).getString(k, "") ?: ""

        @JavascriptInterface fun exportFile(name: String, json: String) = runOnUiThread { exportText = json; exportL.launch(name) }

        @Suppress("DEPRECATION")
        @JavascriptInterface fun bars(dark: Boolean) = runOnUiThread {
            window.statusBarColor = Color.parseColor(if (dark) "#0C0C0E" else "#F4F4F6")
            window.navigationBarColor = Color.parseColor(if (dark) "#19191C" else "#FFFFFF")
            WindowCompat.getInsetsController(window, web).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
        }
    }
}
