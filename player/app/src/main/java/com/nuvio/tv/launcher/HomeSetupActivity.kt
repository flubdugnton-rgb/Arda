package com.nuvio.tv.launcher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.launcher.HomeButtonHelper
import com.nuvio.tv.core.launcher.InstalledApp
import com.nuvio.tv.ui.newlook.home.AppArtwork
import com.nuvio.tv.ui.newlook.home.installedApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Makes Arda the TV's home screen: the Home button helper, and Android's own choice of home app. */
class HomeSetupActivity : ComponentActivity() {
    private val helper by lazy { HomeButtonHelper(applicationContext) }
    /** Bumped on every return, as the changes happen on Android's own screens. */
    private var visits by mutableIntStateOf(0)

    private enum class Helper { INSTALL, UPDATE, TURN_ON, ON }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Content() }
    }

    override fun onResume() {
        super.onResume()
        visits++
    }

    @Composable
    private fun Content() {
        val first = remember { FocusRequester() }
        val installs by HomeButtonHelper.results.collectAsState()
        val state by produceState<Helper?>(null, visits, installs) {
            value = withContext(Dispatchers.IO) {
                val installed = helper.installedVersion()
                when {
                    HomeButtonHelper.shouldInstall(helper.bundledVersion(), installed) ->
                        if (installed == null) Helper.INSTALL else Helper.UPDATE
                    helper.isEnabled() -> Helper.ON
                    else -> Helper.TURN_ON
                }
            }
        }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { first.requestFocus() }
        }
        Column(
            Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).padding(48.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.launcher_setup), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.launcher_setup_body), color = Color(0xFFB8B8B8), fontSize = 14.sp,
                modifier = Modifier.widthIn(max = 520.dp).padding(bottom = 10.dp)
            )
            val status = when (state) {
                Helper.INSTALL -> R.string.launcher_helper_install
                Helper.UPDATE -> R.string.launcher_helper_update
                Helper.TURN_ON -> R.string.launcher_helper_turn_on
                Helper.ON -> R.string.launcher_helper_on
                null -> null
            }
            SetupRow(stringResource(R.string.launcher_home_button), status?.let { stringResource(it) }.orEmpty(), Modifier.focusRequester(first)) {
                when (state) {
                    Helper.INSTALL, Helper.UPDATE -> if (!helper.install()) failed()
                    Helper.TURN_ON, Helper.ON -> open(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    null -> Unit
                }
            }
            SetupRow(stringResource(R.string.launcher_default_home), "", Modifier) { open(Settings.ACTION_HOME_SETTINGS) }
            SetupRow(stringResource(R.string.launcher_tv_settings), "", Modifier) { open(Settings.ACTION_SETTINGS) }
            // The apps too: this page is the way out when Home itself can't open yet (sign-in, a PIN with no network).
            val store = remember { installedApps(applicationContext) }
            val apps by store.apps.collectAsState()
            LazyRow(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                items(apps.orEmpty(), key = { it.pkg }) { app ->
                    AppButton(app) { if (!store.open(this@HomeSetupActivity, app.pkg)) failed() }
                }
            }
        }
    }

    private fun open(action: String) {
        if (runCatching { startActivity(Intent(action)) }.isSuccess) return
        if (runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }.isFailure) failed()
    }

    private fun failed() = Toast.makeText(this, R.string.launcher_open_failed, Toast.LENGTH_SHORT).show()
}

/** tvOS's settings row: translucent at rest, a white pill with black text when focused. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SetupRow(title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x1FFFFFFF), contentColor = Color.White,
            focusedContainerColor = Color.White, focusedContentColor = Color.Black,
            pressedContainerColor = Color.White, pressedContentColor = Color.Black
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        modifier = modifier.widthIn(max = 520.dp).fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(value, fontSize = 16.sp)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AppButton(app: InstalledApp, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            modifier = Modifier.size(128.dp, 72.dp)
        ) { AppArtwork(app.pkg, app.label, 72.dp) }
        Text(
            app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(120.dp)
        )
    }
}

/** On the screens before Home (sign-in, profiles): the way to the apps and the TV's settings. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeSetupButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x33FFFFFF), contentColor = Color.White,
            focusedContainerColor = Color.White, focusedContentColor = Color.Black,
            pressedContainerColor = Color.White, pressedContentColor = Color.Black
        ),
        modifier = modifier
    ) {
        Text(
            stringResource(R.string.launcher_apps_and_settings), fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
