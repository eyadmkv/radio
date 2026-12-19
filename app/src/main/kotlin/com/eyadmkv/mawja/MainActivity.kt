package com.eyadmkv.mawja

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eyadmkv.mawja.core.data.DownloadOutcome
import com.eyadmkv.mawja.core.data.DownloadPolicy
import com.eyadmkv.mawja.core.data.RestoreOutcome
import com.eyadmkv.mawja.core.model.BroadcastStations
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.model.ThemeMode
import com.eyadmkv.mawja.core.model.Update as UpdatePolicy
import com.eyadmkv.mawja.core.playback.PlaybackService
import com.eyadmkv.mawja.core.playback.WaveformBus
import com.eyadmkv.mawja.core.playback.broadcastPlayback
import com.eyadmkv.mawja.core.playback.toBroadcastMediaItem
import com.eyadmkv.mawja.core.playback.toMediaItem
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.podcast.TranscriptResult
import com.eyadmkv.mawja.core.ui.R as UiR
import com.eyadmkv.mawja.core.ui.component.MawjaNavItem
import com.eyadmkv.mawja.core.ui.component.MawjaNavigationBar
import com.eyadmkv.mawja.core.ui.theme.MawjaTheme
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced
import com.eyadmkv.mawja.feature.explore.ExploreScreen
import com.eyadmkv.mawja.feature.explore.ExploreViewModel
import com.eyadmkv.mawja.feature.favorites.FavoritesScreen
import com.eyadmkv.mawja.feature.home.HomeScreen
import com.eyadmkv.mawja.feature.home.HomeViewModel
import com.eyadmkv.mawja.feature.player.MawjaPlayerBar
import com.eyadmkv.mawja.feature.player.NowPlayingScreen
import com.eyadmkv.mawja.feature.player.PlayerBarState
import com.eyadmkv.mawja.feature.player.SleepTimerSheet
import com.eyadmkv.mawja.feature.podcasts.DownloadsScreen
import com.eyadmkv.mawja.feature.podcasts.DownloadsViewModel
import com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState
import com.eyadmkv.mawja.feature.podcasts.EpisodePlayerScreen
import com.eyadmkv.mawja.feature.podcasts.EpisodePosition
import com.eyadmkv.mawja.feature.podcasts.PodcastsScreen
import com.eyadmkv.mawja.feature.podcasts.PodcastsViewModel
import com.eyadmkv.mawja.feature.podcasts.R as PodcastsR
import com.eyadmkv.mawja.feature.podcasts.ShowScreen
import com.eyadmkv.mawja.feature.podcasts.ShowViewModel
import com.eyadmkv.mawja.feature.podcasts.TranscriptUi
import com.eyadmkv.mawja.feature.search.SearchScreen
import com.eyadmkv.mawja.feature.search.SearchViewModel
import com.eyadmkv.mawja.feature.settings.CustomStationsScreen
import com.eyadmkv.mawja.feature.settings.CustomStationsViewModel
import com.eyadmkv.mawja.feature.settings.R as SettingsR
import com.eyadmkv.mawja.feature.settings.SettingsScreen
import com.eyadmkv.mawja.update.UpdateChecker
import com.eyadmkv.mawja.update.UpdateInstall
import com.eyadmkv.mawja.update.UpdateResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /** The station id from a link, cold or warm; the app clears it once it has acted on it. */
    private val incomingLink = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingLink.value = DeepLink.stationId(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity (rotation, process death) still holds the intent it first started
        // with, so reading its link again would replay a link the app already acted on.
        if (savedInstanceState == null) incomingLink.value = DeepLink.stationId(intent)
        enableEdgeToEdge()
        val graph = (application as MawjaApplication).graph
        setContent {
            CompositionLocalProvider(LocalAppLifecycle provides this@MainActivity.lifecycle) {
                // The phone's setting decides unless the user chose otherwise in Settings.
                val themeModeFlow = remember { graph.themeStore.themeMode }
                val themeMode by themeModeFlow.collectWhileStarted(initial = ThemeMode.System)
                val dark = when (themeMode) {
                    ThemeMode.System -> isSystemInDarkTheme()
                    ThemeMode.Light -> false
                    ThemeMode.Dark, ThemeMode.Amoled -> true
                }
                MawjaTheme(darkTheme = dark, amoled = themeMode == ThemeMode.Amoled) {
                    // Arabic only: the layout direction is the app's, not the device's.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        MawjaApp(graph, incomingLink, themeMode)
                    }
                }
            }
        }
    }
}

private enum class Screen {
    Home, Explore, Favorites, Podcasts, PodcastShow, EpisodePlayer, Downloads, Search, Settings,
    CustomStations, NowPlaying,
}

/**
 * The tab roots, in the order the bar shows them. The bar appears on these screens and only these:
 * search, settings and now playing are pushed over a tab rather than living inside the bar.
 */
private val TAB_SCREENS = listOf(Screen.Home, Screen.Explore, Screen.Favorites, Screen.Podcasts)

/**
 * The screens the bar is drawn on. A show page is pushed over the podcasts tab but keeps the bar,
 * because the show is still inside the podcasts tab rather than a place of its own.
 */
private val BAR_SCREENS = TAB_SCREENS + Screen.PodcastShow + Screen.EpisodePlayer + Screen.Downloads

/** M3's short navigation bar is 64dp tall, before the system navigation inset it adds itself. */
private val NAV_BAR_HEIGHT = 64.dp

/**
 * How many screens sit under this one: 0 for a tab root, 1 for a screen pushed over a tab, 2 for one
 * pushed over that. Every screen has exactly one parent, so this is the depth of the back stack, and
 * comparing it is what tells a push from a pop.
 */
private val Screen.depth: Int
    get() = when (this) {
        Screen.Home, Screen.Explore, Screen.Favorites, Screen.Podcasts -> 0
        Screen.PodcastShow, Screen.Downloads, Screen.Search, Screen.Settings, Screen.NowPlaying -> 1
        Screen.EpisodePlayer, Screen.CustomStations -> 2
    }

/** Tabs are siblings: moving between two of them is neither a push nor a pop. */
private fun isTabSwitch(from: Screen, to: Screen) = from != to && from in TAB_SCREENS && to in TAB_SCREENS

/**
 * Where the stack's direction becomes motion. A push and its pop are exact inverses: the screen that
 * leaves on a push is the one that arrives on the pop, from the side it left to, and both screens
 * move for the same duration. Tabs cross-fade in place. Nothing runs longer than [TRANSITION_MS].
 */
