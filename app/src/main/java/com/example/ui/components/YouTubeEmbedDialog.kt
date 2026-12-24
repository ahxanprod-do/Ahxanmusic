package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.repository.MusicCatalogRepository
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.ObsidianBg

@Immutable
data class YouTubeEmbedRequest(
    val title: String,
    val artist: String,
    val videoId: String? = null
)

private val VIDEO_ID_REGEX = Regex("^[a-zA-Z0-9_-]{6,20}$")

private class YtPlayerBridge(private val onError: (Int) -> Unit) {
    @JavascriptInterface
    fun onEmbedError(code: Int) {
        onError(code)
    }
}

/**
 * Official visible YouTube IFrame Player API overlay (YouTube ToS & Google Play compliant).
 * Keeps playback strictly inside the app using embeddable videos (videoEmbeddable=true),
 * auto-switches to the next embeddable match if a label restricts embedding (Error 101/150/153),
 * and pauses immediately when closed or backgrounded.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedOverlay(
    request: YouTubeEmbedRequest,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val catalogRepo = remember { MusicCatalogRepository() }
    val initialVideoId = remember(request.videoId) {
        request.videoId?.trim()?.takeIf { VIDEO_ID_REGEX.matches(it) }
    }
    var candidateIds by remember(request) {
        mutableStateOf(if (initialVideoId != null) listOf(initialVideoId) else emptyList())
    }
    var candidateIndex by remember(request) { mutableIntStateOf(0) }
    var isResolvingVideo by remember(request) { mutableStateOf(initialVideoId == null && catalogRepo.hasYouTubeApiKey) }
    var triedExtraFallback by remember(request) { mutableStateOf(false) }

    LaunchedEffect(request) {
        if (initialVideoId == null && catalogRepo.hasYouTubeApiKey) {
            isResolvingVideo = true
            val found = catalogRepo.resolveYouTubeVideoIds(request.title, request.artist)
                .filter { VIDEO_ID_REGEX.matches(it) }
            candidateIds = found
            candidateIndex = 0
            triedExtraFallback = true
            isResolvingVideo = false
        }
    }

    val cleanVideoId = candidateIds.getOrNull(candidateIndex)
    val externalUrl = remember(request, cleanVideoId) {
        if (cleanVideoId != null) {
            "https://www.youtube.com/watch?v=$cleanVideoId"
        } else {
            "https://music.youtube.com/search?q=" + Uri.encode("${request.title} ${request.artist}")
        }
    }
    val searchUrl = remember(request) {
        "https://m.youtube.com/results?search_query=" + Uri.encode("${request.title} ${request.artist} audio")
    }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            webChromeClient = WebChromeClient()
        }
    }

    // Keep WebViewClient synced with current state: stay inside app and turn /watch?v= taps into in-app embed playback
    DisposableEffect(webView, cleanVideoId) {
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                req: WebResourceRequest?
            ): Boolean {
                val uri = req?.url ?: return true
                val scheme = uri.scheme?.lowercase().orEmpty()
                val host = uri.host?.lowercase().orEmpty()
                val path = uri.path?.lowercase().orEmpty()
                if (scheme != "https") return true
                val isYouTubeHost = host == "www.youtube.com" ||
                    host == "m.youtube.com" ||
                    host == "www.youtube-nocookie.com" ||
                    host == "youtube.com" ||
                    host == "youtube-nocookie.com"
                if (!isYouTubeHost) return true
                // Convert taps on search-result videos straight into our direct in-app embed player
                if (path == "/watch") {
                    val tappedId = uri.getQueryParameter("v")?.trim()
                        ?.takeIf { VIDEO_ID_REGEX.matches(it) }
                    if (tappedId != null && tappedId != cleanVideoId) {
                        view?.post {
                            candidateIds = listOf(tappedId)
                            candidateIndex = 0
                        }
                    }
                    return true
                }
                val isEmbedPath = path.startsWith("/embed/") || path.startsWith("/iframe_api")
                val isSearchPath = path.startsWith("/results") && cleanVideoId == null
                return !(isEmbedPath || isSearchPath)
            }
        }
        onDispose {}
    }

    // Handle embed error callbacks from YT.Player: try next embeddable match seamlessly
    DisposableEffect(webView, request) {
        val bridge = YtPlayerBridge { _ ->
            webView.post {
                if (candidateIndex + 1 < candidateIds.size) {
                    candidateIndex += 1
                } else if (!triedExtraFallback && catalogRepo.hasYouTubeApiKey) {
                    triedExtraFallback = true
                    isResolvingVideo = true
                    // Trigger extra search in LaunchedEffect below
                } else {
                    candidateIndex = candidateIds.size
                }
            }
        }
        webView.addJavascriptInterface(bridge, "AndroidYtBridge")
        onDispose {
            runCatching { webView.removeJavascriptInterface("AndroidYtBridge") }
        }
    }

    // When an explicit videoId fails to embed (101/150/153), fetch embeddable alternatives once
    LaunchedEffect(triedExtraFallback, isResolvingVideo) {
        if (triedExtraFallback && isResolvingVideo && initialVideoId != null) {
            val found = catalogRepo.resolveYouTubeVideoIds(request.title, request.artist)
                .filter { VIDEO_ID_REGEX.matches(it) && it != initialVideoId }
            candidateIds = candidateIds + found
            candidateIndex = if (found.isNotEmpty()) 1 else candidateIds.size
            isResolvingVideo = false
        }
    }

    LaunchedEffect(webView, cleanVideoId, searchUrl, isResolvingVideo) {
        if (!isResolvingVideo) {
            if (cleanVideoId != null) {
                val html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                      <style>
                        html, body, #player {
                          margin: 0; padding: 0; background: #000;
                          width: 100%; height: 100%; overflow: hidden;
                        }
                      </style>
                    </head>
                    <body>
                      <div id="player"></div>
                      <script src="https://www.youtube.com/iframe_api"></script>
                      <script>
                        var player;
                        function onYouTubeIframeAPIReady() {
                          player = new YT.Player('player', {
                            width: '100%',
                            height: '100%',
                            videoId: '$cleanVideoId',
                            host: 'https://www.youtube.com',
                            playerVars: {
                              autoplay: 1,
                              playsinline: 1,
                              controls: 1,
                              rel: 0,
                              fs: 1,
                              modestbranding: 1,
                              enablejsapi: 1,
                              origin: 'https://www.youtube.com'
                            },
                            events: {
                              onReady: function(e) {
                                try { e.target.playVideo(); } catch (_) {}
                              },
                              onError: function(e) {
                                if (window.AndroidYtBridge && window.AndroidYtBridge.onEmbedError) {
                                  window.AndroidYtBridge.onEmbedError(e.data || 0);
                                }
                              }
                            }
                          });
                        }
                      </script>
                    </body>
                    </html>
                """.trimIndent()
                webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
            } else {
                webView.loadUrl(searchUrl)
            }
        }
    }

    DisposableEffect(webView) {
        // Strict compliance: pause YouTube WebView when app moves to background
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    webView.onPause()
                    webView.pauseTimers()
                }
                Lifecycle.Event.ON_RESUME -> {
                    webView.resumeTimers()
                    webView.onResume()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                webView.loadUrl("about:blank")
                webView.stopLoading()
                webView.onPause()
                webView.destroy()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp).testTag("yt_embed_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close player", tint = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (cleanVideoId != null) "${request.artist} • Playing in app" else "${request.artist} • Select video to play",
                        style = MaterialTheme.typography.bodySmall,
                        color = AhxanCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl))) }
                    },
                    modifier = Modifier.testTag("yt_embed_open_external")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open in YouTube", tint = Color.White)
                }
            }

            // Visible YouTube player container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (isResolvingVideo) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AhxanCyan)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Finding embeddable full song...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    AndroidView(
                        factory = { webView },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Honest ToS / background playback guidance strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AhxanCyan, modifier = Modifier.size(16.dp))
                Text(
                    text = "Playing directly inside Ahxan Music (stops in background per YouTube ToS). Use FULL (Audius) or LIVE Radio for background audio.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    lineHeight = 14.sp
                )
            }
        }
    }
}
