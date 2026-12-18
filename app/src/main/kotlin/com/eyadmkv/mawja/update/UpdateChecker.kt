package com.eyadmkv.mawja.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.eyadmkv.mawja.core.model.Update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipFile

/** What the app should do about an update, if anything. */
sealed interface UpdateResult {
    data object None : UpdateResult

    /** [asset] is the release's own file, with the size and digest the API reported for it. */
    data class Available(val version: String, val asset: Update.Asset) : UpdateResult
}

/** How the install ended, so the prompt can say something instead of closing on silence. */
sealed interface UpdateInstall {
    /** The system installer was handed a verified APK; it may still be cancelled there. */
    data object HandedToInstaller : UpdateInstall

    /** Android has not been told this app may install packages yet, so the installer would refuse. */
    data object NeedsPermission : UpdateInstall

    /**
     * What arrived was not the file the release published: short, or damaged in transit. It is
     * deleted rather than handed over, and trying again is the whole fix.
     */
    data object Corrupt : UpdateInstall

    /** The download failed, or what arrived was a whole file that is not this app. */
    data object Failed : UpdateInstall
}

/**
 * Looks for a newer release and, if one is there, offers it.
 *
 * The offering fails open, the handing over fails closed. Offline, a 404, a rate limit, a release
 * with no APK, an APK whose package or signing certificate is not this app's, and an install the
 * user cancels all end in no prompt or no install, never in an error the user has to deal with. But
 * nothing reaches the installer until its bytes match the release's own size and digest: a damaged
 * download is the one failure the person cannot act on at the installer, so it is caught here and
 * said in words. Only a real release APK is ever offered: a CI artifact URL is not installable by
 * design.
 */
class UpdateChecker(private val context: Context) {

    suspend fun check(installedVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        val release = fetchLatestRelease() ?: return@withContext UpdateResult.None
        if (release.draft || release.prerelease) return@withContext UpdateResult.None
        if (!Update.isNewer(release.tag, installedVersion)) return@withContext UpdateResult.None
        val asset = release.asset ?: return@withContext UpdateResult.None
        UpdateResult.Available(version = release.tag.removePrefix("v"), asset = asset)
    }

    /**
     * Downloads, verifies and hands the APK to the installer.
     *
     * [onProgress] is called with a fraction of the download as it arrives, on this thread, at most
     * once per percent: a 7 MB APK over mobile data is several seconds in which the app would
     * otherwise look like it had ignored the tap. Two checks stand between the bytes and the
     * installer: the file has to be the one the release published, byte for byte, and it has to be
     * this app, signed with the same certificate, because an APK signed by somebody else cannot
     * replace it.
     */
    suspend fun downloadAndInstall(
        asset: Update.Asset,
        onProgress: (Float) -> Unit = {},
    ): UpdateInstall = withContext(Dispatchers.IO) {
        // Android 8 and up will not start an install from an app the person has not allowed, and
        // the installer's own refusal is a dead end without that setting, so it is asked for first.
        if (!canInstall()) return@withContext UpdateInstall.NeedsPermission
        val file = runCatching { download(asset, onProgress) }.getOrNull()
            ?: return@withContext UpdateInstall.Failed
        // The file is checked against the release's own figures before the installer is told about
        // it at all. A short or damaged file used to be handed over, and the installer answered with
        // a signature failure the person could do nothing with; a download is not an update until
        // it is the file the release published.
        val intact = runCatching {
            Update.isIntact(asset, actualSize = file.length(), actualSha256 = sha256(file)) &&
                (Update.sha256Of(asset.digest) != null || zipIsIntact(file))
        }.getOrDefault(false)
        if (!intact) {
            file.delete()
            return@withContext UpdateInstall.Corrupt
        }
        if (!isOurApk(file)) {
            file.delete()
            return@withContext UpdateInstall.Failed
        }
        // Handed over, not installed: the system's installer owns the rest, and it may still be
        // cancelled or refused, so nothing here may claim the update finished.
        if (runCatching { install(file) }.getOrDefault(false)) {
            UpdateInstall.HandedToInstaller
        } else {
            UpdateInstall.Failed
        }
    }

