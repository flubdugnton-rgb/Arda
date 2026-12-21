package com.nuvio.tv.updater

import com.nuvio.tv.data.remote.dto.GitHubAssetDto
import org.junit.Assert.assertEquals
import org.junit.Test

class ArdaAssetFilterTest {
    private fun asset(name: String) = GitHubAssetDto(name = name, browserDownloadUrl = "https://x/$name")

    @Test
    fun `keeps only Arda Player APKs from a shared Arda release`() {
        val assets = listOf(
            asset("ArdaHome-v0.2.0.apk"),
            asset("ArdaPlayer-v0.2.0-arm64-v8a.apk"),
            asset("ArdaPlayer-v0.2.0-universal.apk"),
            asset("checksums.txt"),
        )

        assertEquals(
            listOf("ArdaPlayer-v0.2.0-arm64-v8a.apk", "ArdaPlayer-v0.2.0-universal.apk"),
            ArdaAssetFilter.playerAssets(assets).map { it.name },
        )
    }

    @Test
    fun `release with no Arda Player APK gives nothing`() {
        assertEquals(emptyList<GitHubAssetDto>(), ArdaAssetFilter.playerAssets(listOf(asset("ArdaHome-v0.2.0.apk"))))
    }
}
