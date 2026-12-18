package com.eyadmkv.mawja.core.model

/**
 * The update decision, kept away from the network and the installer so it can be reasoned about and
 * tested on its own.
 *
 * The rule is fail open in every direction: an update is only ever offered when a newer version is
 * known to exist, it is never offered twice in a day, and nothing here can block the app.
 */
object Update {

    /** "v0.4.0", "0.4.0" and "0.4" all mean the same thing: 0, 4, 0. */
    fun parse(version: String?): List<Int>? {
        val trimmed = version?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split('.', '-', '+')
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return if (numbers.isEmpty()) null else numbers
    }

    /** True when [latest] is a strictly newer version than [installed]. Equal is not newer. */
    fun isNewer(latest: String?, installed: String?): Boolean {
        val a = parse(latest) ?: return false
        val b = parse(installed) ?: return false
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    /**
     * @param today a day stamp such as "2026-12-18"; the same stamp as [lastPromptedOn] means the
     * user has already been asked today and is not asked again.
     */
    fun shouldPrompt(
        installed: String?,
        latest: String?,
        lastPromptedOn: String?,
        today: String,
    ): Boolean {
        if (!isNewer(latest, installed)) return false
        if (lastPromptedOn == today) return false
        return true
    }

    /** The one asset worth offering: a signed APK attached to a real release. */
    fun isInstallableAsset(name: String?): Boolean =
        name?.endsWith(".apk", ignoreCase = true) == true

    /**
     * One file attached to a release, as the API reports it.
     *
     * [digest] is the API's own "sha256:<hex>" for the bytes, which is the only figure that can
     * prove a download arrived whole; releases published before the API carried it have none.
     */
    data class Asset(
        val name: String,
        val sizeBytes: Long,
        val url: String,
        val digest: String? = null,
    )

    /**
     * The asset to install, out of everything a release carries.
     *
     * The first `.apk` was the old rule, and it was the wrong one: a release can carry anything, and
     * the app should never offer a file that is merely apk-shaped. This one is named the way this
     * app names its own build, `mawja-*.apk`, and when a release has no such file the largest `.apk`
     * is the fallback rather than whichever happened to be listed first.
     */
    fun apkToInstall(assets: List<Asset>): Asset? {
        val apks = assets.filter { isInstallableAsset(it.name) }
        if (apks.isEmpty()) return null
        val named = apks.filter { it.name.startsWith(APP_ASSET_PREFIX, ignoreCase = true) }
        return (named.ifEmpty { apks }).maxByOrNull { it.sizeBytes }
    }

    /**
     * Whether the bytes that arrived are the file the release published.
     *
     * This one fails closed, unlike every other decision here. A file that cannot be shown to be
     * whole must never reach the installer: the installer's refusal is a dead end the person can do
     * nothing with, and it looks like the app broke rather than the download. The size is compared
     * against the release's own figure, not against the download's Content-Length, because a server
     * that omits or understates that header is exactly how a short file gets through.
     */
    fun isIntact(asset: Asset?, actualSize: Long, actualSha256: String?): Boolean {
        if (asset == null) return false
        if (asset.sizeBytes <= 0L) return false
        if (actualSize != asset.sizeBytes) return false
        val expected = sha256Of(asset.digest) ?: return true
        return actualSha256?.equals(expected, ignoreCase = true) == true
    }

    /**
     * The hex part of a digest the API reports as "sha256:<hex>", or null when there is none this
     * app can check: a digest under another algorithm is not a check it knows how to make.
     */
    fun sha256Of(digest: String?): String? {
        val trimmed = digest?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(':', limit = 2)
        if (parts.size != 2) return null
        if (!parts[0].equals("sha256", ignoreCase = true)) return null
        val hex = parts[1].trim()
        if (hex.length != 64) return null
        if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return hex
    }

    /** The prefix every build of this app is published under. */
    private const val APP_ASSET_PREFIX = "mawja"
}
