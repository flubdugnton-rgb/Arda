package com.nuvio.tv.core.intro

import android.content.Context
import android.provider.Settings

/** The logo intro as the TV's greeting: once each time the TV starts, not each time Android reopens the launcher. */
object StartupIntro {
    private const val FILE = "startup_intro"
    private const val KEY = "boot"

    /** Plays the intro if this start of the TV hasn't had it. */
    fun playOncePerBoot(context: Context) {
        val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, UNKNOWN)
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (!isDue(boot, prefs.getInt(KEY, UNKNOWN))) return
        prefs.edit().putInt(KEY, boot).apply()
        PlaybackIntroState.start()
    }

    /** [boot] is Android's count of starts, or [UNKNOWN] on a TV that doesn't keep it: then it never plays. */
    internal fun isDue(boot: Int, lastPlayed: Int): Boolean = boot != UNKNOWN && boot != lastPlayed

    internal const val UNKNOWN = -1
}
