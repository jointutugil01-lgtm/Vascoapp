package br.com.crvg.newsapp.ui.components

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Player oficial incorporado do YouTube: anúncios, visualizações e créditos continuam com o canal. */
@Composable
fun YouTubePlayer(videoId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = LocalPinnableContainer.current
    val player = remember(videoId) { YouTubeWebView(context, videoId) }
    BackHandler(enabled = player.fullscreen) { player.exitFullscreen() }
    // Em tela cheia o celular pode girar; o item precisa continuar vivo mesmo que saia da área visível.
    if (player.fullscreen) DisposableEffect(container) {
        val pin = container?.pin()
        onDispose { pin?.release() }
    }
    LifecycleResumeEffect(player) {
        player.view.onResume()
        onPauseOrDispose { player.view.onPause() }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(factory = { player.view }, modifier = modifier)
}

private class YouTubeWebView(context: Context, videoId: String) {
    private val activity = context as? Activity
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null
    var fullscreen by mutableStateOf(false)
        private set

    @SuppressLint("SetJavaScriptEnabled")
    val view = WebView(context).apply {
        // Sem MATCH_PARENT a WebView informa altura zero à página: o som toca e a imagem fica preta.
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundColor(Color.BLACK)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                // Links do player ("Assistir no YouTube", canal) abrem fora do app.
                if (request.url.scheme == "https") runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
                return true
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) = enterFullscreen(view, callback)
            override fun onHideCustomView() = exitFullscreen()
        }
        // O YouTube exige que o app se identifique; sem isso o player mostra o erro 153.
        val origin = "https://${context.packageName}"
        // Só carrega depois de ter tamanho na tela, para o player não nascer invisível.
        doOnLayout { loadDataWithBaseURL(origin, page(videoId, origin), "text/html", "utf-8", null) }
    }

    private fun enterFullscreen(content: View, callback: WebChromeClient.CustomViewCallback) {
        val window = activity?.window
        if (window == null || customView != null) { callback.onCustomViewHidden(); return }
        content.setBackgroundColor(Color.BLACK)
        (window.decorView as ViewGroup).addView(content, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        customView = content
        customCallback = callback
        fullscreen = true
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
    }

    fun exitFullscreen() {
        val content = customView ?: return
        customView = null
        fullscreen = false
        (content.parent as? ViewGroup)?.removeView(content)
        customCallback?.onCustomViewHidden()
        customCallback = null
        activity?.let {
            it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            WindowCompat.getInsetsController(it.window, it.window.decorView).show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun release() {
        exitFullscreen()
        (view.parent as? ViewGroup)?.removeView(view)
        view.stopLoading()
        view.destroy()
    }

    private fun page(videoId: String, origin: String) = """
        <!doctype html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="referrer" content="strict-origin-when-cross-origin">
        <style>html,body{margin:0;height:100%;background:#000}iframe{position:fixed;top:0;left:0;border:0;width:100%;height:100%}</style>
        </head><body>
        <iframe src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&origin=$origin"
          allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
          referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
        </body></html>
    """.trimIndent()
}
