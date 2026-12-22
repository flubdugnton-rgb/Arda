@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import android.view.KeyEvent
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.R
import com.nuvio.tv.core.player.seekpreview.SeekThumbnailEngine
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import kotlinx.coroutines.flow.StateFlow

/** Where the controls sit, so what floats above them (skip, next episode, the seek bar) can follow. */
internal object PlayerControlsMetrics {
    val Side = 48.dp
    val Bottom = 26.dp
    val TabHeight = 36.dp
    val TabGap = 14.dp
    val TimelineHeight = 20.dp
    val HeaderGap = 10.dp
    val ButtonSize = 46.dp
    val PanelHeight = 196.dp
    val PanelGap = 12.dp

    /** The timeline's distance from the bottom, the same with the controls up or only the seek bar. */
    val TimelineBottom = Bottom + TabHeight + TabGap

    /** The bottom of the row with the title and the round buttons. */
    fun headerBottom(tabOpen: Boolean): Dp =
        TimelineBottom + TimelineHeight + HeaderGap + if (tabOpen) PanelHeight + PanelGap else 0.dp

    /** Clear of the round buttons and of the name shown above the focused one. */
    fun aboveButtons(tabOpen: Boolean): Dp = headerBottom(tabOpen) + ButtonSize + 28.dp
}

/** The focus targets of the controls. */
@Stable
internal class PlayerControlsFocus {
    val timeline = FocusRequester()
    val panel = FocusRequester()
    private val buttons = PlayerRoundButton.entries.associateWith { FocusRequester() }
    private val tabs = PlayerTab.entries.associateWith { FocusRequester() }

    fun button(button: PlayerRoundButton): FocusRequester = buttons.getValue(button)
    fun tab(tab: PlayerTab): FocusRequester = tabs.getValue(tab)
}

internal val PlayerUiState.playerTabs: List<PlayerTab>
    get() = PlayerControlsRules.tabs(
        hasCast = castMembers.isNotEmpty(),
        isSeries = currentSeason != null && currentEpisode != null
    )

internal val PlayerUiState.playerRoundButtons: List<PlayerRoundButton>
    get() = PlayerControlsRules.roundButtons(
        hasSubtitles = subtitleTracks.isNotEmpty() || addonSubtitles.isNotEmpty()
    )

