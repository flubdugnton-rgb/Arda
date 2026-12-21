package app.arda.home.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.size
import androidx.tv.material3.Text
import app.arda.home.R
import app.arda.home.data.Profile
import app.arda.home.setup.SettingsRow
import app.arda.home.ui.theme.ArdaColors
import app.arda.home.ui.theme.ArdaScreen
import app.arda.home.ui.theme.ArdaShapes
import app.arda.home.ui.theme.ArdaType
import coil3.compose.AsyncImage

/** Control Center style: the profiles, in a panel at the top right. Its own window, so focus stays in it and Back closes it. */
@Composable
fun ProfilePanel(profiles: List<Profile>, onPick: (Profile) -> Unit, onManage: () -> Unit, onDismiss: () -> Unit) {
    val start = remember { FocusRequester() }
    val startAt = profiles.indexOfFirst { it.active }.coerceAtLeast(0)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ArdaScreen {
            var focused by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                repeat(10) {
                    withFrameNanos { }
                    runCatching { start.requestFocus() }
                    if (focused) return@LaunchedEffect
                }
            }
            Box(Modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.TopEnd) {
                Column(
                    Modifier
                        .width(620.dp)
                        .onFocusChanged { focused = it.hasFocus }
                        .clip(ArdaShapes.Dock)
                        .background(ArdaColors.Panel)
                        .verticalScroll(rememberScrollState())
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.profiles), style = ArdaType.RowTitle, color = ArdaColors.Primary,
                        modifier = Modifier.padding(start = 24.dp, bottom = 8.dp))
                    profiles.forEachIndexed { i, p ->
                        SettingsRow(
                            title = p.name,
                            value = when {
                                p.active -> "✓"
                                p.hasPin -> stringResource(R.string.profile_pin)
                                else -> ""
                            },
                            modifier = if (i == startAt) Modifier.focusRequester(start) else Modifier,
                            leading = { Avatar(p, Modifier.size(56.dp)) },
                        ) { onPick(p) }
                    }
                    SettingsRow(title = stringResource(R.string.profiles_manage), value = "", onClick = onManage)
                }
            }
        }
    }
}

/** The profile's picture, over its colour and initial (which show while it loads, or when there is none). */
@Composable
fun Avatar(profile: Profile, modifier: Modifier = Modifier) {
    val color = remember(profile.color) {
        profile.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: ArdaColors.AvatarFallback
    }
    Box(modifier.clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(profile.initial, style = ArdaType.Caption, color = ArdaColors.Primary)
        profile.avatar?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}
