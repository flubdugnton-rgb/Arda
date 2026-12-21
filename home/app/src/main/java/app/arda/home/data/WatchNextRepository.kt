package app.arda.home.data

import android.content.Context
import android.database.Cursor
import android.media.tv.TvContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads Continue Watching from the TV's Watch Next table. Needs the TV-listings permission (see SetupActivity). */
class WatchNextRepository(private val context: Context) {

    suspend fun load(): Result<List<CwItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val items = mutableListOf<CwItem>()
            context.contentResolver.query(TvContract.WatchNextPrograms.CONTENT_URI, null, null, null, null)?.use { c ->
                while (c.moveToNext()) WatchNextParser.parse(c.toMap())?.let(items::add)
            }
            WatchNextParser.order(items.distinctBy { it.pkg to it.title }, NuvioApps.PREFERRED)
        }
    }

    private fun Cursor.toMap(): Map<String, String?> = columnNames.withIndex().associate { (i, name) ->
        name to runCatching { if (isNull(i)) null else getString(i) }.getOrNull()
    }
}