/** The player's controls: title and round buttons, timeline, tabs and the open tab's panel. */
@Composable
internal fun PlayerControls(
    uiState: PlayerUiState,
    timeline: StateFlow<PlaybackTimelineState>,
    seekThumbnails: SeekThumbnailEngine?,
    focus: PlayerControlsFocus,
    /** The Skip button, when it shows: above the timeline's left end. */
    skipFocus: FocusRequester?,
    /** The next-episode card, when it shows: above the round buttons. */
    nextCardFocus: FocusRequester?,
    qualityLabel: String?,
    onEvent: (PlayerEvent) -> Unit,
    /** OK on the timeline. */
    onTimelineConfirm: () -> Unit,
    onRoundButton: (PlayerRoundButton) -> Unit,
    onResetHideTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Only the kind of stream is read here: the position moves all the time and is the timeline's own business.
    val timelineState = timeline.collectAsState()
    val isLive by remember(timelineState) { derivedStateOf { timelineState.value.isLive } }
    val tabs = uiState.playerTabs
    val buttons = uiState.playerRoundButtons
    val openTab = uiState.openPlayerTab?.takeIf { it in tabs }
    val panelFraction by animateFloatAsState(if (openTab != null) 1f else 0f, tween(220), label = "playerPanel")

    // Left and right are the picture's, not the language's.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxSize()) {
            // The shades have their own layer, so the moving timeline doesn't make a slow TV redraw them.
            Box(modifier = Modifier.fillMaxSize().graphicsLayer().drawBehind {
                    // Eased shades, so they melt into the picture with no visible edge. No blur: see PlayerPopCard.
                    val top = 160.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.45f to Color.Black.copy(alpha = 0.22f),
                            1f to Color.Transparent,
                            endY = top
                        )
                    )
                    val height = 300.dp.toPx() + PlayerControlsMetrics.PanelHeight.toPx() * panelFraction
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.4f to Color.Black.copy(alpha = 0.32f),
                            0.75f to Color.Black.copy(alpha = 0.66f),
                            1f to Color.Black.copy(alpha = 0.84f),
                            startY = size.height - height,
                            endY = size.height
                        )
                    )
                }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = PlayerControlsMetrics.Bottom)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlayerControlsMetrics.Side),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        // The Skip button takes the title's place while it's there.
                        if (uiState.activeSkipInterval == null) PlayerTitle(uiState, qualityLabel)
                    }
                    PlayerRoundButtons(
                        buttons = buttons,
                        focus = focus,
                        upFocus = nextCardFocus,
                        leftFocus = skipFocus,
                        onClick = onRoundButton,
                        onFocused = onResetHideTimer
                    )
                }

                Box(modifier = Modifier.padding(top = PlayerControlsMetrics.HeaderGap)) {
                    PlayerTimeline(
                        timeline = timeline,
                        switching = uiState.sourceSwitch,
                        pendingPreview = uiState.pendingPreviewSeekPosition,
                        seekThumbnails = seekThumbnails,
                        paused = !uiState.isPlaying && !uiState.isBuffering,
                        modifier = Modifier.padding(horizontal = PlayerControlsMetrics.Side),
                        remote = PlayerTimelineRemote(
                            focusRequester = focus.timeline,
                            onUp = {
                                val target = skipFocus ?: focus.button(buttons.first())
                                runCatching { target.requestFocus() }
                            },
                            onDown = { runCatching { focus.tab(openTab ?: tabs.first()).requestFocus() } },
                            onConfirm = onTimelineConfirm,
                            onScrub = { delta ->
                                if (uiState.sourceSwitch == null) onEvent(PlayerEvent.OnPreviewSeekBy(delta))
                            },
                            onScrubEnd = { onEvent(PlayerEvent.OnCommitPreviewSeek) },
                            onFocused = {
                                // Back up at the timeline, the tab's panel folds away.
                                if (openTab != null) onEvent(PlayerEvent.OnDismissPlayerTab) else onResetHideTimer()
                            }
                        )
                    )
                }

                Row(
                    modifier = Modifier.padding(
                        start = PlayerControlsMetrics.Side,
                        end = PlayerControlsMetrics.Side,
                        top = PlayerControlsMetrics.TabGap
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Keyed: the cast can arrive while a tab has focus, which must stay on that same tab.
                    tabs.forEachIndexed { index, tab ->
                        key(tab) {
                            PlayerPill(
                                text = stringResource(tab.label),
                                selected = tab == openTab,
                                onClick = {
                                    onEvent(if (tab == openTab) PlayerEvent.OnDismissPlayerTab else PlayerEvent.OnShowPlayerTab(tab))
                                },
                                onFocused = {
                                    // With a panel open, moving along the tabs switches it.
                                    if (openTab != null && openTab != tab) onEvent(PlayerEvent.OnShowPlayerTab(tab))
                                    else onResetHideTimer()
                                },
                                modifier = Modifier
                                    .focusRequester(focus.tab(tab))
                                    .stopAtRowEnds(first = index == 0, last = index == tabs.lastIndex)
                                    .onDirectionDown(
                                        up = { runCatching { focus.timeline.requestFocus() } },
                                        down = {
                                            if (tab != openTab) onEvent(PlayerEvent.OnShowPlayerTab(tab))
                                            else runCatching { focus.panel.requestFocus() }
                                        }
                                    )
                            )
                        }
                    }
                }

                var shownTab by remember { mutableStateOf(openTab) }
                if (openTab != null) shownTab = openTab
                AnimatedVisibility(
                    visible = openTab != null,
                    enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut(tween(120))
                ) {
                    shownTab?.let { tab ->
                        PlayerTabPanel(
                            tab = tab,
                            uiState = uiState,
                            isLive = isLive,
                            qualityLabel = qualityLabel,
                            entryFocus = focus.panel,
                            tabFocus = focus.tab(tab),
                            onEvent = onEvent,
                            onLeavePanel = { runCatching { focus.timeline.requestFocus() } },
                            modifier = Modifier
                                .padding(
                                    start = PlayerControlsMetrics.Side,
                                    end = PlayerControlsMetrics.Side,
                                    top = PlayerControlsMetrics.PanelGap
                                )
                                .fillMaxWidth()
                                .height(PlayerControlsMetrics.PanelHeight)
                        )
                    }
                }
            }
        }
    }
}

