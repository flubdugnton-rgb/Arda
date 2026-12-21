package app.arda.home.data

/** The order of the apps dock: pins as the person left them, then well-known TV apps, then everything else A–Z. */
object DockOrder {
    val SEED = listOf(
        "app.arda.player", "com.nuvio.tv.beacon", "com.nuvio.tv", "com.google.android.youtube.tv", "com.netflix.ninja",
        "com.disney.disneyplus", "com.amazon.amazonvideo.livingroom", "com.hbo.hbonow", "com.spotify.tv.android",
    )

    fun arrange(installed: List<TvApp>, pins: List<String>, seed: List<String>): List<TvApp> {
        val byPkg = installed.associateBy { it.pkg }
        val head = (pins + seed).distinct().mapNotNull(byPkg::get)
        val taken = head.mapTo(HashSet()) { it.pkg }
        val rest = installed.filter { it.pkg !in taken }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
        return head + rest
    }
}
