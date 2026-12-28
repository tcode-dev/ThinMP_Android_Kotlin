package dev.tcode.thinmp.view.screen

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.assertHasAudio
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.player.MusicService
import dev.tcode.thinmp.player.MusicServiceWatcher
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.repository.SongRepository
import dev.tcode.thinmp.view.nav.INavigator
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.viewModel.PlayerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import dev.tcode.thinmp.model.media.valueObject.PlaylistId

/**
 * 失敗した曲が最後の1曲だった場合、skipFailedSong()はキューを空にする。
 * そのあとプレーヤー画面のボタンを押してもmedia3は例外も出さずに無視するだけなので、
 * 画面には操作できるものがない。
 * ミニプレーヤーはこの状態で消えるので、プレーヤー画面も閉じなければならない。
 *
 * プロセスが終了した後に復元された画面も、キューが空なので同じように閉じる。
 *
 * キューが空のまま画面を開くとそれだけで閉じるので、失敗する曲を入れるテストは、
 * まず実在の曲を再生してから画面を開き、タイトルが出たのを確かめる。
 * そのため端末に音声ファイルが必要で、なければ失敗する(tools/push-test-audio.sh)。
 */
@RunWith(AndroidJUnit4::class)
class PlayerScreenQueueEmptyTest {
    private val timeoutMs = 15_000L
    private val settleMs = 3_000L
    private val pollMs = 50L
    private val missingName = "missing"

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private val navigator = RecordingNavigator()

    private lateinit var context: Context
    private lateinit var realSong: SongModel
    private val errorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        grantPermission("android.permission.READ_MEDIA_AUDIO")

        // 画面はタイトルで確かめるので、失敗する曲と名前が違う曲を選ぶ。
        val songs = runBlocking { SongRepository(context).findAll() }.filter { it.name != missingName }
        assertHasAudio(songs.size)
        realSong = songs.first()

        // 前のテストのサービスが残っていると、その状態から始まってしまう。
        MusicServiceWatcher.stopAndAwait(context, timeoutMs)

