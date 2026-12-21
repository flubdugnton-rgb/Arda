package com.nuvio.tv.core.launcher

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.nuvio.tv.core.auth.AuthManager
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.core.sync.ProfileSyncService
import com.nuvio.tv.core.sync.androidtv.AndroidTvChannelSyncService
import com.nuvio.tv.data.local.CustomAvatarDataStore
import com.nuvio.tv.data.local.ProfileDataStore
import com.nuvio.tv.data.local.ProfileLockStateDataStore
import com.nuvio.tv.data.remote.supabase.AvatarRepository
import com.nuvio.tv.domain.model.AuthState
import com.nuvio.tv.domain.model.UserProfile
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "LauncherProvider"

/**
 * The profiles, for Arda Home: `content://<package>.launcher/profiles`, and `call("switch_profile", id)`, which answers
 * once Continue Watching on the TV's home screen is the new profile's. Same shape as Nuvio Beacon's.
 */
class LauncherProvider : ContentProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun profileDataStore(): ProfileDataStore
        fun profileManager(): ProfileManager
        fun lockStates(): ProfileLockStateDataStore
        fun authManager(): AuthManager
        fun avatars(): AvatarRepository
        fun customAvatars(): CustomAvatarDataStore
        fun channelSync(): AndroidTvChannelSyncService
        fun profileSync(): ProfileSyncService
    }

    private val deps: Deps by lazy {
        EntryPointAccessors.fromApplication(requireNotNull(context).applicationContext, Deps::class.java)
    }
    private val switching = Mutex()

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        requireLauncher()
        if (uri.lastPathSegment != "profiles") return null
        return runBlocking(Dispatchers.IO) {
            val profiles = deps.profileDataStore().profilesList.first()
            val active = deps.profileDataStore().activeProfileId.first()
            val pins = deps.lockStates().pinStates.first()
            val auth = settledAuth(pins)
            val avatars = avatarsOf(profiles)
            MatrixCursor(COLUMNS).apply {
                profiles.forEach { p ->
                    addRow(
                        arrayOf<Any?>(
                            p.id,
                            p.name,
                            p.avatarColorHex,
                            avatars[p.id],
                            if (p.id == active) 1 else 0,
                            if (LauncherAccess.isLocked(p.id, pins, auth)) 1 else 0,
                        ),
                    )
                }
            }
        }
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        requireLauncher()
        if (method != "switch_profile") return null
        val result = runCatching { runBlocking(Dispatchers.IO) { switching.withLock { switchTo(arg?.toIntOrNull()) } } }
            .onFailure { Log.w(TAG, "Profile switch failed", it) }
            .getOrDefault(FAILED)
        return Bundle().apply { putString("result", result) }
    }

    private suspend fun switchTo(id: Int?): String {
        val store = deps.profileDataStore()
        val pins = freshPins()
        val decision = LauncherAccess.decideSwitch(
            requested = id,
            active = store.activeProfileId.first(),
            profiles = store.profilesList.first().map { it.id },
            pins = pins,
            auth = settledAuth(pins),
        )
        if (id == null || decision != LauncherAccess.SwitchDecision.SWITCH) return decision.result
        if (!PlayerActivities.closeAll(requireNotNull(context), CLOSE_TIMEOUT_MS)) {
            Log.w(TAG, "The player's screen did not close; not switching")
            return FAILED
        }
        store.setActiveProfile(id)
        // Everything per profile, the Continue Watching cache included, follows this value.
        withTimeoutOrNull(SETTLE_TIMEOUT_MS) { deps.profileManager().activeProfileId.first { it == id } } ?: return FAILED
        withTimeoutOrNull(PUBLISH_TIMEOUT_MS) { deps.channelSync().reconcileFromCache() }
        return decision.result
    }

    /** Asks the account first, since a PIN may have been set on another device; what this TV last knew when offline. */
    private suspend fun freshPins(): Map<Int, Boolean>? {
        val stored = deps.lockStates().pinStates.first()
        if (settledAuth(null) !is AuthState.FullAccount) return stored
        val fresh = withTimeoutOrNull(SETTLE_TIMEOUT_MS) { deps.profileSync().pullProfileLockStates().getOrNull() } ?: return stored
        deps.lockStates().replaceAll(fresh)
        return fresh
    }

    /** The sign-in state is only needed when the PIN states are unknown; right after a start it takes a moment. */
    private suspend fun settledAuth(pins: Map<Int, Boolean>?): AuthState {
        val state = deps.authManager().authState
        if (pins != null) return state.value
        return withTimeoutOrNull(SETTLE_TIMEOUT_MS) { state.first { it !is AuthState.Loading } } ?: AuthState.Loading
    }

    private suspend fun avatarsOf(profiles: List<UserProfile>): Map<Int, String?> {
        val needCatalog = profiles.any { it.avatarUrl.isNullOrBlank() && it.avatarId != null }
        val catalog = if (!needCatalog) emptyList() else {
            val custom = deps.customAvatars().avatars.first()
            // From disk after the first time; the network must not hold the launcher up.
            val standard = withTimeoutOrNull(SETTLE_TIMEOUT_MS) {
                runCatching { deps.avatars().getAvatarCatalog() }.getOrDefault(emptyList())
            }.orEmpty()
            standard + custom
        }
        return profiles.associate { p ->
            val url = p.avatarUrl?.takeIf { it.isNotBlank() }
                ?: p.avatarId?.let { deps.avatars().getAvatarImageUrl(it, catalog) }
            p.id to LauncherAccess.shareableAvatar(url)
        }
    }

    /** The system vouches for [getCallingPackage]: an app can't claim another's name. */
    private fun requireLauncher() {
        if (!LauncherAccess.mayCall(callingPackage)) throw SecurityException("Only Arda Home may use this")
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private companion object {
        val COLUMNS = arrayOf("_id", "name", "color", "avatar_uri", "is_active", "has_pin")
        const val FAILED = "failed"
        const val CLOSE_TIMEOUT_MS = 3_000L
        const val SETTLE_TIMEOUT_MS = 2_000L
        const val PUBLISH_TIMEOUT_MS = 4_000L
    }
}
