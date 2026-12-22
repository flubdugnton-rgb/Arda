package com.nuvio.tv.ui.screens.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nuvio.tv.R
import com.nuvio.tv.launcher.HomeSetupActivity

/** Settings → Default launcher: which app is the TV's home screen, and the remote's Home button. */
@Composable
internal fun LauncherSettingsContent(initialFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(context.isDefaultHome()) }
    // The choice is made on Android's own screen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isDefault = context.isDefaultHome() }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsDetailHeader(
            title = stringResource(R.string.launcher_settings),
            subtitle = stringResource(R.string.launcher_settings_subtitle)
        )
        SettingsGroupCard(modifier = Modifier.fillMaxWidth(), title = null) {
            SettingsActionRow(
                title = stringResource(R.string.launcher_choose_default),
                subtitle = stringResource(R.string.launcher_choose_default_subtitle),
                value = stringResource(if (isDefault) R.string.launcher_is_default else R.string.launcher_not_default),
                onClick = {
                    context.openFirst(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS))
                },
                modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
            )
            SettingsActionRow(
                title = stringResource(R.string.launcher_home_button),
                subtitle = stringResource(R.string.launcher_home_button_subtitle),
                onClick = { context.openFirst(Intent(context, HomeSetupActivity::class.java)) }
            )
            SettingsActionRow(
                title = stringResource(R.string.launcher_tv_settings),
                subtitle = null,
                onClick = { context.openFirst(Intent(Settings.ACTION_SETTINGS)) }
            )
        }
    }
}

private fun Context.isDefaultHome(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        return getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
}

private fun Context.openFirst(vararg intents: Intent) {
    if (intents.none { runCatching { startActivity(it) }.isSuccess }) {
        Toast.makeText(this, R.string.launcher_open_failed, Toast.LENGTH_SHORT).show()
    }
}
