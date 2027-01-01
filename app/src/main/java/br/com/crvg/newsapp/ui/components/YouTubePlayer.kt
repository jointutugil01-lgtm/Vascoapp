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
import kotlinx.coroutines.delay

/** Player oficial incorporado do YouTube: anúncios, visualizações e créditos continuam com o canal. */
@Composable
fun YouTubePlayer(videoId: String, modifier: Modifier = Modifier, active: Boolean = true) {
    val context = LocalContext.current
    val container = LocalPinnableContainer.current
    val player = remember(videoId) { YouTubeWebView(context, videoId) }
    BackHandler(enabled = player.fullscreen) { player.exitFullscreen() }
    // Em tela cheia o celular pode girar; o item precisa continuar vivo mesmo que saia da área visível.
    if (player.fullscreen) DisposableEffect(container) {
        val pin = container?.pin()
        onDispose { pin?.release() }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    // Ao trocar de aba ou sair do app o vídeo pausa; na volta, continua do mesmo ponto.
    LifecycleResumeEffect(player, active) {
        if (active) player.resume()
        onPauseOrDispose { player.pause() }
    }
    LaunchedEffect(player) { while (true) { delay(1_000); player.savePosition() } }
    AndroidView(factory = { player.view }, modifier = modifier)
}

/** Onde cada vídeo parou, em segundos, enquanto o app estiver na memória. Usado só na tela. */
internal object VideoPositions {
    private val seconds = HashMap<String, Int>()
    operator fun get(videoId: String): Int = seconds[videoId] ?: 0
    /** Zero é vídeo que terminou: da próxima vez começa do início. Negativo é "ainda não sei". */
    fun save(videoId: String, position: Int) {
        if (position > 0) seconds[videoId] = position else if (position == 0) seconds.remove(videoId)
    }
}

private class YouTubeWebView(context: Context, private val videoId: String) {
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
        doOnLayout { loadDataWithBaseURL(origin, youTubePage(videoId, origin, VideoPositions[videoId]), "text/html", "utf-8", null) }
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

    private var paused = false

    /** A página só dorme depois de anotar se o vídeo estava tocando; é isso que o faz continuar na volta. */
    fun pause() {
        paused = true
        view.evaluateJavascript("pausar()") { if (paused) view.onPause() }
    }

    fun resume() {
        paused = false
        view.onResume()
        view.evaluateJavascript("continuar()", null)
    }

    fun savePosition() = view.evaluateJavascript("posicao()") { value ->
        value?.toFloatOrNull()?.let { VideoPositions.save(videoId, it.toInt()) }
    }

    fun release() {
        exitFullscreen()
        (view.parent as? ViewGroup)?.removeView(view)
        view.stopLoading()
        view.destroy()
    }
}

/** Usa a API oficial do player para pausar, continuar e saber o ponto do vídeo. Sem ela, o vídeo ainda toca normalmente. */
internal fun youTubePage(videoId: String, origin: String, startSeconds: Int) = """
    <!doctype html><html><head>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="referrer" content="strict-origin-when-cross-origin">
    <style>html,body{margin:0;height:100%;background:#000}iframe{position:fixed;top:0;left:0;border:0;width:100%;height:100%}</style>
    <script>
      var player, pronto = false, parado = false, voltar = false;
      function onYouTubeIframeAPIReady() { player = new YT.Player('video', {events: {onReady: aoCarregar}}); }
      function aoCarregar() { pronto = true; if (parado) { voltar = true; player.pauseVideo(); } }
      function pausar() {
        parado = true;
        if (!pronto) return;
        var estado = player.getPlayerState();
        if (estado === 1 || estado === 3) voltar = true;
        player.pauseVideo();
      }
      function continuar() { parado = false; if (pronto && voltar) { voltar = false; player.playVideo(); } }
      function posicao() {
        if (!pronto) return -1;
        var agora = player.getCurrentTime(), total = player.getDuration();
        if (!(agora >= 1)) return -1;
        return total > 0 && agora > total - 5 ? 0 : agora;
      }
    </script>
    </head><body>
    <iframe id="video" src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&enablejsapi=1&start=$startSeconds&origin=$origin"
      allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
      referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
    <script async src="https://www.youtube.com/iframe_api"></script>
    </body></html>
""".trimIndent()