@get:StringRes
private val PlayerTab.label: Int
    get() = when (this) {
        PlayerTab.INFO -> R.string.player_tab_info
        PlayerTab.CAST -> R.string.player_tab_cast
        PlayerTab.EPISODES -> R.string.player_btn_episodes
    }

/** The title's logo, as on Home's hero and the details page (its name when it has none), and the line under it. */
@Composable
private fun PlayerTitle(uiState: PlayerUiState, qualityLabel: String?) {
    val context = LocalContext.current
    val season = uiState.currentSeason
    val episode = uiState.currentEpisode
    val isEpisode = season != null && episode != null
    val name = if (isEpisode) uiState.contentName ?: uiState.title else uiState.title

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var logoFailed by remember(uiState.logo) { mutableStateOf(false) }
        val logo = uiState.logo?.takeIf { it.isNotBlank() && !logoFailed }
        if (logo != null) {
            AsyncImage(
                model = remember(logo) { ImageRequest.Builder(context).data(logo).memoryCacheKey(logo).build() },
                contentDescription = name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart,
                onError = { logoFailed = true },
                modifier = Modifier.height(58.dp).widthIn(max = 380.dp)
            )
        } else {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val line = buildList {
            if (season != null && episode != null) {
                add(stringResource(R.string.season_episode_format, season, episode))
                uiState.currentEpisodeTitle?.takeIf { it.isNotBlank() }?.let { add(it.localizeEpisodeTitle(context)) }
            } else {
                uiState.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            qualityLabel?.let { add(it) }
        }.joinToString("  •  ")
        if (line.isNotEmpty()) {
            Text(
                text = line,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayerRoundButtons(
    buttons: List<PlayerRoundButton>,
    focus: PlayerControlsFocus,
    upFocus: FocusRequester?,
    leftFocus: FocusRequester?,
    onClick: (PlayerRoundButton) -> Unit,
    onFocused: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        buttons.forEachIndexed { index, button ->
            key(button) {
                GlassRoundButton(
                    icon = when (button) {
                        PlayerRoundButton.SUBTITLES -> Icons.Default.ClosedCaption
                        PlayerRoundButton.AUDIO_QUALITY -> Icons.AutoMirrored.Filled.VolumeUp
                        PlayerRoundButton.MORE -> Icons.Default.MoreHoriz
                    },
                    name = stringResource(
                        when (button) {
                            PlayerRoundButton.SUBTITLES -> R.string.player_btn_subtitles
                            PlayerRoundButton.AUDIO_QUALITY -> R.string.player_btn_audio_quality
                            PlayerRoundButton.MORE -> R.string.player_btn_more
                        }
                    ),
                    onClick = { onClick(button) },
                    onFocused = onFocused,
                    // The last button's name ends with it, or it would run off the screen.
                    nameAlignment = if (index == buttons.lastIndex) Alignment.TopEnd else Alignment.TopCenter,
                    modifier = Modifier
                        .focusRequester(focus.button(button))
                        .focusProperties { if (index == 0 && leftFocus != null) left = leftFocus }
                        .stopAtRowEnds(first = index == 0 && leftFocus == null, last = index == buttons.lastIndex)
                        .onDirectionDown(
                            up = { upFocus?.let { runCatching { it.requestFocus() } } },
                            down = { runCatching { focus.timeline.requestFocus() } }
                        )
                )
            }
        }
    }
}

/** A round glass button; focused it turns white and shows its name above. */
@Composable
private fun GlassRoundButton(
    icon: ImageVector,
    name: String,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    nameAlignment: Alignment,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Box {
        if (focused) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                // Drawn above the button without taking room in the row.
                modifier = Modifier
                    .align(nameAlignment)
                    .offset(y = (-24).dp)
                    .floating(atEnd = nameAlignment == Alignment.TopEnd)
            )
        }
        Card(
            onClick = onClick,
            shape = CardDefaults.shape(CircleShape),
            colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.White),
            border = CardDefaults.border(border = Border.None, focusedBorder = Border.None),
            scale = CardDefaults.scale(focusedScale = 1.08f),
            modifier = modifier
                .onFocusChanged {
                    if (it.isFocused && !focused) onFocused()
                    focused = it.isFocused
                }
                .size(PlayerControlsMetrics.ButtonSize)
                .playerGlass(CircleShape, focused = false, ring = Color.White)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = if (focused) Color.Black else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/** Measures as wide as it likes but takes no room: centred on its spot, or ending at it ([atEnd]). */
private fun Modifier.floating(atEnd: Boolean): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(if (atEnd) -placeable.width else -placeable.width / 2, 0) }
}

/** A glass pill: the tabs and the seasons. White while focused, lit while [selected]. */
@Composable
internal fun PlayerPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    height: Dp = PlayerControlsMetrics.TabHeight
) {
    var focused by remember { mutableStateOf(false) }
    Card(
        onClick = onClick,
        shape = CardDefaults.shape(PlayerPillShape),
        colors = CardDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
            focusedContainerColor = Color.White
        ),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        modifier = modifier
            .onFocusChanged {
                if (it.isFocused && !focused) onFocused()
                focused = it.isFocused
            }
            .height(height)
            .playerGlass(PlayerPillShape, focused = false, ring = Color.White)
    ) {
        Box(modifier = Modifier.fillMaxHeight().padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) Color.Black else Color.White,
                maxLines = 1
            )
        }
    }
}

