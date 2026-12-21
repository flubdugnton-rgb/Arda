package app.arda.home.data

import android.app.ActivityManager
import android.content.Context
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Finds a title's trailers (YouTube video ids) in Cinemeta, Stremio's public catalog, which needs no key. */
class TrailerRepository(
    private val fetch: (String) -> String? = ::httpGet,
) {
    private val cache = ConcurrentHashMap<TitleRef, List<String>>()

    /** Best first; empty when there are none or the network failed. Only real answers are remembered. */
    suspend fun find(ref: TitleRef): List<String> = cache[ref] ?: withContext(Dispatchers.IO) {
        runCatching { fetch("https://v3-cinemeta.strem.io/meta/${ref.type}/${ref.imdbId}.json")?.let(::parse).orEmpty() }
            .onSuccess { cache[ref] = it }
            .getOrDefault(emptyList())
    }

    companion object {
        private const val MAX_TRAILERS = 3
        private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

        internal fun parse(json: String): List<String> {
            val meta = JSONObject(json).optJSONObject("meta") ?: return emptyList()
            fun ids(list: String, key: String) = meta.optJSONArray(list)
                ?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString(key) } }.orEmpty()
            return (ids("trailers", "source") + ids("trailerStreams", "ytId"))
                .filter(VIDEO_ID::matches).distinct().take(MAX_TRAILERS)
        }

        /** The body, or null when the catalog doesn't know the title (404). Throws on any other failure. */
        private fun httpGet(url: String): String? {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            try {
                return when (val code = c.responseCode) {
                    200 -> c.inputStream.bufferedReader().use { it.readText() }
                    404 -> null
                    else -> throw IOException("HTTP $code")
                }
            } finally {
                c.disconnect()
            }
        }
    }
}

/** Whether trailers play on the home screen. On unless the TV is short on memory or the person turned it off. */
class TrailerPrefs(private val context: Context) {
    private val prefs = context.getSharedPreferences("trailers", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", !context.getSystemService(ActivityManager::class.java).isLowRamDevice)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()
}
