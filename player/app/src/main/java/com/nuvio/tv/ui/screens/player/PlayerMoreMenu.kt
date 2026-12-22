@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.local.InternalPlayerEngine
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames

/** The round "More" button's menu: everything that isn't on the player's own screen. */
@Composable
internal fun PlayerMoreMenu(
    /** The menu is open, even while something it opened (the technical info) covers it. */
    open: Boolean,
    visible: Boolean,
    uiState: PlayerUiState,
    onItem: (PlayerMoreItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = PlayerControlsRules.moreItems(reportsEnabled = uiState.playbackIssueReportsEnabled)
    var lastFocused by remember(open) { mutableStateOf(items.first()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) focus.requestFocusAfterFrames()
    }

    PlayerPopCard(
        visible = visible,
        modifier = modifier,
        head = {
            Text(
                text = stringResource(R.string.player_btn_more),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    ) {
        Column(
            modifier = Modifier.heightIn(max = PopListMaxHeight + 40.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                PopRow(
                    selected = false,
                    onClick = { onItem(item) },
                    modifier = Modifier
                        .then(if (item == lastFocused) Modifier.focusRequester(focus) else Modifier)
                        .onFocusChanged { if (it.isFocused) lastFocused = item }
                ) { primary, secondary ->
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.padding(end = 12.dp).size(20.dp)
                    )
                    PopRowText(title = stringResource(item.label), primary = primary, secondary = secondary)
                    PopRowEnd(selected = false, note = note(item, uiState), secondary = secondary)
                }
            }
        }
    }
}

private val PlayerMoreItem.icon: ImageVector
    get() = when (this) {
        PlayerMoreItem.SOURCES -> Icons.Default.VideoLibrary
        PlayerMoreItem.SPEED -> Icons.Default.Speed
        PlayerMoreItem.ASPECT_RATIO -> Icons.Default.AspectRatio
        PlayerMoreItem.SWITCH_PLAYER -> Icons.Default.SwapHoriz
        PlayerMoreItem.EXTERNAL_PLAYER -> Icons.AutoMirrored.Filled.OpenInNew
        PlayerMoreItem.STREAM_INFO -> Icons.Default.Info
        PlayerMoreItem.REPORT -> Icons.Default.BugReport
    }

private val PlayerMoreItem.label: Int
    get() = when (this) {
        PlayerMoreItem.SOURCES -> R.string.player_btn_sources
        PlayerMoreItem.SPEED -> R.string.player_btn_speed
        PlayerMoreItem.ASPECT_RATIO -> R.string.player_btn_aspect
        PlayerMoreItem.SWITCH_PLAYER -> R.string.player_btn_switch_player
        PlayerMoreItem.EXTERNAL_PLAYER -> R.string.player_btn_external
        PlayerMoreItem.STREAM_INFO -> R.string.player_btn_stream_info
        PlayerMoreItem.REPORT -> R.string.player_btn_report
    }

/** What's picked now, at the row's end. */
@Composable
private fun note(item: PlayerMoreItem, uiState: PlayerUiState): String? = when (item) {
    PlayerMoreItem.SPEED ->
        if (uiState.playbackSpeed == 1f) stringResource(R.string.player_speed_normal) else "${uiState.playbackSpeed}x"
    // With tunneling the TV scales the picture itself; its state isn't one of these modes.
    PlayerMoreItem.ASPECT_RATIO ->
        if (uiState.tunnelingEnabled) null else stringResource(uiState.aspectMode.labelResId)
    PlayerMoreItem.SWITCH_PLAYER -> when (uiState.internalPlayerEngine) {
        InternalPlayerEngine.EXOPLAYER -> stringResource(R.string.playback_engine_exoplayer)
        InternalPlayerEngine.MVP_PLAYER -> stringResource(R.string.playback_engine_mvplayer)
        InternalPlayerEngine.AUTO -> null
    }
    PlayerMoreItem.REPORT -> when (uiState.playbackIssueReportStatus) {
        PlaybackIssueReportStatus.Sending -> stringResource(R.string.player_report_note_sending)
        PlaybackIssueReportStatus.Sent -> uiState.playbackIssueReportId
        else -> null
    }
    else -> null
}