/** What the remote does on the timeline. */
internal class PlayerTimelineRemote(
    val focusRequester: FocusRequester,
    val onUp: () -> Unit,
    val onDown: () -> Unit,
    val onConfirm: () -> Unit,
    val onScrub: (Long) -> Unit,
    val onScrubEnd: () -> Unit,
    val onFocused: () -> Unit
)

private val TimeStyle = TextStyle(
    fontSize = 14.sp,
    fontWeight = FontWeight.SemiBold,
    // Digits of one width, so the line doesn't twitch every second.
    fontFeatureSettings = "tnum"
)

/**
 * Elapsed time, thin line, remaining time. With a [remote] it takes focus and keys; without one it's the bar that
 * shows while seeking with the controls hidden. Live streams have no line, only the time watched.
 */
@Composable
internal fun PlayerTimeline(
    timeline: StateFlow<PlaybackTimelineState>,
    /** A picked quality or audio is loading: the line holds the old spot and doubles as a loading bar. */
    switching: SourceSwitchUi?,
    pendingPreview: Long?,
    seekThumbnails: SeekThumbnailEngine?,
    paused: Boolean,
    modifier: Modifier = Modifier,
    remote: PlayerTimelineRemote? = null
) {
    val state by timeline.collectAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || remote == null
    val position = switching?.positionMs ?: state.currentPosition
    val duration = switching?.durationMs ?: state.duration

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PlayerControlsMetrics.TimelineHeight)
            .then(if (remote != null) Modifier.timelineKeys(remote) { focused = it } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.isLive && switching == null) {
            if (paused) PausedMark()
            Text(
                text = stringResource(R.string.player_live_watched, PlayerControlsRules.clock(state.watchedDurationMs)),
                style = MaterialTheme.typography.bodyMedium.merge(TimeStyle),
                color = Color.White.copy(alpha = if (active) 1f else 0.75f)
            )
        } else {
            Row(
                modifier = Modifier.widthIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (paused) PausedMark()
                Text(
                    text = PlayerControlsRules.clock(position),
                    style = MaterialTheme.typography.bodyMedium.merge(TimeStyle),
                    color = Color.White,
                    maxLines = 1
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                if (seekThumbnails != null) {
                    SeekThumbnailAnchor(engine = seekThumbnails, positionMs = pendingPreview, durationMs = state.duration)
                }
                TimelineLine(
                    position = position,
                    duration = duration,
                    buffered = if (switching != null) 0L else state.bufferedPosition,
                    active = active,
                    loading = switching != null
                )
            }
            Text(
                text = PlayerControlsRules.remainingLabel(position, duration),
                style = MaterialTheme.typography.bodyMedium.merge(TimeStyle),
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 52.dp)
            )
        }
    }
}

