package app.arda.home.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Nuvio's profiles, from the provider Arda Player (and Nuvio Beacon) offers to launchers. */
class ProfilesRepository(private val context: Context) {

    /** From the first player that offers them. Null when one is installed but doesn't answer; empty when none is. */
    suspend fun load(): List<Profile>? = withContext(Dispatchers.IO) {
        val installed = NuvioApps.WITH_PROFILES.filter(::isInstalled)
        if (installed.isEmpty()) emptyList() else installed.firstNotNullOfOrNull { read(it).ifEmpty { null } }
    }

    /** Returns once the player has published the new profile's Continue Watching. */
    suspend fun switchTo(profile: Profile): SwitchResult = withContext(Dispatchers.IO) {
        // Unstable: if the player dies meanwhile, Android must not take the launcher down with it.
        runCatching {
            context.contentResolver.acquireUnstableContentProviderClient(uri(profile.pkg))
                ?.use { it.call("switch_profile", profile.id.toString(), null) }
        }.getOrNull().let { SwitchResult.from(it?.getString("result")) }
    }

    /** Opens the player on its own "who's watching", where a PIN is asked for. */
    fun openPicker(pkg: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
        intent.putExtra(EXTRA_SHOW_PROFILES, true)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun read(pkg: String): List<Profile> = runCatching {
        context.contentResolver.query(uri(pkg), null, null, null, null)?.use { c ->
            buildList { while (c.moveToNext()) Profile.parse(pkg, c.toMap())?.let(::add) }
        }
    }.getOrNull().orEmpty()

    private fun isInstalled(pkg: String) = runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    private fun uri(pkg: String): Uri = Uri.parse("content://$pkg.launcher/profiles")

    companion object {
        private const val EXTRA_SHOW_PROFILES = "com.nuvio.tv.extra.SHOW_PROFILES"
        private const val EXTRA_USE_ACTIVE_PROFILE = "com.nuvio.tv.extra.USE_ACTIVE_PROFILE"

        /** The profile was chosen on the home screen, so the player needn't ask again. Other apps are left alone. */
        fun Intent.inActiveProfile(pkg: String): Intent =
            if (pkg in NuvioApps.WITH_PROFILES) putExtra(EXTRA_USE_ACTIVE_PROFILE, true) else this
    }
}
