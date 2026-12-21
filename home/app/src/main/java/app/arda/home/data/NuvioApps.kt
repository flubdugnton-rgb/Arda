package app.arda.home.data

/** The Nuvio builds Arda knows, most preferred first. */
object NuvioApps {
    const val ARDA_PLAYER = "app.arda.player"
    val PREFERRED = listOf(ARDA_PLAYER, "com.nuvio.tv.beacon", "com.nuvio.tv")

    /** Those that share their profiles with launchers. */
    val WITH_PROFILES = listOf(ARDA_PLAYER, "app.arda.player.beta", "com.nuvio.tv.beacon")
}
