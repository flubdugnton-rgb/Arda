package app.arda.home.ui.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.arda.home.data.TitleRef
import app.arda.home.ui.theme.ArdaMotion
import kotlinx.coroutines.delay

/** Resting this long on a title starts its trailer. */
private const val DWELL_MS = 3_000L
/** A trailer that hasn't started by then is skipped. */
private const val START_TIMEOUT_MS = 15_000L

/**
 * The trailer of [title], muted, in YouTube's own embedded player, faded in once it is really playing. Nothing is drawn
 * (the still picture stays) until then, when there is none, and while Arda isn't in front.
 */
@Composable
fun HeroTrailer(title: TitleRef?, find: suspend (TitleRef) -> List<String>, modifier: Modifier = Modifier) {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (title == null || !lifecycle.isAtLeast(Lifecycle.State.RESUMED)) return
    key(title) { TitleTrailer(title, find, modifier) }
}

@Composable
private fun TitleTrailer(title: TitleRef, find: suspend (TitleRef) -> List<String>, modifier: Modifier) {
    var playback by remember { mutableStateOf(TrailerPlayback()) }
    LaunchedEffect(Unit) {
        delay(DWELL_MS)
        playback = TrailerPlayback(find(title))
    }
    val alpha by animateFloatAsState(if (playback.visible) 1f else 0f, tween(ArdaMotion.HERO_CROSSFADE_MS), label = "trailer")
    val id = playback.current ?: return
    LaunchedEffect(id) {
        delay(START_TIMEOUT_MS)
        if (!playback.visible) playback = playback.on(id, TrailerSignal.FAILED)
    }
    key(id) {
        YouTubeEmbed(id, { playback = playback.on(id, it) }, modifier.graphicsLayer { this.alpha = alpha })
    }
}

@Composable
private fun YouTubeEmbed(id: String, onSignal: (TrailerSignal) -> Unit, modifier: Modifier) {
    val signal by rememberUpdatedState(onSignal)
    // A FrameLayout around it, because a TV can lack a WebView (or be updating it), and creating one then throws.
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            android.widget.FrameLayout(ctx).apply {
                // The remote's focus must never land in here.
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                isFocusable = false
                runCatching { addView(trailerWebView(ctx, id) { signal(it) }) }
                    .onFailure { post { signal(TrailerSignal.FAILED) } }
            }
        },
        onRelease = { frame ->
            (frame.getChildAt(0) as? WebView)?.let {
                frame.removeAllViews()
                it.destroy()
            }
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun trailerWebView(context: Context, id: String, onSignal: (TrailerSignal) -> Unit): WebView {
    val main = Handler(Looper.getMainLooper())
    return WebView(context).apply {
        setBackgroundColor(Color.BLACK)
        isFocusable = false
        settings.javaScriptEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webViewClient = object : WebViewClient() {
            // The page only ever shows the player: no link may take it elsewhere.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame

            // Without this, a crashed or memory-starved web renderer would take the whole launcher down with it.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
                onSignal(TrailerSignal.FAILED)
                return true
            }
        }
        addJavascriptInterface(
            object {
                @JavascriptInterface
                fun signal(name: String) {
                    TrailerSignal.entries.firstOrNull { it.name == name }?.let { main.post { onSignal(it) } }
                }
            },
            "Arda",
        )
        loadDataWithBaseURL(TRAILER_ORIGIN, trailerPage(id), "text/html", "utf-8", null)
    }
}

/** YouTube asks an app that embeds its player to name itself by package. */
private const val TRAILER_ORIGIN = "https://app.arda.home"

/** PLAYING is sent 3 s into the video, once YouTube's title bar has faded. */
internal fun trailerPage(id: String) = """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html,body,#p{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style></head>
<body><div id="p"></div><script>
var shown=false;
function onYouTubeIframeAPIReady(){new YT.Player('p',{videoId:'$id',
playerVars:{autoplay:1,mute:1,controls:0,disablekb:1,fs:0,playsinline:1,rel:0,iv_load_policy:3,origin:'$TRAILER_ORIGIN'},
events:{
onReady:function(e){e.target.mute();e.target.playVideo();
var t=setInterval(function(){if(!shown&&e.target.getCurrentTime()>3){shown=true;clearInterval(t);Arda.signal('PLAYING')}},250)},
onStateChange:function(e){if(e.data===0)Arda.signal('ENDED')},
onError:function(){Arda.signal('FAILED')}}})}
</script><script src="https://www.youtube.com/iframe_api" onerror="Arda.signal('FAILED')"></script></body></html>
""".trim()