    /** Whether this app may install packages at all. */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** The screen where that is allowed, opened on this app rather than on the list of every app. */
    fun requestInstallPermission(): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    private fun fetchLatestRelease(): Release? = runCatching {
        val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val assets = json.optJSONArray("assets")
            val candidates = buildList {
                if (assets != null) {
                    for (index in 0 until assets.length()) {
                        val asset = assets.optJSONObject(index) ?: continue
                        val url = asset.optString("browser_download_url")
                        if (url.isBlank()) continue
                        add(
                            Update.Asset(
                                name = asset.optString("name"),
                                sizeBytes = asset.optLong("size"),
                                url = url,
                                digest = asset.optString("digest").takeIf { it.isNotBlank() },
                            ),
                        )
                    }
                }
            }
            Release(
                tag = json.optString("tag_name"),
                draft = json.optBoolean("draft"),
                prerelease = json.optBoolean("prerelease"),
                asset = Update.apkToInstall(candidates),
            )
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun download(asset: Update.Asset, onProgress: (Float) -> Unit): File? {
        val target = File(context.cacheDir, UPDATE_FILE)
        // An APK left behind by an earlier attempt is deleted first: a download that failed half
        // way would otherwise sit there looking like the update, and the next check could offer it.
        if (target.exists() && !target.delete()) return null
        val connection = URL(asset.url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            if (connection.responseCode != 200) return null
            // The release's own size when the server does not send one: a chunked answer would
            // otherwise sit at nothing and then jump to done.
            val total = connection.contentLengthLong.takeIf { it > 0L } ?: asset.sizeBytes
            var written = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0L) {
                            val percent = ((written * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                    output.flush()
                }
            }
            // Nothing at all arrived: that is a failed download, not a damaged one. A file that is
            // merely short is returned and judged against the release's own size, which is the only
            // figure that says what the file should have been.
            if (written == 0L) {
                target.delete()
                return null
            }
            return target
        } finally {
            connection.disconnect()
        }
    }

    /** The downloaded file must be this app: same package name and the same signing certificate. */
    private fun isOurApk(file: File): Boolean {
        val packageManager = context.packageManager
        val archive = packageManager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ) ?: return false
        if (archive.packageName != context.packageName) return false
        val candidate = archive.signingInfo?.apkContentsSigners?.map { it.toByteArray().digest() }.orEmpty()
        val installed = packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ).signingInfo?.apkContentsSigners?.map { it.toByteArray().digest() }.orEmpty()
        return candidate.isNotEmpty() && candidate == installed
    }

    /** The digest of the bytes on disk, in the same ASCII hex the release API reports. */
    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        // Locale.US on purpose: a formatter on an Arabic phone writes other digits, and the digest
        // would then never match the one the release published.
        return digest.digest().joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    /**
     * Whether the archive's own checksums agree with its contents.
     *
     * Only used when the release carries no digest: it reads every entry, so a file damaged in the
     * middle of its data fails even though its length is right. It cannot prove the file is this
     * app's, which is what [isOurApk] is for, and it is not a substitute for the release's digest.
     */
    private fun zipIsIntact(file: File): Boolean = runCatching {
        ZipFile(file).use { zip ->
            val buffer = ByteArray(BUFFER_BYTES)
            for (entry in zip.entries()) {
                if (entry.isDirectory) continue
                zip.getInputStream(entry).use { input ->
                    while (input.read(buffer) >= 0) {
                        // Reading is the check: the stream raises when the entry's CRC disagrees.
                    }
                }
            }
        }
        true
    }.getOrDefault(false)

    private fun install(file: File): Boolean {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun ByteArray.digest(): String =
        MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }

    private data class Release(
        val tag: String,
        val draft: Boolean,
        val prerelease: Boolean,
        val asset: Update.Asset?,
    )

    companion object {
        private const val LATEST_RELEASE = "https://api.github.com/repos/eyadmkv/radio/releases/latest"
        private const val UPDATE_FILE = "update.apk"
        private const val BUFFER_BYTES = 8 * 1024
        private const val USER_AGENT = "Mawja-Update"
        private const val TIMEOUT_MS = 8_000

        /** "2026-12-18": the day stamp that keeps a declined prompt quiet until tomorrow. */
        fun today(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDate.now().toString()
        } else {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        }
    }
}
