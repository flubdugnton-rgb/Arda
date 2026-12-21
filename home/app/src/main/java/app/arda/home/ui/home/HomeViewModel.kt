package app.arda.home.ui.home

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.arda.home.data.AppsRepository
import app.arda.home.data.CwItem
import app.arda.home.data.TitleRef
import app.arda.home.data.TrailerPrefs
import app.arda.home.data.TrailerRepository
import app.arda.home.data.WatchNextRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    val apps = AppsRepository(app)
    private val trailers = TrailerRepository()
    private val trailerPrefs = TrailerPrefs(app)
    private val watchNext = WatchNextRepository(app)
    private val _state = MutableStateFlow(HomeState.EMPTY)
    val state: StateFlow<HomeState> = _state.asStateFlow()
    private var loading: Job? = null

    fun onEvent(event: HomeEvent) = _state.update { reduce(it, event) }

    /** Reloads apps and Continue Watching (on start, on return to Home, when apps are installed or removed). */
    fun refresh() {
        // A newer refresh wins: onResume and app-install broadcasts can arrive together.
        loading?.cancel()
        loading = viewModelScope.launch {
            val ctx = getApplication<Application>()
            val allowed = READ_TV.any { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
            val cw = if (allowed) watchNext.load() else Result.failure(SecurityException("no TV listings access"))
            val appList = withContext(Dispatchers.IO) { apps.load() }
            onEvent(HomeEvent.Loaded(cw.getOrDefault(emptyList()), appList, cwAvailable = cw.isSuccess))
        }
    }

    /** The title's trailers, or none when they are turned off in Settings. */
    suspend fun trailersOf(title: TitleRef): List<String> = if (trailerPrefs.enabled) trailers.find(title) else emptyList()

    /** Opens a Continue Watching item where it left off, falling back to just its app. */
    fun open(item: CwItem) {
        val ctx = getApplication<Application>()
        val opened = item.intentUri?.let { uri ->
            runCatching {
                ctx.startActivity(Intent.parseUri(uri, Intent.URI_INTENT_SCHEME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        } ?: false
        if (!opened) apps.launch(item.pkg)
    }

    companion object {
        val READ_TV = listOf("com.android.providers.tv.permission.READ_EPG_DATA", "android.permission.READ_TV_LISTINGS")
    }
}
