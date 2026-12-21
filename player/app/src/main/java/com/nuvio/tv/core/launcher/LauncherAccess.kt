package com.nuvio.tv.core.launcher

import com.nuvio.tv.domain.model.AuthState

/** The rules for what a launcher may do with profiles. A PIN is only ever asked for in this app. */
object LauncherAccess {
    /** Opens straight into the active profile instead of asking who's watching. Ignored when that profile has a PIN. */
    const val EXTRA_USE_ACTIVE_PROFILE = "com.nuvio.tv.extra.USE_ACTIVE_PROFILE"
    /** Opens the profile picker. */
    const val EXTRA_SHOW_PROFILES = "com.nuvio.tv.extra.SHOW_PROFILES"

    private const val LAUNCHER = "app.arda.home"

    fun mayCall(callingPackage: String?): Boolean = callingPackage == LAUNCHER

    /**
     * Whether [profileId] must be opened with its PIN. [pins] is null until the account's PIN states have been fetched
     * once on this TV: a signed-in profile then counts as locked, because it might be.
     */
    fun isLocked(profileId: Int, pins: Map<Int, Boolean>?, auth: AuthState): Boolean =
        if (pins != null) pins[profileId] == true else auth !is AuthState.SignedOut

    enum class SwitchDecision(val result: String) {
        SWITCH("ok"),
        ALREADY_ACTIVE("ok"),
        PIN_REQUIRED("pin_required"),
        NOT_FOUND("not_found"),
    }

    fun decideSwitch(
        requested: Int?,
        active: Int,
        profiles: Collection<Int>,
        pins: Map<Int, Boolean>?,
        auth: AuthState,
    ): SwitchDecision = when {
        requested == null || requested !in profiles -> SwitchDecision.NOT_FOUND
        requested == active -> SwitchDecision.ALREADY_ACTIVE
        isLocked(requested, pins, auth) -> SwitchDecision.PIN_REQUIRED
        else -> SwitchDecision.SWITCH
    }

    /** A picture another app can load. Avatars kept as files in this app's own storage can't be read from outside. */
    fun shareableAvatar(url: String?): String? = url?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
}
