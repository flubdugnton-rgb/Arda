@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.util.BlurTransformation
import com.nuvio.tv.ui.util.localizeEpisodeTitle

private val PictureShape = RoundedCornerShape(12.dp)
private val PictureFocus = Border(border = BorderStroke(3.dp, Color.White), shape = PictureShape)
private val Dimmed = Color.White.copy(alpha = 0.68f)

/** The panel under the tabs; the video keeps playing behind it. */
@Composable
internal fun PlayerTabPanel(
    tab: PlayerTab,
    uiState: PlayerUiState,
    isLive: Boolean,
    qualityLabel: String?,
    /** Where Down from the tab lands. */
    entryFocus: FocusRequester,
    /** Where Up from the panel goes back to. */
    tabFocus: FocusRequester,
    onEvent: (PlayerEvent) -> Unit,
    /** Something was chosen that is about the video itself: back to the timeline. */
    onLeavePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toTab: () -> Unit = { runCatching { tabFocus.requestFocus() } }
    when (tab) {
        PlayerTab.INFO -> InfoPanel(uiState, isLive, qualityLabel, entryFocus, toTab, onEvent, onLeavePanel, modifier)
        PlayerTab.CAST -> CastPanel(uiState.castMembers, entryFocus, toTab, modifier)
        PlayerTab.EPISODES -> EpisodesPanel(uiState, entryFocus, toTab, onEvent, modifier)
    }
}

