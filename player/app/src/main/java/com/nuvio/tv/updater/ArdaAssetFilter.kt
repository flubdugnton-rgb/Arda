package com.nuvio.tv.updater

import com.nuvio.tv.data.remote.dto.GitHubAssetDto

/** Arda releases carry the launcher and the player side by side: the player's updater must only pick its own APKs. */
object ArdaAssetFilter {
    private const val PREFIX = "ArdaPlayer-"

    fun playerAssets(assets: List<GitHubAssetDto>): List<GitHubAssetDto> =
        assets.filter { it.name.startsWith(PREFIX, ignoreCase = true) && it.name.endsWith(".apk", ignoreCase = true) }
}
