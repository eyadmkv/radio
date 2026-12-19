package com.eyadmkv.mawja

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The state behind the app's navigation and its sleep timer.
 *
 * This is the part of the screen that has to survive the process being killed and the phone being
 * rotated: the tab, the screen pushed over it, and the sleep timer's minute, end and sheet. A saver
 * that quietly drops one of them is invisible until a phone rotates, so each one is pinned here.
 */
class SavedStateTest {

    private val saveable = object : SaverScope {
        override fun canBeSaved(value: Any): Boolean = true
    }

    /**
     * Compose declares `save` on the saver with a [SaverScope] as its extension receiver, so it is
     * called from inside a scope rather than with one as an argument.
     */
    private fun <Original, Saveable : Any> Saver<Original, Saveable>.saved(value: Original): Saveable =
        with(saveable) { save(value) }!!

    @Test
    fun `a tab and the screen pushed over it are both saved`() {
        val nav = Navigator()
        nav.selectTab(Screen.Favorites)
        nav.go(Screen.Settings)

        val restored = Navigator.Saver.restore(Navigator.Saver.saved(nav))!!

        assertEquals(Screen.Favorites, restored.tab)
        assertEquals(Screen.Settings, restored.screen)
    }

    @Test
    fun `a screen that needs its own data comes back as the tab it was pushed over`() {
        // The show, the episode and the station are held in memory, so there is nothing to rebuild
        // the screen from after a recreation: it comes back as the tab underneath instead.
        val nav = Navigator()
        nav.selectTab(Screen.Podcasts)
        nav.go(Screen.EpisodePlayer)

        val restored = Navigator.Saver.restore(Navigator.Saver.saved(nav))!!

        assertEquals(Screen.Podcasts, restored.tab)
        assertEquals(Screen.Podcasts, restored.screen)
    }

    @Test
    fun `an unknown saved screen falls back to the tab it was saved with`() {
        val restored = Navigator.Saver.restore(listOf("Nowhere", "Explore"))!!

        assertEquals(Screen.Explore, restored.tab)
        assertEquals(Screen.Explore, restored.screen)
    }

    @Test
    fun `back returns to the tab the screen was pushed over`() {
        val nav = Navigator()
        nav.selectTab(Screen.Podcasts)
        nav.go(Screen.PodcastShow)

        nav.back()

        assertEquals(Screen.Podcasts, nav.screen)
        assertEquals(Screen.Podcasts, nav.tab)
    }

    @Test
    fun `the saved screen names are the ones already written on phones`() {
        // Saved state holds the enum's names, so renaming a constant would silently lose the state
        // of every copy already installed. The list is pinned rather than derived.
        assertEquals(
            listOf(
                "Home", "Explore", "Favorites", "Podcasts", "PodcastShow", "EpisodePlayer",
                "Downloads", "Search", "Settings", "CustomStations", "NowPlaying",
            ),
            enumValues<Screen>().map { it.name },
        )
    }

    @Test
    fun `the sleep timer keeps its minute, its end and its sheet`() {
        val sleep = SleepTimer()
        sleep.minutes = 45
        sleep.start()
        val endsAt = sleep.endsAt!!
        sleep.sheetVisible = true

        val restored = SleepTimer.Saver.restore(SleepTimer.Saver.saved(sleep))!!

        assertEquals(45, restored.minutes)
        assertEquals(endsAt, restored.endsAt)
        assertTrue(restored.sheetVisible)
    }

    @Test
    fun `a sleep timer that is not running saves no end`() {
        val sleep = SleepTimer()
        sleep.start()
        sleep.stop()

        val restored = SleepTimer.Saver.restore(SleepTimer.Saver.saved(sleep))!!

        assertNull(restored.endsAt)
        assertEquals(DEFAULT_SLEEP_MINUTES, restored.minutes)
    }

    @Test
    fun `only the tab roots sit at the top of the stack`() {
        for (screen in listOf(Screen.Home, Screen.Explore, Screen.Favorites, Screen.Podcasts)) {
            assertEquals("$screen is a tab root", 0, screen.depth)
        }
        for (screen in listOf(Screen.Settings, Screen.Search, Screen.NowPlaying)) {
            assertEquals("$screen is pushed over a tab", 1, screen.depth)
        }
        for (screen in listOf(Screen.EpisodePlayer, Screen.CustomStations)) {
            assertEquals("$screen is pushed over another screen", 2, screen.depth)
        }
    }

    @Test
    fun `moving between two tabs is not a push`() {
        assertTrue(isTabSwitch(Screen.Home, Screen.Favorites))
        assertFalse(isTabSwitch(Screen.Home, Screen.Settings))
        assertFalse(isTabSwitch(Screen.Home, Screen.Home))
    }
}
