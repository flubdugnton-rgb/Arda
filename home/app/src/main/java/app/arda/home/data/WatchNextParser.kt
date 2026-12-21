package app.arda.home.data

import java.net.URLDecoder

/**
 * Turns rows of Android TV's Watch Next table into [CwItem]s. Arda Player and Nuvio put the title's backdrop, its
 * official logo and its plain name into the extras of the row's intent, so those win over the generic columns.
 */
object WatchNextParser {

    fun parse(row: Map<String, String?>): CwItem? {
        val pkg = row["package_name"].clean() ?: return null
        val extras = intentExtras(row["intent_uri"])
        val title = extras["name"].clean() ?: row["title"].clean() ?: return null
        val position = row["last_playback_position_millis"]?.toLongOrNull()
        val duration = row["duration_millis"]?.toLongOrNull()
        val progress = if (position != null && duration != null && duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else null
        return CwItem(
            pkg = pkg,
            title = title,
            subtitle = subtitle(row),
            backdrop = extras["backdrop"].clean(),
            poster = row["poster_art_uri"].clean() ?: row["thumbnail_uri"].clean(),
            logo = extras["logo"].clean(),
            progress = progress,
            engagedAt = row["last_engagement_time_utc_millis"]?.toLongOrNull() ?: 0L,
            intentUri = row["intent_uri"].clean(),
            titleRef = TitleRef.from(extras["contentId"], extras["videoId"], extras["contentType"]),
        )
    }

    /** [preferred] apps first, in that order; within each app (and among the rest) the most recently watched first. */
    fun order(items: List<CwItem>, preferred: List<String>): List<CwItem> =
        items.sortedWith(
            compareBy<CwItem> { preferred.indexOf(it.pkg).let { i -> if (i < 0) preferred.size else i } }
                .thenByDescending { it.engagedAt },
        )

    private fun subtitle(row: Map<String, String?>): String? {
        val season = row["season_display_number"].clean()
        val episode = row["episode_display_number"].clean()
        val name = row["episode_title"].clean()
        val number = if (season != null && episode != null) "T$season:E$episode" else episode?.let { "E$it" }
        return listOfNotNull(number, name).joinToString(" · ").ifBlank { null }
    }

    /** String extras ("S.key=value") of an `intent:` URI, URL-decoded. */
    internal fun intentExtras(uri: String?): Map<String, String> {
        if (uri == null) return emptyMap()
        val start = uri.indexOf("#Intent;")
        if (start < 0) return emptyMap()
        return uri.substring(start + "#Intent;".length).split(';')
            .filter { it.startsWith("S.") && it.contains('=') }
            .associate { part ->
                val key = part.substring(2, part.indexOf('='))
                val value = part.substring(part.indexOf('=') + 1)
                key to runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            }
    }

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
