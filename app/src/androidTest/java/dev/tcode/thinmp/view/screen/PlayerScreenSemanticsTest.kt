package dev.tcode.thinmp.view.screen

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.assertHasAudio
import dev.tcode.thinmp.config.ConfigStore
import dev.tcode.thinmp.config.RepeatState
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.player.MusicService
import dev.tcode.thinmp.player.MusicServiceWatcher
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.player.next
import dev.tcode.thinmp.repository.SongRepository
import dev.tcode.thinmp.view.nav.INavigator
import dev.tcode.thinmp.view.nav.LocalNavigator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * シャッフルとリピートの状態、シークバーの説明は、見た目だけでなくセマンティクスにも出る。
 * TalkBackはセマンティクスしか読まないので、ないとオンかオフか、何のスライダーかがわからない。
 *
 * 端末に音声ファイルが1つ必要で、なければ失敗する(tools/push-test-audio.sh)。
 */
@RunWith(AndroidJUnit4::class)
class PlayerScreenSemanticsTest {
    private val timeoutMs = 15_000L
    private val pollMs = 50L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var application: Application

    @Before
    fun setUp() = runBlocking {
        application = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(application.packageName, "android.permission.READ_MEDIA_AUDIO")

        val songs = SongRepository(application).findAll()
        assertHasAudio(songs.size, 1)

        // サービスは起動時に設定を読むので、前のテストのサービスを止めてから戻す。
        MusicServiceWatcher.stopAndAwait(application, timeoutMs)
        resetConfig()
        awaitControllerConnected()

        // 画面はキューが空だと状態を反映しない。
        // テスト用の曲は2秒しかないので、開始と同じメインスレッドのターンで一時停止する。
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val controller = PlaybackController.from(application)

            controller.start(songs, 0)
            controller.pause()
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalNavigator provides NoNavigator) { PlayerScreen() }
        }
    }

    @After
    fun tearDown() = runBlocking {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { PlaybackController.from(application).release() }
        application.stopService(Intent(application, MusicService::class.java))
        resetConfig()
    }

    @Test
    fun shuffleTellsWhetherItIsOn() {
        composeTestRule.onNodeWithContentDescription(text(R.string.shuffle)).assertIsOff().performClick()

        await(R.string.shuffle, isOn())
    }

    @Test
    fun repeatTellsItsState() {
        await(R.string.repeat, hasStateDescription(text(R.string.repeat_off)))

        listOf(RepeatState.OFF.next(), RepeatState.OFF.next().next()).forEach { state ->
            composeTestRule.onNodeWithContentDescription(text(R.string.repeat)).performClick()

            val expected = if (state == RepeatState.ONE) R.string.repeat_one else R.string.repeat_all

            await(R.string.repeat, hasStateDescription(text(expected)))
        }
    }

    @Test
    fun seekBarTellsWhatItIs() {
        // 説明とスライダーの値が別のノードに分かれると、説明のないスライダーとして読まれる。
        composeTestRule.onNodeWithContentDescription(text(R.string.seek_bar)).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
    }

    private fun text(@StringRes id: Int): String = application.getString(id)

    private fun await(@StringRes description: Int, matcher: SemanticsMatcher) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodes(hasContentDescription(text(description)) and matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitControllerConnected() {
        val controller = PlaybackController.from(application)
        var connected = false
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        InstrumentationRegistry.getInstrumentation().runOnMainSync { controller.connect() }

        while (!connected) {
            assertTrue("the controller never connected", SystemClock.uptimeMillis() < deadline)
            Thread.sleep(pollMs)
            InstrumentationRegistry.getInstrumentation().runOnMainSync { connected = controller.isConnected() }
        }
    }

    private suspend fun resetConfig() {
        val config = ConfigStore(application)

        config.saveRepeat(RepeatState.OFF)
        config.saveShuffle(false)
    }

    private object NoNavigator : INavigator {
        override fun back() {}
        override fun backFromEvent() {}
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
