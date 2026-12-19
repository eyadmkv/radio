package com.eyadmkv.mawja.core.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Station
import java.io.ByteArrayOutputStream

/**
 * A station as the player sees it.
 *
 * This metadata is the single source for the media notification, the lock screen and Now Playing:
 * the notification draws the title and the artwork from here, so it cannot disagree with the app.
 *
 * The artwork is the station's own logo when the directory has one. When it does not, the wave mark
 * is drawn into a bitmap here, because a notification cannot load a Compose vector: the provider
 * needs bytes or a URI it can fetch, not a composable.
 */
fun Station.toMediaItem(context: Context? = null, mimeType: String? = null): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setArtist(artistLine())
        .setIsBrowsable(false)
        .setIsPlayable(true)

    val logo = logoUrl
    if (!logo.isNullOrBlank()) {
        metadata.setArtworkUri(android.net.Uri.parse(logo))
    } else if (context != null) {
        waveMarkArtwork(context)?.let { metadata.setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
    }

    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        // A station's URL usually says what it is, but not always: the broadcast's HLS rendition is
        // named in a way the player should not have to guess from, so the caller can say it.
        .apply { if (mimeType != null) setMimeType(mimeType) }
        .setMediaMetadata(metadata.build())
        .build()
}

/**
 * What the player is handed for one of the broadcaster's stations.
 *
 * The station table holds the broadcaster's own page, because the rendition's URL is signed and
 * expires within hours and nothing may keep a copy of it. The player needs the rendition that was
 * resolved a moment ago, and it needs to be told what that URL is. Keeping the two apart here is
 * what stops the page URL being handed to the player as if it were a stream: the page is a web
 * page, the rendition is HLS, and the player fails on the difference.
 */
data class BroadcastPlayback(
    val url: String,
    val mimeType: String,
    /** The broadcaster's frame for the live video, or the station's own mark when it has none. */
    val artworkUrl: String?,
)

/** The rendition a broadcaster's station resolved to, ready for the player. */
fun Station.broadcastPlayback(renditionUrl: String, artworkUrl: String?): BroadcastPlayback =
    BroadcastPlayback(
        url = renditionUrl,
        mimeType = MimeTypes.APPLICATION_M3U8,
        artworkUrl = artworkUrl ?: logoUrl,
    )

/**
 * A broadcaster's station as the player sees it: the rendition, not the page it was resolved from.
 *
 * This is the only way a broadcaster's station may be turned into something playable. The station
 * the table keeps is not playable on its own, so a `toMediaItem()` call on it would hand the
 * player the broadcaster's web page.
 */
fun Station.toBroadcastMediaItem(context: Context? = null, playback: BroadcastPlayback): MediaItem =
    copy(streamUrl = playback.url, logoUrl = playback.artworkUrl)
        .toMediaItem(context, playback.mimeType)

/** What sits under the station name on the lock screen: the city if there is one, else the country. */
private fun Station.artistLine(): String =
    city ?: Countries.nameOf(countryCode)

/** The fallback mark as PNG bytes, drawn from the same vector the app uses. */
private fun waveMarkArtwork(context: Context, size: Int = 512): ByteArray? = runCatching {
    val drawable = context.getDrawable(R.drawable.ic_wave_mark) ?: return null
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFFE5E1EC.toInt())
    val inset = (size * 0.22f).toInt()
    drawable.setBounds(inset, inset, size - inset, size - inset)
    drawable.setTint(0xFF47464F.toInt())
    drawable.draw(canvas)
    ByteArrayOutputStream().use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.toByteArray()
    }
}.getOrNull()
