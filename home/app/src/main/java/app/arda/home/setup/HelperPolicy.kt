package app.arda.home.setup

/** Whether Arda should (re)install its Home button helper: when it's missing or older than the one bundled. */
object HelperPolicy {
    fun shouldInstall(bundledVersion: Long, installedVersion: Long?): Boolean =
        installedVersion == null || installedVersion < bundledVersion
}