private fun screenTransition(from: Screen, to: Screen, motionReduced: Boolean): ContentTransform = when {
    // Movement becomes an instant change when the phone has animations off.
    motionReduced -> fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
    isTabSwitch(from, to) -> fadeIn(tween(TRANSITION_MS)).togetherWith(fadeOut(tween(TRANSITION_MS)))
    to.depth < from.depth ->
        (fadeIn(tween(TRANSITION_MS)) + slideInVertically(tween(TRANSITION_MS)) { -it / TRAVEL_DIVISOR })
            .togetherWith(
                fadeOut(tween(TRANSITION_MS)) + slideOutVertically(tween(TRANSITION_MS)) { it / TRAVEL_DIVISOR },
            )
    else ->
        (fadeIn(tween(TRANSITION_MS)) + slideInVertically(tween(TRANSITION_MS)) { it / TRAVEL_DIVISOR })
            .togetherWith(
                fadeOut(tween(TRANSITION_MS)) + slideOutVertically(tween(TRANSITION_MS)) { -it / TRAVEL_DIVISOR },
            )
}

/**
 * Where the user is and the tab under it, so back returns where they came from. Both are saved, so a
 * rotation keeps them. What a pushed screen shows (a show, an episode, the station) is held in memory
 * and is gone after a recreation, so those screens come back as the tab they were pushed over.
 */
@Stable
private class Navigator(initialScreen: Screen = Screen.Home, initialTab: Screen = Screen.Home) {
    var screen by mutableStateOf(initialScreen)
        private set
    var tab by mutableStateOf(initialTab)
        private set

    fun go(next: Screen) {
        screen = next
    }

    fun selectTab(next: Screen) {
        tab = next
        screen = next
    }

    fun back() {
        screen = tab
    }

    companion object {
        val Saver = listSaver<Navigator, String>(
            save = { listOf(it.screen.name, it.tab.name) },
            restore = { saved ->
                val tab = enumValues<Screen>().firstOrNull { it.name == saved[1] } ?: Screen.Home
                val screen = enumValues<Screen>().firstOrNull { it.name == saved[0] } ?: tab
                val restorable = when (screen) {
                    Screen.PodcastShow, Screen.EpisodePlayer, Screen.NowPlaying -> tab
                    else -> screen
                }
                Navigator(restorable, tab)
            },
        )
    }
}

/**
 * The sleep timer: the minute the dial is showing, when it ends, and what is left of it. The minute,
 * the end time and the sheet are saved; what is left is worked out again from the end time.
 */
@Stable
private class SleepTimer(
    initialMinutes: Int = DEFAULT_SLEEP_MINUTES,
    initialEndsAt: Long? = null,
    initialSheetVisible: Boolean = false,
) {
    var minutes by mutableIntStateOf(initialMinutes)
    var endsAt by mutableStateOf(initialEndsAt)
    var remainingMs by mutableLongStateOf(0L)
    var sheetVisible by mutableStateOf(initialSheetVisible)

    /** The text for what is left. It changes once a second, not on every tick that measures it. */
    val label: String? by derivedStateOf { if (remainingMs > 0L) formatRemaining(remainingMs) else null }

    fun start() {
        endsAt = System.currentTimeMillis() + minutes * 60_000L
        sheetVisible = false
    }

    fun stop() {
        endsAt = null
        sheetVisible = false
    }

    companion object {
        val Saver = listSaver<SleepTimer, Any>(
            save = { listOf(it.minutes, it.endsAt ?: NO_SLEEP_END, it.sheetVisible) },
            restore = {
                SleepTimer(
                    initialMinutes = it[0] as Int,
                    initialEndsAt = (it[1] as Long).takeIf { ends -> ends != NO_SLEEP_END },
                    initialSheetVisible = it[2] as Boolean,
                )
            },
        )
    }
}

/**
 * The episode being played, its show and that show's episodes, so the player can say which episode
 * of how many and walk to the next one. A station has none of this. Downloads started from the
 * player are kept here, by episode, so leaving the screen does not forget them.
 */
@Stable
private class EpisodeSession {
    var episode by mutableStateOf<PodcastEpisode?>(null)
    var show by mutableStateOf<PodcastShow?>(null)
    var episodes by mutableStateOf<List<PodcastEpisode>>(emptyList())
    var speed by mutableFloatStateOf(1f)
    var transcript by mutableStateOf<TranscriptUi>(TranscriptUi.Loading)
    val downloads = mutableStateMapOf<String, EpisodeDownloadState>()
    val downloadJobs = HashMap<String, Job>()

    fun open(episode: PodcastEpisode, show: PodcastShow, episodes: List<PodcastEpisode>) {
        this.episode = episode
        this.show = show
        this.episodes = episodes
    }
}

/** The lifecycle the app's collectors follow: the activity's own. */
private val LocalAppLifecycle = staticCompositionLocalOf<Lifecycle> { error("No lifecycle provided") }

