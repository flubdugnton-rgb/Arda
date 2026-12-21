package app.arda.home.data

import android.database.Cursor

/** The current row as text, column by column; null where empty or unreadable. */
internal fun Cursor.toMap(): Map<String, String?> = columnNames.withIndex().associate { (i, name) ->
    name to runCatching { if (isNull(i)) null else getString(i) }.getOrNull()
}