        // 画面が読むPlaybackControllerは、アプリではMainActivityが接続するが、ここにはない。
        // この接続が、下のstartの間でサービスを生かしておく役目も持つ。
        awaitControllerConnected()
    }

    @After
    fun tearDown() {
        errorScope.cancel()
        InstrumentationRegistry.getInstrumentation().runOnMainSync { PlaybackController.from(context).release() }
        context.stopService(Intent(context, MusicService::class.java))
    }

    /**
     * 画面を開いたままキューが空になれば、画面を閉じる。
     */
    @Test
    fun leavesThePlayerScreenWhenTheQueueEmpties() {
        showPlayerScreen()

        start(listOf(missingSong()))

        assertEquals("the screen stayed up with no player behind it", 1, awaitBack(timeoutMs))
    }

    /**
     * 曲が残っていれば同じ失敗でも回復できる。
     * 画面がエラーを知る時点でskipFailedSong()は次の曲を再生しているので、画面は閉じない。
     *
     * 回復後の再生まで待ってから確かめるので、retryが終わるまで画面に閉じる時間を十分与えている。
     */
    @Test
    fun staysOnThePlayerScreenWhenTheRetryHasAnotherSong() {
        showPlayerScreen()

        val errored = errorLatch()

        start(listOf(missingSong(), realSong))

        assertTrue("the missing song never raised an error", errored.await(timeoutMs, TimeUnit.MILLISECONDS))
        awaitPlaying()

        assertEquals("the screen left although the retry had another song to play", 0, awaitBack(settleMs))
    }

    /**
     * プロセスが終了した後は、サービスに接続する前に画面が復元され、接続してもキューは空のまま。
     * 接続するまでは空かどうかわからないので閉じず、接続したら1回だけ閉じる。
     *
     * アプリのPlaybackControllerはsetUpで接続済みなので、新しいプロセスの代わりに未接続のものを作って渡す。
     */
    @Test
    fun leavesTheRestoredPlayerScreenOnceConnectedToAnEmptyQueue() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val controller = PlaybackController(context)
        val viewModel = PlayerViewModel(context as Application, controller)

        try {
            composeTestRule.setContent {
                CompositionLocalProvider(LocalNavigator provides navigator) {
                    PlayerScreen(viewModel)
                }
            }

            assertEquals("the screen left before it knew whether the queue was empty", 0, awaitBack(settleMs))

            instrumentation.runOnMainSync { controller.connect() }

            assertEquals("the restored screen did not leave exactly once", 1, awaitBack(timeoutMs))

            // 空のまま状態が変わっても、もう一度閉じようとはしない。
            instrumentation.runOnMainSync { controller.changeShuffle() }
            Thread.sleep(settleMs)
            instrumentation.runOnMainSync { controller.changeShuffle() }

            assertEquals("the screen left again when the empty player changed", 1, awaitBack(timeoutMs))
        } finally {
            instrumentation.runOnMainSync { controller.release() }
        }
    }

    /**
     * 曲を再生してから画面を表示し、描画が始まった状態にする。
     */
    private fun showPlayerScreen() {
        start(listOf(realSong))
        awaitPlaying()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalNavigator provides navigator) {
                PlayerScreen()
            }
        }

        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(realSong.name).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * MediaStoreに存在しえないidなので、開くとERROR_CODE_IO_FILE_NOT_FOUNDで失敗する。
     */
    private fun missingSong(): SongModel {
        return SongModel(SongId("999999998"), missingName, ArtistId(""), "", AlbumId(""), "", 0, "")
    }

    private fun errorLatch(): CountDownLatch {
        val latch = CountDownLatch(1)

        // songRemovedは購読前のイベントを残さないので、UNDISPATCHEDで直ちに購読し、
        // 続くstartより前に購読を始めておく。
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            errorScope.launch(start = CoroutineStart.UNDISPATCHED) {
                PlaybackController.from(context).songRemoved.first()
                latch.countDown()
            }
        }

        return latch
    }

    /**
     * ExoPlayerはメインルーパーで作るので、操作はすべてメインスレッドで行う。
     */
    private fun start(songs: List<SongModel>) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { PlaybackController.from(context).start(songs, 0) }
    }

    /**
     * [timeout]の間に画面が閉じようとした回数。
     * 1回目が届いたら、遅れて届く2回目も数えられるよう、そこから[settleMs]待つ。
     */
    private fun awaitBack(timeout: Long): Int {
        val deadline = SystemClock.uptimeMillis() + timeout

        while (SystemClock.uptimeMillis() < deadline) {
            if (navigator.backCount.get() > 0) {
                Thread.sleep(settleMs)
                break
            }

            Thread.sleep(pollMs)
        }

        composeTestRule.waitForIdle()

        return navigator.backCount.get()
    }

    private fun awaitPlaying() {
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        while (SystemClock.uptimeMillis() < deadline) {
            if (PlaybackController.from(context).state.value.isPlaying) return

            Thread.sleep(pollMs)
        }

        throw AssertionError("the song never started playing")
    }

    private fun awaitControllerConnected() {
        val controller = PlaybackController.from(context)
        var connected = false
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        InstrumentationRegistry.getInstrumentation().runOnMainSync { controller.connect() }

        while (!connected) {
            assertTrue("the controller never connected", SystemClock.uptimeMillis() < deadline)
            Thread.sleep(pollMs)
            InstrumentationRegistry.getInstrumentation().runOnMainSync { connected = controller.isConnected() }
        }
    }

    private fun grantPermission(permission: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, permission)
    }

    /**
     * 画面はキューが空になったイベントで閉じるので、backFromEvent()の呼び出しで判定する。
     * 2回呼ばれたこともわかるよう、フラグではなく回数を数える。
     */
    private class RecordingNavigator : INavigator {
        val backCount = AtomicInteger(0)

        override fun back() {}

        override fun backFromEvent() {
            backCount.incrementAndGet()
        }

        override fun navigate(route: String) {}

        override fun mainEdit() {}
        override fun artistDetail(id: ArtistId) {}
        override fun albumDetail(id: AlbumId) {}
        override fun favoriteArtistsEdit() {}
        override fun favoriteSongsEdit() {}
        override fun playlistsEdit() {}
        override fun playlistDetail(id: PlaylistId) {}
        override fun playlistDetailEdit(id: PlaylistId) {}
        override fun player() {}
    }
}
