package phanan.koel.app

import android.app.SearchManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import phanan.koel.app.audio.PlaybackService

/** Asks to play something the way Google Assistant does, through the media session and through its intent. */
@RunWith(AndroidJUnit4::class)
class AssistantTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = (context.applicationContext as KoelApplication).app
    private val server = MockKoelServer(ByteArray(0))

    @Before
    fun setUp() {
        server.start()
        logIn()
    }

    private fun logIn() = runBlocking(Dispatchers.Main) {
        app.logOut().join()
        app.core.auth.startSession(server.host, MockKoelServer.TOKEN, MockKoelServer.TOKEN)
        app.reconnect()
    }

    @After
    fun tearDown() {
        runBlocking(Dispatchers.Main) { app.logOut().join() }
        server.stop()
    }

    @Test
    fun askingForAPlaylistThroughTheMediaSessionQueuesIt() = runBlocking(Dispatchers.Main) {
        val controller = MediaController.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java)))
            .buildAsync()
            .await()
        try {
            controller.setMediaItem(spokenItem("test playlist", bundleOf(MediaStore.EXTRA_MEDIA_FOCUS to MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE)))

            assertEquals(MockKoelServer.PLAYLIST_SONG_COUNT, queuedCount())
        } finally {
            controller.release()
        }
    }

    @Test
    fun askingForFavoritesThroughThePlayFromSearchIntentQueuesThem() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .setClass(context, MainActivity::class.java)
            .putExtra(SearchManager.QUERY, "my favorites")

        ActivityScenario.launch<MainActivity>(intent).use {
            assertEquals(MockKoelServer.FAVORITE_COUNT, runBlocking(Dispatchers.Main) { queuedCount() })
        }
    }

    private fun spokenItem(query: String, extras: Bundle) = MediaItem.Builder()
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setSearchQuery(query).setExtras(extras).build())
        .build()

    private suspend fun queuedCount(): Int = withTimeout(15_000) {
        app.core.player.state.first { it.queue.isNotEmpty() }.queue.size
    }
}