@Composable
private fun PausedMark() {
    Icon(
        imageVector = Icons.Default.Pause,
        contentDescription = stringResource(R.string.cd_pause),
        tint = Color.White,
        modifier = Modifier.size(16.dp)
    )
}

private fun Modifier.timelineKeys(remote: PlayerTimelineRemote, onFocusChange: (Boolean) -> Unit): Modifier = this
    .focusRequester(remote.focusRequester)
    .onFocusChanged {
        onFocusChange(it.isFocused)
        if (it.isFocused) remote.onFocused()
    }
    .onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val scrubKey = native.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        if (native.action == KeyEvent.ACTION_UP) {
            if (scrubKey) remote.onScrubEnd()
            return@onPreviewKeyEvent scrubKey
        }
        if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
        // Held keys repeat: only scrubbing uses that, so holding OK doesn't flicker between play and pause.
        val firstPress = native.repeatCount == 0
        when (native.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (firstPress) remote.onConfirm()
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (firstPress) remote.onUp()
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (firstPress) remote.onDown()
                true
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                remote.onScrub(
                    PlayerScrubRates.deltaMsForKeyRepeat(
                        repeatCount = native.repeatCount,
                        forward = native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    )
                )
                true
            }
            else -> false
        }
    }
    .focusable()

/** 4 dp tall, 6 while [active], when it also takes a round white thumb. The row's height never changes. */
@Composable
private fun TimelineLine(position: Long, duration: Long, buffered: Long, active: Boolean, loading: Boolean) {
    fun fraction(ms: Long) = if (duration > 0L) (ms.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val played by animateFloatAsState(fraction(position), tween(100), label = "played")
    val ahead by animateFloatAsState(if (buffered > position) fraction(buffered) else 0f, tween(200), label = "buffered")
    val thickness by animateDpAsState(if (active) 6.dp else 4.dp, tween(120), label = "lineThickness")
    val line = RoundedCornerShape(3.dp)

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth().height(ThumbSize)
    ) {
        val width = maxWidth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(thickness)
                .clip(line)
                .background(Color.White.copy(alpha = if (active) 0.28f else 0.22f))
        ) {
            Box(Modifier.fillMaxHeight().width(width * ahead).background(Color.White.copy(alpha = 0.28f)))
            Box(Modifier.fillMaxHeight().width(width * played).clip(line).background(Color.White))
            if (loading) LoadingStreak(color = NuvioTheme.colors.Secondary)
        }
        if (active && !loading) {
            Box(
                modifier = Modifier
                    .offset(x = width * played - ThumbSize / 2)
                    .size(ThumbSize)
                    .shadow(6.dp, CircleShape, clip = false)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

private val ThumbSize = 14.dp

/** A soft band of [color] sweeping along the line, left to right, while a new source loads. */
@Composable
private fun LoadingStreak(color: Color) {
    val transition = rememberInfiniteTransition(label = "loadingStreak")
    val sweep by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1_100, easing = LinearEasing)),
        label = "loadingStreakSweep"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val band = size.width * 0.3f
        val centre = size.width * sweep
        drawRect(
            Brush.horizontalGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = 0.95f), Color.Transparent),
                startX = centre - band / 2f,
                endX = centre + band / 2f
            )
        )
    }
}

/** Runs [up] or [down] on the first press of that key and keeps its repeats, so a held key moves one step. */
internal fun Modifier.onDirectionDown(up: (() -> Unit)? = null, down: (() -> Unit)? = null): Modifier =
    onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val action = when (native.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> up
            KeyEvent.KEYCODE_DPAD_DOWN -> down
            else -> null
        } ?: return@onPreviewKeyEvent false
        if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) action()
        true
    }

/** Left on the first and Right on the last item stay there, instead of jumping to whatever lies that way. */
internal fun Modifier.stopAtRowEnds(first: Boolean, last: Boolean): Modifier = onPreviewKeyEvent { event ->
    when (event.nativeKeyEvent.keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> first
        KeyEvent.KEYCODE_DPAD_RIGHT -> last
        else -> false
    }
}