/**
 * The app's transitions (M3): the artwork is one shared element across the playing card, the
 * persistent bar and Now Playing, so the same picture travels instead of two pictures fading.
 * Exactly one of the card and the bar holds the key at a time, decided by the scroll position, so
 * there is never a second candidate for the same element.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MawjaApp(
    graph: AppGraph,
    incomingLink: MutableState<String?>,
    themeMode: ThemeMode,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = graph.stationRepository
    // The market is chosen, never derived from the phone's locale. Egypt on first run.
    val countryCode = remember { graph.countryStore.countryCode }
    // Rows or tiles: a preference, remembered, and shared by Home and Search.
    val layoutMode = remember { graph.layoutStore.layoutMode }
    val layout by layoutMode.collectWhileStarted(initial = LayoutMode.List)
    // Downloads stay on wifi unless this says otherwise, and it is off by default.
    val overMobileData = remember { graph.downloadsStore.overMobileData }
    val downloadsOverMobileData by overMobileData.collectWhileStarted(initial = false)
    val toggleLayout: () -> Unit = {
        scope.launch {
            graph.layoutStore.setLayoutMode(
                if (layout == LayoutMode.Grid) LayoutMode.List else LayoutMode.Grid,
            )
        }
    }
    val selectCountry: (String) -> Unit = { code ->
        scope.launch { graph.countryStore.setCountry(code) }
    }

    // The tab under whatever is pushed on top of it, so back returns where the user came from.
    val nav = rememberSaveable(saver = Navigator.Saver) { Navigator() }
    val sleep = rememberSaveable(saver = SleepTimer.Saver) { SleepTimer() }
    val session = remember { EpisodeSession() }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var favoriteStations by remember { mutableStateOf<List<Station>>(emptyList()) }
    // How many stations were typed in by hand, for the settings row's count.
    var customStationCount by remember { mutableIntStateOf(0) }
    // The backup rows in settings: one message under the screen, and the two file pickers.
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = graph.backupService.export()
            val written = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(text.toByteArray())
                } ?: error("no stream")
            }.isSuccess
            backupMessage = context.getString(
                if (written) SettingsR.string.settings_backup_done else SettingsR.string.settings_backup_failed,
            )
        }
    }
    val importBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            if (text == null) {
                backupMessage = context.getString(SettingsR.string.settings_backup_read_failed)
                return@launch
            }
            backupMessage = when (val outcome = graph.backupService.restore(text)) {
                is RestoreOutcome.Refused -> context.getString(SettingsR.string.settings_backup_refused)
                is RestoreOutcome.Restored ->
                    context.getString(
                        SettingsR.string.settings_backup_restored,
                        outcome.report.favorites,
                        outcome.report.subscriptions,
                    )
            }
            favorites = repository.favoriteIds()
            favoriteStations = repository.favorites()
            customStationCount = graph.stationRepository.customStations().size
        }
    }
    var nowPlaying by remember { mutableStateOf<Station?>(null) }
    var playerState by remember { mutableStateOf(PlayerBarState()) }
    // The broadcaster's station whose stream could not be reached, if one just failed.
    var broadcastFailure by remember { mutableStateOf<Station?>(null) }
    // Home's scroll writes the collapse every frame. Nothing here reads it: the bar reads it for its
    // own fade-in, and the app only keeps the one fact it needs, who owns the shared artwork.
    val heroCollapse = remember { mutableFloatStateOf(0f) }
    val barOwnsArt = remember { mutableStateOf(false) }
    // Movement becomes an instant change when the phone has animations off.
    val motionReduced = rememberMotionReduced()

    val controller = rememberPlaybackController()
    SleepTimerEffect(sleep, controller)
    TranscriptEffect(session, graph)

    val screen = nav.screen
    val hasPlayerBar by remember { derivedStateOf { playerState.station != null } }
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabHome = stringResource(R.string.tab_home)
    val tabExplore = stringResource(R.string.tab_explore)
    val tabFavorites = stringResource(R.string.tab_favorites)
    val tabPodcasts = stringResource(R.string.tab_podcasts)
    val navItems = remember(tabHome, tabExplore, tabFavorites, tabPodcasts) {
        listOf(
            MawjaNavItem(tabHome, UiR.drawable.ic_home),
            MawjaNavItem(tabExplore, UiR.drawable.ic_search_radio),
            MawjaNavItem(tabFavorites, UiR.drawable.ic_favorite),
            MawjaNavItem(tabPodcasts, UiR.drawable.ic_mic),
        )
    }

    // A pushed screen goes back to its tab. A tab root has no handler, so the system leaves the app.
    BackHandler(enabled = screen != nav.tab) { nav.back() }

    // The show whose page is open, if any. It is pushed over the podcasts tab.
    var openShow by remember { mutableStateOf<PodcastShow?>(null) }
    val currentCountry by countryCode.collectWhileStarted(initial = Countries.default.code)

    LaunchedEffect(Unit) {
        // The broadcaster's stations are rows like any other, so they are in the table before a
        // favourite or the bar tries to read one back by id.
        graph.stationRepository.installBroadcastStations()
        favorites = repository.favoriteIds()
        favoriteStations = repository.favorites()
        customStationCount = graph.stationRepository.customStations().size
    }

    DisposableEffect(controller) {
        val active = controller ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playerState = playerState.copy(playing = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                playerState = playerState.copy(buffering = playbackState == Player.STATE_BUFFERING)
            }

            // A stream that fails must stop looking like it is playing: the bar and the play
            // control are the only place the user can see what the player actually thinks. When
            // it is one of the broadcaster's stations, it must also say so: the station stays in
            // the list, and the dialog offers a fresh resolve or the broadcaster's own page.
            override fun onPlayerError(error: PlaybackException) {
                // The bar can already name a station the player has not been given yet, while a
                // broadcast resolves; the error belongs to whatever the player actually holds.
                val failed = playerState.station
                val inPlayer = active.currentMediaItem?.mediaId
                val broadcastFailed = failed != null &&
                    inPlayer == failed.id &&
                    BroadcastStations.isBroadcast(failed.id)
                if (broadcastFailed) {
                    // A broadcaster's stream URL is signed and expires, so replaying the same one
                    // can only fail again: the item is dropped, and tapping the station again
                    // resolves a fresh URL instead of retrying a dead one.
                    playerState = PlayerBarState()
                    active.stop()
                    broadcastFailure = failed
                } else {
                    playerState = playerState.copy(playing = false, buffering = false)
                }
            }
        }
        active.addListener(listener)
        onDispose { active.removeListener(listener) }
    }

    // The update prompt: dismissible, at most once a day, and it never blocks the app.
    UpdatePrompt(graph)

    // Asked the first time something is playing, not at launch: the notification is only worth
    // anything once there is something to control, and a refusal changes nothing about playback.
    RequestNotificationPermission(shouldAsk = hasPlayerBar)

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(repository, countryCode, selectCountry),
    )
    val homeState by homeViewModel.state.collectWhileStarted()

    val play: (Station) -> Unit = { station ->
        // Tapping the station that is already playing, or still buffering, opens it rather than
        // restarting the stream under the user's finger.
        if (station.id == nowPlaying?.id && playerState.station != null) {
            nav.go(Screen.NowPlaying)
        } else {
            nowPlaying = station
            playerState = PlayerBarState(station = station, playing = true, buffering = true)
            val videoId = BroadcastStations.videoId(station.id)
            if (videoId == null) {
                controller?.let { active ->
                    active.setMediaItem(station.toMediaItem(context))
                    active.prepare()
                    active.play()
                }
                scope.launch { repository.reportPlay(station) }
            } else {
                // One of the broadcaster's stations has no stream of its own: it is resolved now,
                // because the URL that comes back is signed and expires and no stored copy of it
                // could be played later. Everything else about it is an ordinary station.
                scope.launch {
                    val stream = runCatching { graph.broadcast.resolve(videoId) }.getOrNull()
                    // Resolving takes a moment, and the listener may have picked something else in
                    // it: only the selection that is still current may reach the player or the
                    // dialog, or an older station would start playing under the newer one's name.
                    if (nowPlaying?.id != station.id) return@launch
                    if (stream == null) {
                        playerState = PlayerBarState()
                        broadcastFailure = station
                    } else {
                        controller?.let { active ->
                            // The station the table keeps carries the broadcaster's page, not the
                            // audio: what the player is handed is the rendition resolved here.
                            active.setMediaItem(
                                station.toBroadcastMediaItem(
                                    context,
                                    station.broadcastPlayback(stream.url, stream.artworkUrl),
                                ),
                            )
                            active.prepare()
                            active.play()
                        }
                    }
                }
            }
        }
    }

    // An episode plays from the phone when it has been downloaded and from the network when it has
    // not. The player is built around a URL, so the local file is handed to it as the URL rather
    // than teaching the player a second way to open media.
    suspend fun playEpisode(episode: PodcastEpisode, show: PodcastShow) {
        val local = graph.episodeDownloads.fileFor(episode.id)
        play(episode.asStation(show, localPath = local?.absolutePath))
    }

    // A link opens the station it names, from the cache when it can and from the directory when it
    // cannot. Nothing is shown until the station is in hand, so a dead link does not open a screen.
    val linkId by incomingLink
    val latestPlay by rememberUpdatedState(play)
    LaunchedEffect(linkId, controller) {
        val id = linkId ?: return@LaunchedEffect
        // Playing goes through the controller, and a cold link can arrive before it has connected.
        // The link waits for it rather than opening a station that never starts.
        if (controller == null) return@LaunchedEffect
        incomingLink.value = null
        repository.stationById(id)?.let { station ->
            latestPlay(station)
            nav.go(Screen.NowPlaying)
        }
    }

    val togglePlay: () -> Unit = {
        controller?.let { active ->
            if (active.isPlaying) {
                active.pause()
                // A manual pause during the sleep fade must not leave the player quiet later.
                if (sleep.remainingMs > 0L) active.volume = 1f
            } else {
                active.play()
            }
        }
    }

    val toggleFavorite: (Station, Boolean) -> Unit = { station, saved ->
        favorites = if (saved) favorites + station.id else favorites - station.id
        scope.launch {
            repository.setFavorite(station.id, saved)
            favoriteStations = repository.favorites()
        }
    }

    val share: (Station) -> Unit = { station ->
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_station, station.name, DeepLink.linkFor(station.id)),
            )
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        SharedTransitionLayout {
            val screens = updateTransition(screen, label = "screen")
            // Tabs cross-fade in place, so the artwork does not travel between them.
            val artBounds = BoundsTransform { _, _ ->
                if (motionReduced || isTabSwitch(screens.currentState, screens.targetState)) {
                    snap()
                } else {
                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                }
            }
            screens.AnimatedContent(
                transitionSpec = { screenTransition(initialState, targetState, motionReduced) },
            ) { target ->
                val sharedArt = Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = PLAYING_ART_KEY),
                    animatedVisibilityScope = this,
                    boundsTransform = artBounds,
                )
                // The card owns the artwork until it has scrolled away; then the bar does.
                val barOwns = barOwnsArt.value
                val cardArt = if (!barOwns) sharedArt else Modifier
                val barArt = if (barOwns) sharedArt else Modifier

                // A show's artwork is one picture at two sizes: 56dp in the list and 120dp on the
                // show page. The page grows out of the card the finger touched, so the eye follows
                // the show rather than cutting to a new screen.
                val showArt = Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = SHOW_ART_KEY),
                    animatedVisibilityScope = this,
                    boundsTransform = artBounds,
                )

                // Each page answers for its own bar: a page that is leaving keeps the bar and the
                // room for it until it has gone, instead of losing both the moment navigation starts.
                val showBar = target in BAR_SCREENS
                // Room for the bar where it shows, so the last row of a list is never trapped under it.
                // Room for the tab bar, and for the floating player bar when one is showing.
                val bottomBarHeight = (if (showBar) NAV_BAR_HEIGHT + navigationInset else 0.dp) +
                    (if (hasPlayerBar) PLAYER_BAR_HEIGHT else 0.dp)

                Box(modifier = Modifier.fillMaxSize()) {
                    when (target) {
                        Screen.Home -> WaveformBus.levels.Observed { levels ->
                            HomeScreen(
                                state = homeState,
                                favorites = favorites,
                                playing = nowPlaying,
                                isPlaying = playerState.playing,
                                buffering = playerState.buffering,
                                levels = levels,
                                onPlay = play,
                                onToggleFavorite = toggleFavorite,
                                onTogglePlay = togglePlay,
                                onOpenNowPlaying = { if (nowPlaying != null) nav.go(Screen.NowPlaying) },
                                layout = layout,
                                onSearch = { nav.go(Screen.Search) },
                                onToggleLayout = toggleLayout,
                                onFavorites = { nav.selectTab(Screen.Favorites) },
                                onSettings = { nav.go(Screen.Settings) },
                                onCountrySelected = homeViewModel::selectCountry,
                                onCollapseChange = { collapse ->
                                    heroCollapse.floatValue = collapse
                                    barOwnsArt.value = collapse >= ART_HANDOFF_COLLAPSE
                                },
                                artworkModifier = cardArt,
                                bottomBarHeight = bottomBarHeight,
                            )
                        }

                        Screen.Podcasts -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            val podcastsViewModel: PodcastsViewModel = viewModel(
                                factory = PodcastsViewModel.factory(graph.podcastRepository, countryCode),
                            )
                            val podcastsState by podcastsViewModel.state.collectWhileStarted()
                            PodcastsScreen(
                                state = podcastsState,
                                countryName = Countries.byCode(currentCountry)?.arabicName.orEmpty(),
                                onQueryChange = podcastsViewModel::onQueryChange,
                                onGenre = podcastsViewModel::selectGenre,
                                onToggleSubscription = podcastsViewModel::toggleSubscription,
                                onOpenShow = { show ->
                                    openShow = show
                                    nav.go(Screen.PodcastShow)
                                },
                                onRetry = podcastsViewModel::retry,
                                onDownloads = { nav.go(Screen.Downloads) },
                                sharedArtworkShowId = openShow?.id,
                                sharedArtwork = showArt,
                                bottomBarHeight = bottomBarHeight,
                            )
                        }

                        Screen.Downloads -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            val downloadsViewModel: DownloadsViewModel = viewModel(
                                factory = DownloadsViewModel.factory(graph.episodeDownloads),
                            )
                            val downloadsState by downloadsViewModel.state.collectWhileStarted()
                            // Refresh on entry: a download may have finished while another screen was open.
                            LaunchedEffect(Unit) { downloadsViewModel.refresh() }
                            DownloadsScreen(
                                state = downloadsState,
                                onPlay = { downloaded ->
                                    // Offline by design: the show and the episode are rebuilt from the index
                                    // and the audio is the file on the phone, so nothing here needs a feed.
                                    val show = PodcastShow(
                                        id = downloaded.showId,
                                        title = downloaded.showTitle,
                                        imageUrl = downloaded.imageUrl,
                                    )
                                    val episode = PodcastEpisode(
                                        id = downloaded.episodeId,
                                        showId = downloaded.showId,
                                        title = downloaded.title,
                                        audioUrl = downloaded.audioUrl.ifBlank { downloaded.path },
                                        imageUrl = downloaded.imageUrl,
                                    )
                                    session.open(episode, show, listOf(episode))
                                    scope.launch { playEpisode(episode, show) }
                                    nav.go(Screen.EpisodePlayer)
                                },
                                onDelete = { downloadsViewModel.delete(it.episodeId) },
                                onRestore = { downloadsViewModel.restore(it) },
                                onBack = { nav.go(Screen.Podcasts) },
                                bottomBarHeight = bottomBarHeight,
                            )
                        }

                        Screen.PodcastShow -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            val show = openShow
                            if (show == null) {
                                LaunchedEffect(Unit) { nav.go(Screen.Podcasts) }
                            } else {
                                val showViewModel: ShowViewModel = viewModel(
                                    key = "show-${show.id}",
                                    factory = ShowViewModel.factory(
                                        repository = graph.podcastRepository,
                                        downloads = graph.episodeDownloads,
                                        overMobileData = graph.downloadsStore.overMobileData,
                                        metered = { DownloadPolicy.isMetered(context) },
                                        show = show,
                                    ),
                                )
                                val showState by showViewModel.state.collectWhileStarted()
                                ShowScreen(
                                    state = showState,
                                    playingEpisodeId = nowPlaying?.id,
                                    artworkModifier = showArt,
                                    onBack = { nav.go(Screen.Podcasts) },
                                    onToggleSubscription = showViewModel::toggleSubscription,
                                    onPlayEpisode = { episode ->
                                        // The episode plays through the app's one player and media session,
                                        // as a station whose stream is the episode's audio; the episode itself
                                        // is kept so the player opens on it rather than on a station.
                                        session.open(episode, show, showState.episodes)
                                        scope.launch { playEpisode(episode, show) }
                                    },
                                    onDownload = { showViewModel.requestDownload(it) },
                                    onCancelDownload = showViewModel::cancelDownload,
                                    onRemoveDownload = showViewModel::removeDownload,
                                    onDownloadAnyway = { showViewModel.requestDownload(it, anyway = true) },
                                    onDismissBlocked = showViewModel::dismissBlocked,
                                    onShareEpisode = { shareEpisode(context, show, it) },
                                    onRetry = showViewModel::retry,
                                    bottomBarHeight = bottomBarHeight,
                                )
                            }
                        }

                        Screen.EpisodePlayer -> {
                            val episode = session.episode
                            val show = session.show
                            if (episode == null || show == null) {
                                LaunchedEffect(Unit) { nav.go(Screen.Podcasts) }
                            } else {
                                EpisodePlayerHost(
                                    graph = graph,
                                    session = session,
                                    episode = episode,
                                    show = show,
                                    controller = controller,
                                    playerState = playerState,
                                    saved = episode.id in favorites,
                                    bottomBarHeight = bottomBarHeight,
                                    appScope = scope,
                                    onBack = { nav.go(Screen.PodcastShow) },
                                    onTogglePlay = togglePlay,
                                    onToggleFavorite = {
                                        toggleFavorite(episode.asStation(show), episode.id !in favorites)
                                    },
                                    onShare = { shareEpisode(context, show, episode) },
                                    onPlayEpisode = { other -> scope.launch { playEpisode(other, show) } },
                                    onSleepTimer = { sleep.sheetVisible = true },
                                )
                            }
                        }

                        Screen.Search -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            val searchViewModel: SearchViewModel = viewModel(
                                factory = SearchViewModel.factory(repository, countryCode),
                            )
                            val searchState by searchViewModel.state.collectWhileStarted()
                            WaveformBus.levels.Observed { levels ->
                                SearchScreen(
                                    state = searchState,
                                    layout = layout,
                                    playingId = nowPlaying?.id,
                                    levels = levels,
                                    favorites = favorites,
                                    onQueryChange = searchViewModel::onQueryChange,
                                    onPlay = play,
                                    onToggleFavorite = toggleFavorite,
                                    onBack = { nav.go(Screen.Home) },
                                    bottomBarHeight = bottomBarHeight,
                                )
                            }
                        }

                        Screen.Explore -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            val exploreViewModel: ExploreViewModel = viewModel(
                                factory = ExploreViewModel.factory(repository),
                            )
                            val exploreState by exploreViewModel.state.collectWhileStarted()
                            ExploreScreen(
                                state = exploreState,
                                favorites = favorites,
                                playingId = nowPlaying?.id,
                                onPlay = play,
                                onToggleFavorite = toggleFavorite,
                                onGenre = exploreViewModel::selectGenre,
                                onLanguage = exploreViewModel::selectLanguage,
                                onCountry = exploreViewModel::selectCountry,
                                onOrder = exploreViewModel::selectOrder,
                                onClearFilters = exploreViewModel::clearFilters,
                                onRetry = exploreViewModel::retry,
                                onSearch = { nav.go(Screen.Search) },
                                bottomBarHeight = bottomBarHeight,
                            )
                        }

                        Screen.Favorites -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            FavoritesScreen(
                                stations = favoriteStations,
                                playingId = nowPlaying?.id,
                                onPlay = play,
                                onMove = { id, index ->
                                    favoriteStations = moved(favoriteStations, id, index)
                                    scope.launch {
                                        repository.moveFavorite(id, index)
                                        favoriteStations = repository.favorites()
                                    }
                                },
                                onRemove = { station -> toggleFavorite(station, false) },
                                onBack = { nav.selectTab(Screen.Home) },
                                showBack = false,
                                bottomBarHeight = bottomBarHeight,
                            )
                        }

                        Screen.Settings -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            SettingsScreen(
                                countryCode = currentCountry,
                                sleepTimerValue = sleep.label
                                    ?: stringResource(SettingsR.string.settings_sleep_timer_off),
                                countryLabel = homeState.countryLabel,
                                favoritesCount = favoriteStations.size,
                                versionName = BuildConfig.VERSION_NAME,
                                onCountrySelected = homeViewModel::selectCountry,
                                onFavorites = { nav.selectTab(Screen.Favorites) },
                                onSleepTimer = { sleep.sheetVisible = true },
                                themeMode = themeMode,
                                onThemeSelected = { mode -> scope.launch { graph.themeStore.setThemeMode(mode) } },
                                downloadsOverMobileData = downloadsOverMobileData,
                                onDownloadsOverMobileData = { allowed ->
                                    scope.launch { graph.downloadsStore.setOverMobileData(allowed) }
                                },
                                customStationsCount = customStationCount,
                                onCustomStations = { nav.go(Screen.CustomStations) },
                                onExportBackup = { exportBackup.launch("mawja-backup.json") },
                                onImportBackup = { importBackup.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                backupMessage = backupMessage,
                                onBack = { nav.go(Screen.Home) },
                            )
                        }

                        Screen.CustomStations -> {
                            val customStationsViewModel: CustomStationsViewModel = viewModel(
                                key = "custom-stations",
                                factory = CustomStationsViewModel.factory(graph.stationRepository),
                            )
                            val customState by customStationsViewModel.state.collectWhileStarted()
                            LaunchedEffect(customState.stations) { customStationCount = customState.stations.size }
                            CustomStationsScreen(
                                state = customState,
                                onNameChange = customStationsViewModel::onNameChange,
                                onUrlChange = customStationsViewModel::onUrlChange,
                                onAdd = customStationsViewModel::add,
                                onAskDelete = customStationsViewModel::askDelete,
                                onDismissDelete = customStationsViewModel::dismissDelete,
                                onConfirmDelete = customStationsViewModel::confirmDelete,
                                onBack = { nav.go(Screen.Settings) },
                            )
                        }

                        Screen.NowPlaying -> {
                            val station = nowPlaying
                            if (station == null) {
                                LaunchedEffect(Unit) { nav.go(Screen.Home) }
                            } else {
                                WaveformBus.levels.Observed { levels ->
                                    NowPlayingScreen(
                                        station = station,
                                        playing = playerState.playing,
                                        buffering = playerState.buffering,
                                        saved = station.id in favorites,
                                        levels = levels,
                                        onBack = { nav.go(Screen.Home) },
                                        onTogglePlay = togglePlay,
                                        onToggleFavorite = { toggleFavorite(station, station.id !in favorites) },
                                        onShare = { share(station) },
                                        sleepRemaining = sleep.label,
                                        onSleepTimer = { sleep.sheetVisible = true },
                                        artworkModifier = sharedArt,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding(),
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                    ) {
                        AnimatedVisibility(
                            visible = target != Screen.NowPlaying && hasPlayerBar,
                            enter = if (motionReduced) {
                                EnterTransition.None
                            } else {
                                slideInVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)) { it / 2 } +
                                    fadeIn(tween(180))
                            },
                            exit = if (motionReduced) {
                                ExitTransition.None
                            } else {
                                slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(160))
                            },
                        ) {
                            PlayerBarHost(
                                state = playerState,
                                sleep = sleep,
                                onHome = target == Screen.Home,
                                heroCollapse = heroCollapse,
                                artworkModifier = barArt,
                                onToggle = togglePlay,
                                onOpen = {
                                    when {
                                        session.episode != null -> nav.go(Screen.EpisodePlayer)
                                        nowPlaying != null -> nav.go(Screen.NowPlaying)
                                    }
                                },
                                // The bar carries the system inset itself, so the player bar only needs
                                // that padding when the bar is not there.
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (showBar) Modifier else Modifier.navigationBarsPadding()),
                            )
                        }

                        if (showBar) {
                            MawjaNavigationBar(
                                items = navItems,
                                selectedIndex = TAB_SCREENS.indexOf(nav.tab).coerceAtLeast(0),
                                onSelect = { index -> nav.selectTab(TAB_SCREENS[index]) },
                            )
                        }
                    }
                }
            }
        }
    }

    // A broadcaster's station can fail to resolve; the station itself stays in the list, so this
    // offers the two things that can actually help: try again, or open the broadcaster's own page.
    broadcastFailure?.let { failed ->
        AlertDialog(
            onDismissRequest = { broadcastFailure = null },
            title = { Text(stringResource(R.string.broadcast_unavailable_title)) },
            text = { Text(stringResource(R.string.broadcast_unavailable_body, failed.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        broadcastFailure = null
                        play(failed)
                    },
                ) {
                    Text(stringResource(R.string.broadcast_retry))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        broadcastFailure = null
                        openPage(context, failed.streamUrl)
                    },
                ) {
                    Text(stringResource(R.string.broadcast_open_page))
                }
            },
        )
    }

    SleepTimerSheetHost(sleep)
}

/**
 * The floating bar. The waveform, the sleep countdown and Home's collapse all change many times a
 * second or a minute, and each is read here, so a change recomposes this and nothing above it.
 */