@Composable
private fun InfoPanel(
    uiState: PlayerUiState,
    isLive: Boolean,
    qualityLabel: String?,
    entryFocus: FocusRequester,
    toTab: () -> Unit,
    onEvent: (PlayerEvent) -> Unit,
    onLeavePanel: () -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val episode = remember(uiState.episodesAll, uiState.currentSeason, uiState.currentEpisode) {
        uiState.episodesAll.firstOrNull {
            uiState.currentEpisode != null && it.season == uiState.currentSeason && it.episode == uiState.currentEpisode
        }
    }
    val cover = episode?.thumbnail?.takeIf { it.isNotBlank() } ?: uiState.backdrop
    val heading = uiState.currentEpisodeTitle?.takeIf { uiState.currentEpisode != null && it.isNotBlank() }
        ?.localizeEpisodeTitle(context) ?: uiState.contentName ?: uiState.title
    val synopsis = episode?.overview?.takeIf { it.isNotBlank() } ?: uiState.description.orEmpty()
    val canPlayNext = uiState.nextEpisode?.hasAired == true &&
        (uiState.postPlayMode as? PostPlayMode.AutoPlay)?.let { !it.searching && it.countdownSec == null } != false

    // Pressed or started by itself, "next episode" stops being offered; while it has focus it stays, doing nothing.
    var nextFocused by remember { mutableStateOf(false) }
    val showNext = canPlayNext || nextFocused

    Row(
        modifier = modifier.popGlass().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (!cover.isNullOrBlank()) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(16f / 9f)
                    .clip(PictureShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = heading,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val facts = listOfNotNull(uiState.releaseYear?.takeIf { it.isNotBlank() }, qualityLabel)
            if (facts.isNotEmpty()) {
                Text(text = facts.joinToString("  •  "), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Dimmed)
            }
            Text(
                text = synopsis,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = Color.White.copy(alpha = 0.88f),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val source = uiState.currentStreamName?.replace("\n", " · ")?.takeIf { it.isNotBlank() }
            if (source != null) {
                Text(
                    text = stringResource(R.string.player_via, source),
                    fontSize = 12.sp,
                    color = Dimmed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!isLive || showNext) {
            Column(
                modifier = Modifier.width(210.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                if (!isLive) {
                    PlayerGlassPillButton(
                        text = stringResource(R.string.player_from_start),
                        onClick = {
                            onEvent(PlayerEvent.OnSeekTo(0L))
                            onLeavePanel()
                        },
                        primary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(entryFocus)
                            .stopAtRowEnds(first = true, last = true)
                            .onDirectionDown(up = toTab)
                    )
                }
                if (showNext) {
                    PlayerGlassPillButton(
                        text = stringResource(R.string.player_btn_next_episode),
                        onClick = {
                            if (canPlayNext) {
                                onLeavePanel()
                                onEvent(PlayerEvent.OnPlayNextEpisode)
                            }
                        },
                        primary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { nextFocused = it.isFocused }
                            .then(if (isLive) Modifier.focusRequester(entryFocus).onDirectionDown(up = toTab) else Modifier)
                            .stopAtRowEnds(first = true, last = true)
                    )
                }
            }
        }
    }
}

@Composable
private fun CastPanel(cast: List<MetaCastMember>, entryFocus: FocusRequester, toTab: () -> Unit, modifier: Modifier) {
    // Up always leaves from a visible photo, so the one focused last is there to come back to.
    var lastFocused by remember(cast) { mutableIntStateOf(0) }
    LazyRow(
        modifier = modifier.popGlass(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 22.dp)
    ) {
        itemsIndexed(cast) { index, member ->
            Column(
                modifier = Modifier.width(112.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Card(
                    onClick = {},
                    shape = CardDefaults.shape(CircleShape),
                    colors = CardDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        focusedContainerColor = Color.White.copy(alpha = 0.12f)
                    ),
                    border = CardDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(border = BorderStroke(3.dp, Color.White), shape = CircleShape)
                    ),
                    scale = CardDefaults.scale(focusedScale = 1.06f),
                    modifier = Modifier
                        .size(96.dp)
                        .then(if (index == lastFocused) Modifier.focusRequester(entryFocus) else Modifier)
                        .onFocusChanged { if (it.isFocused) lastFocused = index }
                        .stopAtRowEnds(first = index == 0, last = index == cast.lastIndex)
                        .onDirectionDown(up = toTab)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = member.name.firstOrNull()?.uppercase().orEmpty(),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Dimmed
                        )
                        AsyncImage(
                            model = member.photo?.takeIf { it.isNotBlank() },
                            contentDescription = member.name,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    text = member.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = member.character.orEmpty(),
                    fontSize = 12.sp,
                    color = Dimmed,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EpisodesPanel(
    uiState: PlayerUiState,
    entryFocus: FocusRequester,
    toTab: () -> Unit,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier
) {
    Box(modifier = modifier.popGlass(), contentAlignment = Alignment.Center) {
        if (uiState.episodes.isEmpty()) {
            if (uiState.isLoadingEpisodes) LoadingIndicator() else Text(
                text = uiState.episodesError ?: stringResource(R.string.episodes_panel_no_episodes),
                fontSize = 15.sp,
                color = Dimmed
            )
        } else {
            EpisodeRow(uiState, entryFocus, toTab, onEvent)
        }
    }
}

@Composable
private fun EpisodeRow(
    uiState: PlayerUiState,
    entryFocus: FocusRequester,
    toTab: () -> Unit,
    onEvent: (PlayerEvent) -> Unit
) {
    val episodes = uiState.episodes
    val seasons = remember(uiState.episodesAvailableSeasons) {
        val (specials, regular) = uiState.episodesAvailableSeasons.partition { it == 0 }
        regular.sorted() + specials
    }
    val seasonFocus = remember { FocusRequester() }
    val hasSeasons = seasons.size > 1
    val playing = episodes.indexOfFirst {
        it.season == uiState.currentSeason && it.episode == uiState.currentEpisode
    }.coerceAtLeast(0)
    // Starts at the episode playing (or the season's first), then follows the remote.
    var target by remember(episodes) { mutableIntStateOf(playing) }
    val rowState = rememberLazyListState()
    LaunchedEffect(episodes) { rowState.scrollToItem(playing) }

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        if (hasSeasons) {
            val seasonState = rememberLazyListState()
            val selectedSeason = seasons.indexOf(uiState.episodesSelectedSeason).coerceAtLeast(0)
            LaunchedEffect(selectedSeason, seasons) { seasonState.scrollToItem(selectedSeason) }
            // The pill focused last is still on screen; the selected one may have scrolled away.
            var seasonTarget by remember(selectedSeason, seasons) { mutableIntStateOf(selectedSeason) }
            LazyRow(
                state = seasonState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 18.dp)
            ) {
                itemsIndexed(seasons, key = { _, season -> season }) { index, season ->
                    PlayerPill(
                        text = if (season == 0) stringResource(R.string.episodes_specials)
                        else stringResource(R.string.episodes_season, season),
                        selected = index == selectedSeason,
                        onClick = { onEvent(PlayerEvent.OnEpisodeSeasonSelected(season)) },
                        onFocused = { seasonTarget = index },
                        height = 28.dp,
                        modifier = Modifier
                            .then(if (index == seasonTarget) Modifier.focusRequester(seasonFocus) else Modifier)
                            .stopAtRowEnds(first = index == 0, last = index == seasons.lastIndex)
                            .onDirectionDown(
                                up = toTab,
                                down = { runCatching { entryFocus.requestFocus() } }
                            )
                    )
                }
            }
        }
        LazyRow(
            state = rowState,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 18.dp)
        ) {
            itemsIndexed(episodes, key = { index, episode -> "$index:${episode.id}" }) { index, episode ->
                val key = episode.season?.let { s -> episode.episode?.let { e -> s to e } }
                val progress = key?.let { uiState.episodeWatchProgressMap[it] }
                EpisodeTile(
                    episode = episode,
                    playing = episode.season == uiState.currentSeason && episode.episode == uiState.currentEpisode,
                    watched = key != null && (progress?.isCompleted() == true || key in uiState.watchedEpisodeKeys),
                    progress = progress?.progressPercentage ?: 0f,
                    blurUnwatched = uiState.blurUnwatchedEpisodes,
                    compact = hasSeasons,
                    onClick = { onEvent(PlayerEvent.OnEpisodeSelectedInTab(episode)) },
                    modifier = Modifier
                        .then(if (index == target) Modifier.focusRequester(entryFocus) else Modifier)
                        .onFocusChanged { if (it.isFocused) target = index }
                        .stopAtRowEnds(first = index == 0, last = index == episodes.lastIndex)
                        .onDirectionDown(
                            up = { if (hasSeasons) runCatching { seasonFocus.requestFocus() } else toTab() }
                        )
                )
            }
        }
    }
}

@Composable
private fun EpisodeTile(
    episode: Video,
    playing: Boolean,
    watched: Boolean,
    progress: Float,
    blurUnwatched: Boolean,
    /** With the seasons above, the pictures are a little smaller. */
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val blur = blurUnwatched && !watched && !playing
    val title = episode.title.localizeEpisodeTitle(context).ifBlank { stringResource(R.string.episodes_episode) }
    val pictureHeight = if (compact) 98.dp else 126.dp
    Column(
        modifier = Modifier.width(pictureHeight * 16f / 9f),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Card(
            onClick = onClick,
            shape = CardDefaults.shape(PictureShape),
            colors = CardDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.08f),
                focusedContainerColor = Color.White.copy(alpha = 0.08f)
            ),
            border = CardDefaults.border(border = Border.None, focusedBorder = PictureFocus),
            scale = CardDefaults.scale(focusedScale = 1.03f),
            modifier = modifier.fillMaxWidth().height(pictureHeight)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = remember(episode.thumbnail, blur) {
                        ImageRequest.Builder(context)
                            .data(episode.thumbnail)
                            .crossfade(true)
                            .apply { if (blur) transformations(BlurTransformation()) }
                            .build()
                    },
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (playing || watched) {
                    Icon(
                        imageVector = if (playing) Icons.Default.PlayArrow else Icons.Default.Check,
                        contentDescription = stringResource(if (playing) R.string.cd_current else R.string.episodes_cd_watched),
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            .padding(3.dp)
                    )
                }
                if (!watched && progress > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(Color.White))
                    }
                }
            }
        }
        Text(
            text = episode.episode?.let { "$it. $title" } ?: title,
            fontSize = 13.sp,
            fontWeight = if (playing) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
