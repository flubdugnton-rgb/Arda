package app.arda.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import app.arda.home.setup.SetupActivity
import app.arda.home.ui.home.BannerCache
import app.arda.home.ui.home.HomeEvent
import app.arda.home.ui.home.HomeScreen
import app.arda.home.ui.home.HomeViewModel

/** Arda's home screen. Home while it is already in front scrolls back to the top. */
class HomeActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels()

    private val packagesChanged = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            BannerCache.clear() // an updated app may have a new banner
            vm.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HomeScreen(vm, onOpenSetup = { startActivity(Intent(this, SetupActivity::class.java)) })
        }
        registerReceiver(packagesChanged, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.onEvent(HomeEvent.HomePressed)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packagesChanged) }
        super.onDestroy()
    }

    /** Back on the home screen has nowhere to go. */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() = Unit
}
