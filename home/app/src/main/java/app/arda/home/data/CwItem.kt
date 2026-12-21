package app.arda.home.data

/** One Continue Watching entry, as Arda shows it. Pictures are URLs; [intentUri] reopens it in its app. */
data class CwItem(
    val pkg: String,
    val title: String,
    val subtitle: String?,
    val backdrop: String?,
    val poster: String?,
    val logo: String?,
    val progress: Float?,
    val engagedAt: Long,
    val intentUri: String?,
)
