package dev.tcode.thinmp.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import androidx.media3.session.MediaButtonReceiver
import androidx.media3.session.MediaController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.activity.MainActivity
import dev.tcode.thinmp.assertHasAudio
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.SongId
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
 * サービスが破棄された後でも、再生ボタンで最後のキューから再開できることを確かめる。
 * ヘッドセットのボタンと同じIntentを、MediaButtonReceiverに送る。
 *
 * 端末に音声ファイルが2つ必要で、なければ失敗する(tools/push-test-audio.sh)。
 */
@RunWith(AndroidJUnit4::class)
class MusicServiceResumptionTest {
    private val timeoutMs = 15_000L
    private val pollMs = 50L

    /**
     * 送ったボタンをサービスが処理し終えるまで待つ時間。
     */
    private val settleMs = 1_000L

    private val missingId = SongId("999999998")

    private lateinit var context: Context
    private lateinit var store: PlaybackQueueStore
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var songs: List<SongModel>
    private var controller: MediaController? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = PlaybackQueueStore(context)
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.READ_MEDIA_AUDIO)

        songs = runBlocking { SongRepository(context).findAll() }
        assertHasAudio(songs.size, 2)
        songs = songs.take(2)

        MusicServiceWatcher.stopAndAwait(context, timeoutMs)
        // バックグラウンドからはサービスを起動できないため、アプリを前面に出しておく。
        scenario = ActivityScenario.launch(MainActivity::class.java)
        // Activityの接続があるとサービスを破棄できないので、解放しておく。
        runOnMain { PlaybackController.from(context).release() }
    }

    @After
    fun tearDown() {
        if (!::scenario.isInitialized) return
        releaseController()
        scenario.close()
        MusicServiceWatcher.stopAndAwait(context, timeoutMs)
        saveQueue(StoredQueue(emptyList(), 0, 0))
    }

    @Test
    fun thePlayButtonResumesTheLastQueue() {
        startOnController(connect(), songs, 1)
        await("playback never started") { runOnMain { controller!!.isPlaying } }
        runOnMain {
            controller!!.pause()
            controller!!.seekTo(500)
        }
        await("the queue was not saved") { runBlocking { store.load() } == StoredQueue(songs.map { it.songId }, 1, 500) }
        releaseController()
        MusicServiceWatcher.stopAndAwait(context, timeoutMs)

        pressPlay()

        connect()
        await("playback was not resumed") { runOnMain { controller!!.isPlaying } }
        assertEquals(songs.map { it.id }, queueIds())
        assertEquals(1, runOnMain { controller!!.currentMediaItemIndex })
        assertTrue("the position was lost", runOnMain { controller!!.currentPosition } >= 500)
    }

    /**
     * 続きの曲が消えていたら、その次の曲から再開する。
     */
    @Test
    fun theNextSongIsResumedWhenTheLastOneIsGone() {
        saveQueue(StoredQueue(listOf(songs[0].songId, missingId, songs[1].songId), 1, 500))

        pressPlay()

        connect()
        await("playback was not resumed") { runOnMain { controller!!.isPlaying } }
        assertEquals(songs.map { it.id }, queueIds())
        assertEquals(1, runOnMain { controller!!.currentMediaItemIndex })
    }

    /**
     * MediaButtonReceiverはstartForegroundService()で起動するので、
     * フォアグラウンドにならないままサービスが終わると、プロセスごと落ちる。
     */
    @Test
    fun thePlayButtonIsHarmlessWithNothingToResume() {
        saveQueue(StoredQueue(listOf(missingId), 0, 0))
        connect()

        pressPlay()
        Thread.sleep(settleMs)

        assertEquals(0, runOnMain { controller!!.mediaItemCount })
        assertNull(runOnMain { controller!!.playerError })
        releaseController()
        MusicServiceWatcher.stopAndAwait(context, timeoutMs)
        Thread.sleep(settleMs)
    }

    private fun pressPlay() {
        val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
            .setComponent(ComponentName(context, MediaButtonReceiver::class.java))
            .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))

        context.sendBroadcast(intent)
    }

    private fun connect(): MediaController {
        return connectController(context, timeoutMs).also { controller = it }
    }

    private fun releaseController() {
        val controller = this.controller ?: return

        this.controller = null
        runOnMain { controller.release() }
    }

    private fun queueIds(): List<String> {
        return runOnMain { (0 until controller!!.mediaItemCount).map { controller!!.getMediaItemAt(it).mediaId } }
    }

    private fun saveQueue(queue: StoredQueue) {
        runBlocking { store.save(queue) }
    }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        while (!condition()) {
            assertTrue(message, SystemClock.uptimeMillis() < deadline)
            Thread.sleep(pollMs)
        }
    }
}
