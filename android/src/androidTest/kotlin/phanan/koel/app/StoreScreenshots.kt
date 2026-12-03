package phanan.koel.app

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import phanan.koel.app.ui.main.AppTab
import phanan.koel.app.ui.main.Route
import java.io.File

/**
 * Takes the Play Store screenshots against a real server and saves them as PNGs in the app's external files, under
 * `screenshots`. Runs only when given the server, and through `adb shell am instrument` since Gradle removes the app
 * and its files afterwards: `-e class phanan.koel.app.StoreScreenshots -e koelHost … -e koelEmail … -e koelPassword …`,
 * plus `-e koelLyricsSong …` for a song with lyrics to show.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class StoreScreenshots {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app get() = (instrumentation.targetContext.applicationContext as KoelApplication).app
    private val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots")
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        val arguments = InstrumentationRegistry.getArguments()
        val host = arguments.getString("koelHost")
        assumeTrue("Pass koelHost, koelEmail and koelPassword to take the store screenshots.", host != null)
        folder.mkdirs()
        if (app.core.auth.hasToken && app.core.auth.host == host) {
            runBlocking(Dispatchers.Main) { AppTab.entries.forEach { tab -> repeat(2) { app.navigator.select(tab) } }; app.navigator.select(AppTab.Home) }
        } else runBlocking(Dispatchers.Main) {
            app.logOut().join()
            app.core.auth.login(host!!, arguments.getString("koelEmail")!!, arguments.getString("koelPassword")!!)
            app.reconnect()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario?.close()
    }

    @Test
    fun takeStoreScreenshots() {
        compose.waitUntil(30_000) { app.core.overview.recentlyAddedAlbums.value.isNotEmpty() }
        save("1-home")

        compose.onAllNodesWithText(app.core.overview.recentlyAddedAlbums.value.first().name).onFirst().performClick()
        compose.waitUntilAtLeastOneExists(hasText("Play") and isEnabled(), 15_000)
        save("3-album")

        compose.onNodeWithText("Play").performClick()
        compose.waitUntil(20_000) { app.core.player.state.value.isAdvancing }
        runBlocking(Dispatchers.Main) { app.isNowPlayingShown = true }
        save("2-now-playing")
        runBlocking(Dispatchers.Main) { app.isNowPlayingShown = false }

        show(AppTab.Library)
        save("4-library")

        show(AppTab.Search)
        compose.waitUntilAtLeastOneExists(hasSetTextAction(), 10_000)
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput(InstrumentationRegistry.getArguments().getString("koelSearch") ?: "love")
        field.performImeAction()
        scenario?.onActivity { activity ->
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).hide(WindowInsetsCompat.Type.ime())
        }
        compose.waitUntilAtLeastOneExists(hasText("Songs"), 15_000)
        save("5-search")

        InstrumentationRegistry.getArguments().getString("koelLyricsSong")?.let { song ->
            show(AppTab.Home)
            compose.onAllNodesWithText(song).onFirst().performClick()
            compose.waitUntil(20_000) { app.core.player.state.value.let { it.current?.title == song && it.isAdvancing } }
            runBlocking(Dispatchers.Main) { app.isNowPlayingShown = true }
            compose.waitUntilAtLeastOneExists(hasContentDescription("Lyrics and Details"), 10_000)
            compose.onNodeWithContentDescription("Lyrics and Details").performClick()
            Thread.sleep(20_000)
            save("6-lyrics")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            runBlocking(Dispatchers.Main) { app.isNowPlayingShown = false }
        }

        open(Route.Artists)
        save("8-artists")
        open(Route.Songs)
        compose.waitUntilAtLeastOneExists(hasText("Play") and isEnabled(), 15_000)
        save("7-songs")
    }

    private fun open(route: Route) {
        show(AppTab.Library)
        runBlocking(Dispatchers.Main) { app.navigator.push(route) }
    }

    private fun show(tab: AppTab) {
        runBlocking(Dispatchers.Main) {
            app.navigator.select(tab)
            if (app.navigator.stack(tab).size > 1) app.navigator.select(tab)
        }
    }

    /** Waits for artwork to load before taking the screenshot. */
    private fun save(name: String) {
        compose.waitForIdle()
        Thread.sleep(3_000)
        val screenshot = instrumentation.uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