@Composable
private fun PlayerBarHost(
    state: PlayerBarState,
    sleep: SleepTimer,
    onHome: Boolean,
    heroCollapse: FloatState,
    artworkModifier: Modifier,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier,
) {
    WaveformBus.levels.Observed { levels ->
        MawjaPlayerBar(
            state = state.copy(sleepRemaining = sleep.label),
            levels = levels,
            onToggle = onToggle,
            onOpen = onOpen,
            artworkModifier = artworkModifier,
            // Only Home has a card to hand over from; everywhere else the bar is simply there.
            // Read while drawing, not during composition: Home's scroll moves the bar every frame
            // and none of those frames has any reason to recompose this.
            appear = { if (onHome) heroCollapse.floatValue else 1f },
            modifier = modifier,
        )
    }
}

/**
 * The episode screen and everything that ticks with it. The position is polled here, so a tick
 * recomposes this function and nothing above it, and the poll stops with the screen.
 */
@Composable
private fun EpisodePlayerHost(
    graph: AppGraph,
    session: EpisodeSession,
    episode: PodcastEpisode,
    show: PodcastShow,
    controller: MediaController?,
    playerState: PlayerBarState,
    saved: Boolean,
    bottomBarHeight: Dp,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    onSleepTimer: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalAppLifecycle.current
    val index = session.episodes.indexOfFirst { it.id == episode.id }

    var positionMs by remember { mutableLongStateOf(controller?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    // The feed knows how long the episode is; the player only knows once the server has told it, and
    // a stream served without a length never does. So the controller's answer is used when it has
    // one and the episode's own duration is the floor, rather than showing "--:--" while it plays.
    var durationMs by remember {
        mutableLongStateOf(episodeDurationMs(controller?.duration, episode.duration?.toMillis()))
    }
    // A live stream has no position, so the radio side never needed this; an episode does, and the
    // controller only reports it when asked. Nobody watches it while the app is in the background.
    LaunchedEffect(controller, episode.id) {
        val media = controller ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                positionMs = media.currentPosition.coerceAtLeast(0L)
                durationMs = episodeDurationMs(media.duration, episode.duration?.toMillis())
                delay(POSITION_POLL_MS)
            }
        }
    }

    // The player's own download state, kept beside the screen so the control answers the tap
    // immediately and survives a trip to another tab.
    val download = session.downloads[episode.id] ?: EpisodeDownloadState.NotDownloaded
    var downloadBlocked by remember(episode.id) { mutableStateOf(false) }
    LaunchedEffect(episode.id) {
        val onPhone = withContext(Dispatchers.IO) {
            graph.episodeDownloads.downloaded()
        }
        if (onPhone.any { it.episodeId == episode.id } &&
            session.downloads[episode.id] !is EpisodeDownloadState.Downloading
        ) {
            session.downloads[episode.id] = EpisodeDownloadState.Downloaded
        }
    }
    val startEpisodeDownload: (Boolean) -> Unit = { anyway ->
        val id = episode.id
        downloadBlocked = false
        session.downloadJobs[id] = appScope.launch {
            val allowed = anyway || DownloadPolicy.allows(
                overMobileData = graph.downloadsStore.overMobileData.first(),
                metered = DownloadPolicy.isMetered(context),
            )
            if (!allowed) {
                downloadBlocked = true
                return@launch
            }
            session.downloads[id] = EpisodeDownloadState.Downloading(0f)
            val outcome = graph.episodeDownloads.download(episode, show) { written, total ->
                if (total > 0L) {
                    session.downloads[id] = EpisodeDownloadState.Downloading(
                        (written.toFloat() / total).coerceIn(0f, 1f),
                    )
                }
            }
            session.downloads[id] = when (outcome) {
                is DownloadOutcome.Done -> EpisodeDownloadState.Downloaded
                DownloadOutcome.Cancelled -> EpisodeDownloadState.NotDownloaded
                is DownloadOutcome.Failed -> EpisodeDownloadState.Failed
            }
        }
    }
    if (downloadBlocked) {
        AlertDialog(
            onDismissRequest = { downloadBlocked = false },
            title = { Text(stringResource(PodcastsR.string.podcasts_mobile_data_blocked)) },
            text = { Text(stringResource(PodcastsR.string.podcasts_mobile_data_blocked_body)) },
            confirmButton = {
                TextButton(onClick = { startEpisodeDownload(true) }) {
                    Text(stringResource(PodcastsR.string.podcasts_download_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = { downloadBlocked = false }) {
                    Text(stringResource(PodcastsR.string.podcasts_cancel))
                }
            },
        )
    }
    EpisodePlayerScreen(
        show = show,
        episode = episode,
        playing = playerState.playing,
        buffering = playerState.buffering,
        saved = saved,
        positionMs = positionMs,
        durationMs = durationMs,
        speed = session.speed,
        transcript = session.transcript,
        position = if (index >= 0) {
            EpisodePosition(index + 1, session.episodes.size)
        } else {
            null
        },
        onBack = onBack,
        onTogglePlay = onTogglePlay,
        onSeekTo = { controller?.seekTo(it) },
        onSeekBy = { delta ->
            val target = (positionMs + delta).coerceIn(0L, durationMs)
            controller?.seekTo(target)
        },
        onSpeed = {
            val next = when (session.speed) {
                1f -> 1.25f
                1.25f -> 1.5f
                1.5f -> 2f
                else -> 1f
            }
            session.speed = next
            controller?.setPlaybackSpeed(next)
        },
        onSleepTimer = onSleepTimer,
        onToggleFavorite = onToggleFavorite,
        onShare = onShare,
        onPrevious = {
            session.episodes.getOrNull(index - 1)?.let { previous ->
                session.episode = previous
                onPlayEpisode(previous)
            }
        },
        onNext = {
            session.episodes.getOrNull(index + 1)?.let { following ->
                session.episode = following
                onPlayEpisode(following)
            }
        },
        bottomBarHeight = bottomBarHeight,
        download = download,
        onDownload = { startEpisodeDownload(false) },
        onCancelDownload = {
            session.downloadJobs.remove(episode.id)?.cancel()
            session.downloads[episode.id] = EpisodeDownloadState.NotDownloaded
        },
    )
}

/** The sheet reads the countdown, so the countdown's ticks stop at this function. */
@Composable
private fun SleepTimerSheetHost(sleep: SleepTimer) {
    if (!sleep.sheetVisible) return
    SleepTimerSheet(
        minutes = sleep.minutes,
        onMinutesChange = { sleep.minutes = it },
        remaining = sleep.label,
        onStart = sleep::start,
        onStop = sleep::stop,
        onDismiss = { sleep.sheetVisible = false },
    )
}

/** The last ten seconds fade rather than cut, then the player pauses itself. */
@Composable
private fun SleepTimerEffect(sleep: SleepTimer, controller: MediaController?) {
    val endsAt = sleep.endsAt
    LaunchedEffect(endsAt, controller) {
        if (endsAt == null) {
            sleep.remainingMs = 0L
            controller?.volume = 1f
            return@LaunchedEffect
        }
        while (true) {
            val left = endsAt - System.currentTimeMillis()
            sleep.remainingMs = left.coerceAtLeast(0L)
            if (left <= 0L) {
                controller?.pause()
                controller?.volume = 1f
                sleep.endsAt = null
                break
            }
            if (left <= SLEEP_FADE_MS) {
                controller?.volume = left.toFloat() / SLEEP_FADE_MS
            }
            delay(SLEEP_TICK_MS)
        }
    }
}

/**
 * The publisher's own transcript, chosen by format: one with timings first, because a transcript
 * without them cannot follow the audio.
 */
@Composable
private fun TranscriptEffect(session: EpisodeSession, graph: AppGraph) {
    val playing = session.episode
    LaunchedEffect(playing) {
        val episode = playing ?: return@LaunchedEffect
        session.transcript = TranscriptUi.Loading
        val ref = episode.transcripts.minByOrNull { transcriptRank(it.mimeType, it.url) }
        if (ref == null) {
            session.transcript = TranscriptUi.Absent
            return@LaunchedEffect
        }
        session.transcript = when (val result = graph.podcastRepository.transcript(ref)) {
            is TranscriptResult.Ok -> TranscriptUi.Ready(result.transcript)
            is TranscriptResult.Empty -> TranscriptUi.Absent
            is TranscriptResult.Unsupported -> TranscriptUi.Unreadable
        }
    }
}

/**
 * The update prompt: dismissible, at most once a day, and it never blocks the app. Every failure
 * inside the checker ends in no prompt rather than an error.
 */
@Composable
private fun UpdatePrompt(graph: AppGraph) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var update by remember { mutableStateOf<UpdateResult.Available?>(null) }
    // Non-null while the APK is arriving: the dialog then shows the download instead of its buttons.
    var downloading by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(Unit) {
        val today = UpdateChecker.today()
        // At most one network check a day. GitHub answers an unauthenticated caller sixty times an
        // hour per address, and a carrier's address is shared by everyone behind it, so asking on
        // every cold start would end in a rate-limited answer that reads as "no update".
        if (graph.updatePromptStore.lastCheckedOn.first() == today) return@LaunchedEffect
        graph.updatePromptStore.setLastCheckedOn(today)
        val lastPrompted = graph.updatePromptStore.lastPromptedOn.first()
        val result = graph.updateChecker.check(BuildConfig.VERSION_NAME)
        if (result is UpdateResult.Available &&
            UpdatePolicy.shouldPrompt(
                installed = BuildConfig.VERSION_NAME,
                latest = result.version,
                lastPromptedOn = lastPrompted,
                today = today,
            )
        ) {
            update = result
        }
    }

    val markPrompted: () -> Unit = {
        scope.launch { graph.updatePromptStore.setLastPromptedOn(UpdateChecker.today()) }
    }

    update?.let { available ->
        val progress = downloading
        AlertDialog(
            // While the APK is arriving there is nothing to dismiss: closing the dialog would not
            // stop the download, it would only hide what it is doing.
            onDismissRequest = {
                if (progress == null) {
                    update = null
                    markPrompted()
                }
            },
            title = {
                Text(
                    stringResource(
                        if (progress == null) R.string.update_title else R.string.update_downloading_title,
                    ),
                )
            },
            text = {
                if (progress == null) {
                    Text(stringResource(R.string.update_body, available.version, BuildConfig.VERSION_NAME))
                } else {
                    Column {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                R.string.update_downloading_body,
                                (progress * 100f).toInt().coerceIn(0, 100),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                if (progress == null) {
                    TextButton(
                        onClick = {
                            val url = available.apkUrl
                            downloading = 0f
                            scope.launch {
                                val outcome = graph.updateChecker.downloadAndInstall(url) { fraction ->
                                    // The download reports from its own thread; the dialog is drawn
                                    // from the main one.
                                    scope.launch { downloading = fraction }
                                }
                                downloading = null
                                update = null
                                when (outcome) {
                                    // Marked as asked only once the installer has the APK: a
                                    // download that failed or a permission that is missing must not
                                    // cost the next prompt.
                                    UpdateInstall.HandedToInstaller -> {
                                        markPrompted()
                                        Toast.makeText(
                                            context,
                                            R.string.update_handed_to_installer,
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }

                                    UpdateInstall.NeedsPermission -> {
                                        graph.updateChecker.requestInstallPermission()
                                        Toast.makeText(
                                            context,
                                            R.string.update_needs_permission,
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }

                                    UpdateInstall.Failed -> Toast.makeText(
                                        context,
                                        R.string.update_failed,
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                    ) {
                        Text(stringResource(R.string.update_now))
                    }
                }
            },
            dismissButton = {
                if (progress == null) {
                    TextButton(
                        onClick = {
                            update = null
                            markPrompted()
                        },
                    ) {
                        Text(stringResource(R.string.update_later))
                    }
                }
            },
        )
    }
}

/** The same move the repository makes, applied to the list on screen so the row does not jump back. */
private fun moved(stations: List<Station>, id: String, toIndex: Int): List<Station> {
    val from = stations.indexOfFirst { it.id == id }
    if (from < 0) return stations
    val list = stations.toMutableList()
    list.add(toIndex.coerceIn(0, list.lastIndex), list.removeAt(from))
    return list
}

/** Minutes and seconds, Western digits, the way the app writes every number. */
private fun formatRemaining(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

private const val SLEEP_FADE_MS = 10_000L
private const val SLEEP_TICK_MS = 200L
private const val DEFAULT_SLEEP_MINUTES = 30

/** Saved in place of "no timer": an end time is never zero. */
private const val NO_SLEEP_END = 0L

/**
 * How long the episode is, in milliseconds, from the two sources that can know.
 *
 * The player reports `C.TIME_UNSET` until the media is prepared, and a progressive stream served
 * without a content length never reports a duration at all; the feed's own `<itunes:duration>` does
 * not depend on either. The player wins when it has an answer, because it is the thing actually
 * playing, and the feed is the floor. Zero means genuinely unknown and the screen says so.
 */
internal fun episodeDurationMs(controllerDurationMs: Long?, feedDurationMs: Long?): Long {
    val fromController = controllerDurationMs?.takeIf { it > 0L && it != Long.MIN_VALUE }
    if (fromController != null) return fromController
    return feedDurationMs?.takeIf { it > 0L } ?: 0L
}

/** The floating bar's height, so a list's last row can clear it. */
private val PLAYER_BAR_HEIGHT = 88.dp
private const val TRANSITION_MS = 260

/** A page travels a 24th of the screen's height: enough to read as movement, not enough to read as a slide. */
private const val TRAVEL_DIVISOR = 24
private const val PLAYING_ART_KEY = "playingArt"

/** The show's artwork, shared between its card in the list and its hero on the show page. */
private const val SHOW_ART_KEY = "showArt"

/** Past this much of Home's card scrolled away, the bar holds the artwork instead of the card. */
private const val ART_HANDOFF_COLLAPSE = 0.5f

/**
 * Collects while the app is on screen and stops in the background, then picks up the current value
 * when it returns. Built on the activity's lifecycle, so it needs no library beyond the ones here.
 */
@Composable
private fun <T> Flow<T>.collectWhileStarted(initial: T): State<T> {
    val source = this
    val lifecycle = LocalAppLifecycle.current
    val state = remember(source) { mutableStateOf(initial) }
    LaunchedEffect(source, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            source.collect { state.value = it }
        }
    }
    return state
}

@Composable
private fun <T> StateFlow<T>.collectWhileStarted(): State<T> = collectWhileStarted(initial = value)

/**
 * Hands the latest value to [content] from a scope of its own, so a value that changes many times a
 * second recomposes only what uses it and not the screen around it.
 */
@Composable
private fun <T> StateFlow<T>.Observed(content: @Composable (T) -> Unit) {
    val value by collectWhileStarted()
    content(value)
}

/** Hands a page to whatever the phone opens pages with; a phone with none simply does nothing. */
private fun openPage(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/** The controller is the only way the UI touches playback; the player lives in the service. */
@Composable
private fun rememberPlaybackController(): MediaController? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            { controller = runCatching { future.get() }.getOrNull() },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }
    return controller
}

/**
 * Asks for the media notification permission in context: the first time something is playing, and
 * after a one-line explanation of what it is for. A refusal costs the notification and nothing else,
 * so playback is never gated on the answer.
 */
@Composable
private fun RequestNotificationPermission(shouldAsk: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    var asked by remember { mutableStateOf(false) }
    var showRationale by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(shouldAsk) {
        if (!shouldAsk || asked) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return@LaunchedEffect
        asked = true
        showRationale = true
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text(stringResource(R.string.notification_rationale_title)) },
            text = { Text(stringResource(R.string.notification_rationale_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRationale = false
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                ) {
                    Text(stringResource(R.string.notification_rationale_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false }) {
                    Text(stringResource(R.string.notification_rationale_not_now))
                }
            },
        )
    }
}

/**
 * An episode as the player sees it: the same Station type the radio side uses, so the notification,
 * the media session and the player bar stay one implementation. The show's artwork stands in when
 * the episode has none.
 */
private fun PodcastEpisode.asStation(show: PodcastShow, localPath: String? = null) = Station(
    id = id,
    name = title,
    // A downloaded episode plays from its file; the network is only used when there is no file.
    streamUrl = localPath ?: audioUrl,
    logoUrl = imageUrl ?: show.imageUrl,
)

/** Which transcript to read first: cues with timings before a page that has none. */
private fun transcriptRank(mimeType: String?, url: String?): Int {
    val type = mimeType?.lowercase().orEmpty()
    val path = url?.lowercase().orEmpty()
    return when {
        "subrip" in type || "srt" in type || path.endsWith(".srt") -> 0
        "vtt" in type || path.endsWith(".vtt") -> 1
        "json" in type || path.endsWith(".json") -> 2
        "text/plain" in type || path.endsWith(".txt") -> 3
        "html" in type || path.endsWith(".html") -> 4
        else -> 5
    }
}

private const val POSITION_POLL_MS = 500L

private fun shareEpisode(context: android.content.Context, show: PodcastShow, episode: PodcastEpisode) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "${episode.title}\n${show.title}\n${episode.audioUrl}",
        )
    }
    context.startActivity(Intent.createChooser(send, null))
}
