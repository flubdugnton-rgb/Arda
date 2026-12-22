package com.nuvio.tv.ui.util

import android.content.Context
import androidx.annotation.StringRes
import com.nuvio.tv.R

/**
 * The names add-ons and shared collections give their rows ("Popular", "Top Rated", "Comedy"), in the app's language.
 * Only these whole words are translated: any other name, the person's own included, stays as it is. A part after
 * " - " ("Popular - Movies") is kept.
 */
fun localizedCatalogName(context: Context, name: String): String {
    val first = name.substringBefore(SEPARATOR)
    val res = catalogNameRes(first)
    val shown = if (res != null) context.getString(res) else localizedGenreLabel(context, first)
    return shown + name.removePrefix(first)
}

@StringRes
internal fun catalogNameRes(name: String): Int? = when (name.trim().lowercase()) {
    "popular" -> R.string.browse_sort_popular
    "top rated" -> R.string.catalog_top_rated
    "trending" -> R.string.catalog_trending
    "new" -> R.string.catalog_new
    "featured" -> R.string.catalog_featured
    "recommended" -> R.string.catalog_recommended
    "upcoming" -> R.string.catalog_upcoming
    "now playing" -> R.string.catalog_now_playing
    "movies" -> R.string.browse_mode_movies
    "series", "tv shows", "shows" -> R.string.browse_mode_shows
    else -> null
}

private const val SEPARATOR = " - "
