package app.arda.home.data

/** A film or series by its IMDb id, the way Stremio-style catalogs name it. */
data class TitleRef(val imdbId: String, val type: String) {
    companion object {
        const val MOVIE = "movie"
        const val SERIES = "series"
        private val IMDB_ID = Regex("^tt\\d+")

        /** From the extras Arda Player and Nuvio put in a Watch Next row; null when the title has no IMDb id. */
        fun from(contentId: String?, videoId: String?, contentType: String?): TitleRef? {
            val id = listOfNotNull(contentId, videoId).firstNotNullOfOrNull { IMDB_ID.find(it.trim())?.value } ?: return null
            val type = when (contentType?.trim()?.lowercase()) {
                "movie" -> MOVIE
                // "tt123:1:2" is season 1, episode 2.
                null, "" -> if (videoId.orEmpty().contains(':')) SERIES else MOVIE
                else -> SERIES
            }
            return TitleRef(id, type)
        }
    }
}
