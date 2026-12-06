package com.noteflow.app.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SheetMusicWebView(
    musicXml: String,
    currentStepIndex: Int,
    currentMeasureIndex: Int,
    disappearingMeasures: Boolean,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val assetLoader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()

            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.builtInZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest
                    ): WebResourceResponse? {
                        return assetLoader.shouldInterceptRequest(request.url)
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        super.onPageFinished(view, url)
                        pageReady = true
                    }
                }
                val assetUrl = "https://" + WebViewAssetLoader.DEFAULT_DOMAIN + "/assets/osmd/index.html"
                loadUrl(assetUrl)
                webViewRef = this
            }
        }
    )

    LaunchedEffect(pageReady, musicXml) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || musicXml.isBlank()) return@LaunchedEffect
        val quotedXml = JSONObject.quote(musicXml)
        wv.evaluateJavascript("window.noteFlow && window.noteFlow.renderXml($quotedXml);", null)
    }

    LaunchedEffect(pageReady, currentStepIndex, currentMeasureIndex, disappearingMeasures) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady) return@LaunchedEffect
        wv.evaluateJavascript(
            "window.noteFlow && window.noteFlow.syncCursorToStep($currentStepIndex, $currentMeasureIndex, $disappearingMeasures);",
            null
        )
    }
}
