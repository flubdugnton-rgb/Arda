package com.nuvio.tv.ui.newlook.home

/**
 * Official art by IMDb id, from the public image host Cinemeta's own catalogs point to. For titles whose saved entry
 * came without a logo or a picture, or whose picture no longer loads.
 */
internal object TitleArt {
    private const val HOST = "https://images.metahub.space"
    private val Imdb = Regex("^tt\\d+")

    fun logo(contentId: String?): String? = imdb(contentId)?.let { "$HOST/logo/medium/$it/img" }
    fun backdrop(contentId: String?): String? = imdb(contentId)?.let { "$HOST/background/medium/$it/img" }

    /** The IMDb id a content or episode id ("tt0944947:1:2") starts with. */
    private fun imdb(contentId: String?): String? = contentId?.let { Imdb.find(it)?.value }
}
