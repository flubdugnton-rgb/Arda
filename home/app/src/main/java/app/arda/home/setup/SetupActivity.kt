package app.arda.home.setup

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.arda.home.R
import app.arda.home.data.TrailerPrefs
import app.arda.home.ui.home.HomeViewModel
import app.arda.home.ui.theme.ArdaColors
import app.arda.home.ui.theme.ArdaScreen
import app.arda.home.ui.theme.ArdaShapes
import app.arda.home.ui.theme.ArdaType

/** tvOS-style settings page: TV listings access, the Home button helper, and the default home screen. */
class SetupActivity : ComponentActivity() {
    private lateinit var helper: HelperInstaller
    private lateinit var trailers: TrailerPrefs
    private var refresh by mutableIntStateOf(0)
    private var denials by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        helper = HelperInstaller(this)
        trailers = TrailerPrefs(this)
        denials = getPreferences(MODE_PRIVATE).getInt("denials", 0)
        setContent { ArdaScreen { SetupScreen() } }
    }

    override fun onResume() {
        super.onResume()
        refresh++
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.none { it == PackageManager.PERMISSION_GRANTED }) {
            denials++
            getPreferences(MODE_PRIVATE).edit().putInt("denials", denials).apply()
        }
        refresh++
    }

    private fun tvAccess() = HomeViewModel.READ_TV.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    @Composable
    private fun SetupScreen() {
        val first = remember { FocusRequester() }
        @Suppress("UNUSED_VARIABLE") val tick = refresh // recompose on resume / permission result
        val access = tvAccess()
        val installed = HelperInstaller.isInstalled(packageManager)
        val enabled = installed && helper.isEnabled()
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

        Row(Modifier.fillMaxSize().background(ArdaColors.Background).padding(80.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_arda), null, Modifier.size(280.dp).clip(ArdaShapes.Card))
            }
            Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.settings), style = ArdaType.Title, color = ArdaColors.Primary,
                    modifier = Modifier.padding(bottom = 18.dp))
                SettingsRow(
                    title = stringResource(R.string.setup_cw),
                    value = stringResource(if (access) R.string.on else R.string.off),
                    modifier = Modifier.focusRequester(first),
                ) {
                    @Suppress("DEPRECATION")
                    if (!access) requestPermissions(HomeViewModel.READ_TV.toTypedArray(), 1)
                }
                if (!access && denials >= 2) {
                    Text(stringResource(R.string.setup_cw_adb), style = ArdaType.Caption, color = ArdaColors.Secondary,
                        modifier = Modifier.padding(horizontal = 24.dp))
                }
                SettingsRow(
                    title = stringResource(R.string.setup_home_button),
                    value = stringResource(
                        when {
                            !installed -> R.string.helper_not_installed
                            helper.needsInstall() -> R.string.helper_update
                            enabled -> R.string.on
                            else -> R.string.helper_turn_on
                        },
                    ),
                ) {
                    if (helper.needsInstall()) helper.install() else helper.openAccessibilitySettings()
                }
                SettingsRow(
                    title = stringResource(R.string.setup_trailers),
                    value = stringResource(if (trailers.enabled) R.string.on else R.string.off),
                ) {
                    trailers.enabled = !trailers.enabled
                    refresh++
                }
                SettingsRow(title = stringResource(R.string.setup_default_home), value = "") {
                    val home = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { startActivity(home) }.onFailure {
                        runCatching { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            }
        }
    }
}

/** A tvOS settings row: translucent at rest; a white pill with black text when focused. */
@Composable
fun SettingsRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg by animateColorAsState(if (focused) ArdaColors.FocusedPill else ArdaColors.GlassFill, label = "rowBg")
    val fg = if (focused) ArdaColors.OnFocusedPill else ArdaColors.Primary
    val scale by animateFloatAsState(if (focused) 1.03f else 1f, label = "rowScale")
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(ArdaShapes.Card)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let {
            it()
            Box(Modifier.width(20.dp))
        }
        Text(title, style = ArdaType.Body, color = fg, modifier = Modifier.weight(1f))
        Text(value, style = ArdaType.Body, color = if (focused) fg.copy(alpha = 0.6f) else ArdaColors.Secondary)
        Box(Modifier.width(4.dp))
    }
}
