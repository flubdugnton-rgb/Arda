package com.nuvio.tv.core.launcher

import com.nuvio.tv.domain.model.AuthState

/** Whether the TV's home screen may open straight into a profile, or its PIN must be asked for first. */
object LauncherAccess {
    /**
     * [pins] is null until the account's PIN states have been fetched once on this TV: a signed-in profile then counts
     * as locked, because it might be.
     */
    fun isLocked(profileId: Int, pins: Map<Int, Boolean>?, auth: AuthState): Boolean =
        if (pins != null) pins[profileId] == true else auth !is AuthState.SignedOut
}
