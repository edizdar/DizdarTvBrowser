package com.eroldizdar.dizdartvbrowser

import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import java.util.Locale

private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 12; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

private data class VideoQualityOption(
    val label: String,
    val height: Int,
    val trackGroup: TrackGroup?,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
@Composable
fun StreamPlayerOverlay(
    streamUrl: String,
    title: String,
    referer: String?,
    strings: UiStrings,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var isBuffering by remember { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showControls by remember { mutableStateOf(true) }
    var showQualityMenu by remember { mutableStateOf(false) }

    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    var currentSpeed by remember { mutableFloatStateOf(1.0f) }

    var qualityOptions by remember(strings.qualityAuto) {
        mutableStateOf(listOf(VideoQualityOption(strings.qualityAuto, Int.MAX_VALUE, null, -1)))
    }
    var selectedQualityLabel by remember(strings.qualityAuto) { mutableStateOf(strings.qualityAuto) }

    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    val rootFocusRequester = remember { FocusRequester() }
    val closeBtnFocus = remember { FocusRequester() }
    val qualityMenuFocus = remember { FocusRequester() }

    val exoPlayer = remember(streamUrl, referer) {
        val headers = mutableMapOf<String, String>()
        if (!referer.isNullOrBlank()) {
            headers["Referer"] = referer
            try {
                val uri = referer.toUri()
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    headers["Origin"] = "${uri.scheme}://${uri.host}"
                }
            } catch (_: Exception) {}
        }
        try {
            val cookie = CookieManager.getInstance().getCookie(streamUrl)
                ?: referer?.let { CookieManager.getInstance().getCookie(it) }
            if (!cookie.isNullOrBlank()) {
                headers["Cookie"] = cookie
            }
        } catch (_: Exception) {}

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(BROWSER_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(headers)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build().apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> isBuffering = true
                            Player.STATE_READY -> {
                                isBuffering = false
                                errorMsg = null
                            }
                            Player.STATE_ENDED -> {
                                isBuffering = false
                                showControls = true
                            }
                            else -> {}
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        isPaused = !isPlaying
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        val found = mutableListOf<VideoQualityOption>()
                        val seenHeights = mutableSetOf<Int>()
                        for (group in tracks.groups) {
                            if (group.type == C.TRACK_TYPE_VIDEO) {
                                for (i in 0 until group.length) {
                                    if (!group.isTrackSupported(i)) continue
                                    val format = group.getTrackFormat(i)
                                    val h = format.height
                                    if (h > 0 && seenHeights.add(h)) {
                                        found.add(
                                            VideoQualityOption(
                                                label = "${h}p",
                                                height = h,
                                                trackGroup = group.mediaTrackGroup,
                                                trackIndex = i
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        val sorted = found.sortedByDescending { it.height }
                        qualityOptions = listOf(VideoQualityOption(strings.qualityAuto, Int.MAX_VALUE, null, -1)) + sorted
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        isBuffering = false
                        errorMsg = strings.playerError(error.errorCodeName)
                        showControls = true
                    }
                })
                setMediaItem(MediaItem.fromUri(streamUrl))
                playWhenReady = true
                prepare()
            }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    BackHandler(enabled = true) {
        if (showQualityMenu) {
            showQualityMenu = false
        } else {
            onClose()
        }
    }

    // Update position / duration only while controls are visible (zero idle overhead)
    LaunchedEffect(showControls) {
        while (showControls) {
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.let { if (it == C.TIME_UNSET || it < 0L) 0L else it }
            delay(500L)
        }
    }

    LaunchedEffect(showControls, showQualityMenu, errorMsg) {
        if (showControls && !showQualityMenu && errorMsg == null) {
            delay(6000L)
            showControls = false
        }
    }

    LaunchedEffect(showControls, showQualityMenu) {
        if (showQualityMenu) {
            delay(100)
            try { qualityMenuFocus.requestFocus() } catch (_: Exception) {}
        } else if (showControls) {
            delay(100)
            try { closeBtnFocus.requestFocus() } catch (_: Exception) {}
        } else {
            // Keep focus on root player Box while controls are hidden so D-pad always wakes them
            delay(50)
            try { rootFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    val code = ev.nativeKeyEvent.keyCode
                    when (code) {
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!showControls) {
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtLeast(0L))
                                showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!showControls) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MENU -> {
                            if (!showControls) {
                                showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }
                false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.player = exoPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && errorMsg == null) {
            CircularProgressIndicator(
                color = AccentCyan,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (errorMsg != null) {
            Surface(
                color = Color(0xF0080B11),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0x66FF5252)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errorMsg ?: "",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlayerActionButton(
                            text = strings.watchOnSitePlayer,
                            onClick = onClose
                        )
                        PlayerActionButton(
                            text = strings.externalPlayerVlc,
                            onClick = { openInExternalPlayer(context, streamUrl, strings) }
                        )
                    }
                }
            }
        }

        if (showControls) {
            // Top Control Bar
            Surface(
                color = Color(0xCC080B11),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = title.ifBlank { strings.liveVideoFallback },
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = streamUrl,
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerActionButton(
                            text = "⏪ -10s",
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }
                        )
                        PlayerActionButton(
                            text = if (isPaused) strings.resume else strings.pause,
                            onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }
                        )
                        PlayerActionButton(
                            text = "⏩ +10s",
                            onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }
                        )
                        PlayerActionButton(
                            text = "⚡ ${formatSpeed(currentSpeed)}",
                            onClick = {
                                val nextIdx = (speedOptions.indexOf(currentSpeed) + 1) % speedOptions.size
                                val nextSpeed = speedOptions[nextIdx]
                                currentSpeed = nextSpeed
                                exoPlayer.setPlaybackSpeed(nextSpeed)
                            }
                        )
                        PlayerActionButton(
                            text = "⚙ $selectedQualityLabel",
                            onClick = { showQualityMenu = !showQualityMenu }
                        )
                        PlayerActionButton(
                            text = strings.external,
                            onClick = { openInExternalPlayer(context, streamUrl, strings) }
                        )
                        PlayerActionButton(
                            text = strings.backToSite,
                            onClick = onClose,
                            modifier = Modifier.focusRequester(closeBtnFocus)
                        )
                    }
                }
            }

            // Bottom Time & Progress Bar (for non-live videos)
            if (durationMs > 0L) {
                Surface(
                    color = Color(0xBB080B11),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDuration(currentPositionMs),
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = formatDuration(durationMs),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) },
                            color = AccentCyan,
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier.fillMaxWidth().height(4.dp)
                        )
                    }
                }
            }
        }

        // Quality Selector Popup
        if (showQualityMenu) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .width(220.dp)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xF5080B11),
                border = BorderStroke(1.5.dp, AccentCyan)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.playbackQuality,
                        color = AccentCyan,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (qualityOptions.size <= 1) {
                        Text(
                            text = strings.singleQualityInfo,
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    qualityOptions.forEachIndexed { idx, opt ->
                        val isSelected = selectedQualityLabel == opt.label
                        PlayerActionButton(
                            text = if (isSelected) "✓ ${opt.label}" else opt.label,
                            modifier = if (idx == 0) Modifier.fillMaxWidth().focusRequester(qualityMenuFocus) else Modifier.fillMaxWidth(),
                            onClick = {
                                selectedQualityLabel = opt.label
                                val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                if (opt.trackGroup != null && opt.trackIndex >= 0) {
                                    builder.addOverride(
                                        TrackSelectionOverride(opt.trackGroup, listOf(opt.trackIndex))
                                    )
                                }
                                exoPlayer.trackSelectionParameters = builder.build()
                                showQualityMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x"
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%02d:%02d", m, s)
}

fun openInExternalPlayer(context: Context, url: String, strings: UiStrings? = null) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(url.toUri(), "video/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, strings?.choosePlayer ?: "Choose Player").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {
        Toast.makeText(context, strings?.noExternalPlayer ?: "No external video player found.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun PlayerActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused },
        shape = RoundedCornerShape(8.dp),
        color = if (isFocused) AccentCyan else SearchBarBg,
        border = BorderStroke(1.dp, if (isFocused) AccentCyan else Color(0x33FFFFFF))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isFocused) BgStart else TextPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}
