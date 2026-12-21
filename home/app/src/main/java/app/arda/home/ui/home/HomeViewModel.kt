package app.arda.home.ui.home

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.tv.TvContract
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.arda.home.R
import app.arda.home.data.AppsRepository
import app.arda.home.data.CwItem
import app.arda.home.data.Profile
import app.arda.home.data.ProfilesRepository
import app.arda.home.data.ProfilesRepository.Companion.inActiveProfile
import app.arda.home.data.SwitchResult
import app.arda.home.data.TitleRef
import app.arda.home.data.TrailerPrefs
import app.arda.home.data.TrailerRepository
import app.arda.home.data.WatchNextRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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
    private val profilesRepo = ProfilesRepository(app)
    private val _profiles = MutableStateFlow<List<Profile>>(emptyList())
    val profiles: StateFlow<List<Profile>> = _profiles.asStateFlow()
    private var switching: Job? = null

    fun onEvent(event: HomeEvent) = _state.update { reduce(it, event) }

    private var appsStale = true
    private var profilesLoading: Job? = null

    /** The TV's Watch Next table changed. The player writes to it after Arda is already back in front. */
    private val watchNextObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = load(afterMs = 300) // it changes row by row: once, at the end
    }
    private var observing = false

    /** Reloads apps, profiles and Continue Watching (on start, on return to Home, when apps are installed or removed). */
    fun refresh() {
        appsStale = true
        load()
        loadProfiles()
    }

    private fun load(afterMs: Long = 0) {
        // The newest reload wins: onResume, installs and Watch Next changes can arrive together.
        loading?.cancel()
        loading = viewModelScope.launch {
            delay(afterMs)
            val ctx = getApplication<Application>()
            val allowed = READ_TV.any { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
            if (allowed && !observing) observing = runCatching {
                ctx.contentResolver.registerContentObserver(TvContract.WatchNextPrograms.CONTENT_URI, true, watchNextObserver)
            }.isSuccess
            val cw = if (allowed) watchNext.load() else Result.failure(SecurityException("no TV listings access"))
            // Still stale if a newer reload cancels this one first, so that one loads them.
            val appList = if (appsStale) withContext(Dispatchers.IO) { apps.load() } else state.value.apps
            ensureActive()
            appsStale = false
            onEvent(HomeEvent.Loaded(cw.getOrDefault(emptyList()), appList, cwAvailable = cw.isSuccess))
        }
    }

    private fun loadProfiles() {
        profilesLoading?.cancel()
        profilesLoading = viewModelScope.launch {
            // No answer (the player is updating, say): keep showing the last known ones.
            profilesRepo.load()?.let { _profiles.value = it }
        }
    }

    fun switchProfile(profile: Profile) {
        if (profile.active || switching?.isActive == true) return
        profilesLoading?.cancel() // it would bring back the old active profile
        switching = viewModelScope.launch {
            when (profilesRepo.switchTo(profile)) {
                SwitchResult.OK -> {
                    _profiles.update { list -> list.map { it.copy(active = it.id == profile.id) } }
                    load()
                }
                SwitchResult.PIN_REQUIRED -> if (!profilesRepo.openPicker(profile.pkg)) switchFailed()
                SwitchResult.FAILED -> { switchFailed(); loadProfiles() }
            }
        }
    }

    /** New profiles, names, pictures and PINs are the player's business. */
    fun manageProfiles() {
        profiles.value.firstOrNull()?.let { profilesRepo.openPicker(it.pkg) }
    }

    private fun switchFailed() =
        Toast.makeText(getApplication(), R.string.profile_switch_failed, Toast.LENGTH_SHORT).show()

    override fun onCleared() {
        if (observing) getApplication<Application>().contentResolver.unregisterContentObserver(watchNextObserver)
    }

    /** The title's trailers, or none when they are turned off in Settings. */
    suspend fun trailersOf(title: TitleRef): List<String> = if (trailerPrefs.enabled) trailers.find(title) else emptyList()

    /** Opens a Continue Watching item where it left off, falling back to just its app. */
    fun open(item: CwItem) {
        if (switching?.isActive == true) return // still the old profile's title
        val ctx = getApplication<Application>()
        val opened = item.intentUri?.let { uri ->
            runCatching {
                ctx.startActivity(Intent.parseUri(uri, Intent.URI_INTENT_SCHEME).inActiveProfile(item.pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        } ?: false
        if (!opened) apps.launch(item.pkg)
    }

    companion object {
        val READ_TV = listOf("com.android.providers.tv.permission.READ_EPG_DATA", "android.permission.READ_TV_LISTINGS")
    }
}
