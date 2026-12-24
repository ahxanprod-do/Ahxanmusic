package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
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
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.ObsidianBg

@Immutable
data class YouTubeEmbedRequest(
    val title: String,
    val artist: String,
    val videoId: String? = null
)

/**
 * Official visible YouTube player overlay (YouTube ToS & Google Play compliant).
 * Playback strictly pauses when the screen closes or the app enters the background.
 * For true background / lock-screen playback, use Audius FULL tracks, Live Radio, or offline files.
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

    val cleanVideoId = remember(request.videoId) {
        request.videoId?.trim()?.takeIf { Regex("^[a-zA-Z0-9_-]{6,20}$").matches(it) }
    }
    val externalUrl = remember(request, cleanVideoId) {
        if (cleanVideoId != null) {
            "https://www.youtube.com/watch?v=$cleanVideoId"
        } else {
            "https://music.youtube.com/search?q=" + Uri.encode("${request.title} ${request.artist}")
        }
    }
    val searchUrl = remember(request) {
        "https://m.youtube.com/results?search_query=" + Uri.encode("${request.title} ${request.artist} official")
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
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    req: WebResourceRequest?
                ): Boolean {
                    val uri = req?.url ?: return true
                    val host = uri.host?.lowercase().orEmpty()
                    val isAllowedHttps = uri.scheme == "https" && (
                        host == "youtube.com" ||
                            host.endsWith(".youtube.com") ||
                            host == "youtube-nocookie.com" ||
                            host.endsWith(".youtube-nocookie.com") ||
                            host == "youtu.be"
                        )
                    return !isAllowedHttps
                }
            }
        }
    }

    DisposableEffect(webView, cleanVideoId, searchUrl) {
        if (cleanVideoId != null) {
            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <style>
                    html, body { margin: 0; padding: 0; background: #000; width: 100%; height: 100%; overflow: hidden; }
                    iframe { width: 100%; height: 100%; border: 0; }
                  </style>
                </head>
                <body>
                  <iframe
                    src="https://www.youtube-nocookie.com/embed/$cleanVideoId?autoplay=1&playsinline=1&rel=0&modestbranding=1"
                    allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                    allowfullscreen
                    referrerpolicy="strict-origin-when-cross-origin">
                  </iframe>
                </body>
                </html>
            """.trimIndent()
            webView.loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null)
        } else {
            webView.loadUrl(searchUrl)
        }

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
                        text = if (cleanVideoId != null) "${request.artist} • YouTube Embed" else "${request.artist} • Tap video to play",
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
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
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
                    text = "YouTube player stops in background (YouTube ToS). For background & lock-screen audio, play FULL (Audius) or LIVE Radio tracks.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    lineHeight = 14.sp
                )
            }
        }
    }
}
