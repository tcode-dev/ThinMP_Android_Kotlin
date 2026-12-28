package dev.tcode.thinmp.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.config.ConfigStore
import dev.tcode.thinmp.config.RepeatState
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * onCreate()はDataStoreの読み込みを待たず、保存値は後からプレーヤーに反映される。
 * それが既定値のままにならないことを確かめる。
 *
 * MediaControllerでバインドするだけなので、再生もstartForeground()も起きず、音声ファイルも要らない。
 */
@RunWith(AndroidJUnit4::class)
class MusicServiceConfigLoadTest {
    private val timeoutMs = 15_000L

    private lateinit var context: Context
    private lateinit var config: ConfigStore
    private var controller: MediaController? = null

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        config = ConfigStore(context)

        MusicServiceWatcher.stopAndAwait(context, timeoutMs)
        resetConfig()
    }

    @After
    fun tearDown() = runBlocking {
        unbind()
        resetConfig()
    }

    @Test
    fun theStoredValuesAreAppliedWhenNothingIsTapped() = runBlocking {
        config.saveRepeat(RepeatState.ONE)
        config.saveShuffle(true)

        val controller = connect()

        await("the stored repeat was never applied") { onMain { controller.repeatMode } == Player.REPEAT_MODE_ONE }
        await("the stored shuffle was never applied") { onMain { controller.shuffleModeEnabled } }
    }

    /**
     * 変えた直後にサービスが破棄されても、保存は最後まで終わらなければならない。
     * 書き込みが破棄より先に終わることもあるので、繰り返して確かめる。
     */
    @Test
    fun aChangeIsSavedEvenIfTheServiceIsDestroyedRightAway() = runBlocking {
        repeat(30) {
            val repeatState = if (it % 2 == 0) RepeatState.ALL else RepeatState.ONE
            val controller = connect()

            onMain { controller.repeatMode = repeatState.toRepeatMode() }
            unbind()

            withTimeoutOrNull(1_000) { while (config.getRepeat() != repeatState) delay(20) }
            assertEquals("the repeat mode was lost at round $it", repeatState, config.getRepeat())
        }
    }

    private suspend fun resetConfig() {
        config.saveRepeat(RepeatState.OFF)
        config.saveShuffle(false)
    }

    /**
     * コントローラーはメインルーパーで作る。
     */
    private fun connect(): MediaController {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = onMain { MediaController.Builder(context, token).buildAsync() }

        val controller = future.get(timeoutMs, TimeUnit.MILLISECONDS)

        this.controller = controller

        return controller
    }

    /**
     * 接続の解放だけでなく、サービスの破棄まで待つ。
     * 待たないと、次の接続に破棄途中の古いインスタンス(設定を読み込み済み)が応答してしまう。
     */
    private fun unbind() {
        val controller = this.controller ?: return

        this.controller = null
        onMain { controller.release() }
        MusicServiceWatcher.stopAndAwait(context, timeoutMs)
    }

    private suspend fun await(message: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs

        while (!condition()) {
            assertTrue(message, System.currentTimeMillis() < deadline)
            delay(20)
        }
    }

    /**
     * フィールドはサービスのメインスレッドのコルーチンが書くので、読むのもメインスレッドで行う。
     */
    private fun <T> onMain(block: () -> T): T {
        var result: T? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync { result = block() }

        @Suppress("UNCHECKED_CAST")
        return result as T
    }
}
