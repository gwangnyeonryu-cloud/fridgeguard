package com.fridgeguard.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import org.json.JSONObject

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var pendingWebPermission: PermissionRequest? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)

        // https 주소로 앱 안의 파일을 열어야 카메라·저장소가 정상 동작해요.
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == APP_HOST) return false
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, request.url))
                } catch (_: Exception) {
                }
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.resources)
                    } else {
                        pendingWebPermission = request
                        requestPermissions(arrayOf(Manifest.permission.CAMERA), REQ_CAMERA)
                    }
                }
            }
        }

        web.addJavascriptInterface(Bridge(), "Android")

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState)
        } else {
            web.loadUrl("https://$APP_HOST/assets/index.html")
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFY)
        }

        ExpiryWorker.schedule(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAMERA) {
            val req = pendingWebPermission ?: return
            pendingWebPermission = null
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) req.grant(req.resources) else req.deny()
        }
    }

    private fun js(code: String) {
        runOnUiThread { web.evaluateJavascript(code, null) }
    }

    private fun startScan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_ITF, Barcode.FORMAT_QR_CODE
            )
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { barcode ->
                val value = barcode.rawValue ?: ""
                js("window.onNativeBarcode&&window.onNativeBarcode(${JSONObject.quote(value)})")
            }
            .addOnCanceledListener {
                js("window.onNativeScanFail&&window.onNativeScanFail('cancel')")
            }
            .addOnFailureListener {
                js("window.onNativeScanFail&&window.onNativeScanFail('error')")
            }
    }

    /** 웹앱(JavaScript)에서 window.Android 로 부르는 기능들 */
    inner class Bridge {
        @JavascriptInterface
        fun isApp(): Boolean = true

        @JavascriptInterface
        fun scanBarcode() {
            runOnUiThread { startScan() }
        }

        @JavascriptInterface
        fun syncItems(json: String) {
            Store.prefs(this@MainActivity).edit().putString(Store.KEY_ITEMS, json).apply()
        }

        @JavascriptInterface
        fun getApiKey(): String = Store.prefs(this@MainActivity).getString(Store.KEY_API, "") ?: ""

        @JavascriptInterface
        fun setApiKey(key: String) {
            Store.prefs(this@MainActivity).edit().putString(Store.KEY_API, key.trim()).apply()
        }

        @JavascriptInterface
        fun lookup(code: String) {
            val ctx = applicationContext
            Thread {
                val name = ProductLookup.find(ctx, code) ?: ""
                js("window.onNativeLookup&&window.onNativeLookup(${JSONObject.quote(code)},${JSONObject.quote(name)})")
            }.start()
        }
    }

    companion object {
        const val APP_HOST = "appassets.androidplatform.net"
        private const val REQ_CAMERA = 1
        private const val REQ_NOTIFY = 2
    }
}
