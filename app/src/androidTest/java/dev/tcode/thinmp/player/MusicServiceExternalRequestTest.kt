package dev.tcode.thinmp.player

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.session.MediaController.TransportControls
import android.media.session.MediaSessionManager
import android.net.Uri
import android.os.SystemClock
import androidx.media3.session.MediaController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.activity.MainActivity
import dev.tcode.thinmp.assertHasAudio
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.repository.SongRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * システムやアシスタントからの再生要求で、再生中のキューが壊れないことを確かめる。
 * それらと同じく、プラットフォームのMediaControllerから要求を送る。
 *
 * 端末に音声ファイルが2つ必要で、なければ失敗する(tools/push-test-audio.sh)。
 */
@RunWith(AndroidJUnit4::class)
class MusicServiceExternalRequestTest {
    private val timeoutMs = 15_000L
    private val pollMs = 50L

    private lateinit var context: Context
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var controller: MediaController

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.READ_MEDIA_AUDIO)

        MusicServiceWatcher.stopAndAwait(context, timeoutMs)

        // 再生でサービスがフォアグラウンドになるため、アプリを前面に出しておく。
        scenario = ActivityScenario.launch(MainActivity::class.java)
        controller = connectController(context, timeoutMs)
    }

    @After
    fun tearDown() {
        runOnMain { controller.release() }
        context.stopService(Intent(context, MusicService::class.java))
        scenario.close()
    }

    @Test
    fun playFromSearchKeepsTheQueue() {
        assertQueueIsKept { it.playFromSearch("test", null) }
    }

    @Test
    fun playFromUriKeepsTheQueue() {
        assertQueueIsKept { it.playFromUri(Uri.parse("https://example.com/a.mp3"), null) }
    }

    @Test
    fun playFromMediaIdKeepsTheQueue() {
        assertQueueIsKept { it.playFromMediaId("not-a-song", null) }
    }

    /**
     * 断られた要求は何の変化も起こさないので、続けて一時停止を送り、それが届くのを待つ。
     * 要求は送った順に処理されるので、その時点で先の要求も処理されている。
     */
    private fun assertQueueIsKept(request: (TransportControls) -> Unit) {
        val songs = twoSongs()

        startOnController(controller, songs, 0)
        await("playback never started") { runOnMain { controller.isPlaying } }

        val controls = platformControls()

        request(controls)
        controls.pause()

        await("the pause never arrived") { runOnMain { !controller.playWhenReady } }
        assertEquals(songs.map { it.id }, runOnMain { (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it).mediaId } })
        assertNull(runOnMain { controller.playerError })
    }

    /**
     * ほかのアプリのセッションも含む一覧を読むので、シェルの権限を借りる。
     */
    private fun platformControls(): TransportControls {
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation

        uiAutomation.adoptShellPermissionIdentity(Manifest.permission.MEDIA_CONTENT_CONTROL)

        try {
            val manager = context.getSystemService(MediaSessionManager::class.java)

            return manager.getActiveSessions(null).first { it.packageName == context.packageName }.transportControls
        } finally {
            uiAutomation.dropShellPermissionIdentity()
        }
    }

    private fun twoSongs(): List<SongModel> {
        val songs = runBlocking { SongRepository(context).findAll() }

        assertHasAudio(songs.size, 2)

        return songs.take(2)
    }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        while (!condition()) {
            assertTrue(message, SystemClock.uptimeMillis() < deadline)
            Thread.sleep(pollMs)
        }
    }
}
