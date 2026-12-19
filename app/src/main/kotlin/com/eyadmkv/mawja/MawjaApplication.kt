package com.eyadmkv.mawja

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.eyadmkv.mawja.core.model.BroadcastStations
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.playback.CarLibrary
import com.eyadmkv.mawja.core.playback.CarLibrarySource
import com.eyadmkv.mawja.core.playback.LiveRendition
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first

@HiltAndroidApp
class MawjaApplication : Application(), SingletonImageLoader.Factory {

    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        // The car may start the service before any screen exists, so the tree's source is filled in
        // here rather than from a screen: stations from the cache the app already keeps, favourites
        // from the same table the Favourites screen reads.
        CarLibrary.source = object : CarLibrarySource {
            override suspend fun stations(): List<Station> {
                val country = graph.countryStore.countryCode.first()
                return graph.stationRepository.cachedTopInCountry(country)
            }

            override suspend fun favorites(): List<Station> = graph.stationRepository.favorites()

            // The car gets a station's id and nothing else, and a broadcaster's row holds the
            // broadcaster's page rather than audio, so the audio is resolved when the car asks.
            override suspend fun rendition(mediaId: String): LiveRendition? {
                val videoId = BroadcastStations.videoId(mediaId) ?: return null
                val stream = runCatching { graph.broadcast.resolve(videoId) }.getOrNull() ?: return null
                return LiveRendition(url = stream.url, artworkUrl = stream.artworkUrl)
            }
        }
    }

    /** Station artwork comes from the directory over the network, so Coil needs a fetcher. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}
