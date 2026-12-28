package dev.tcode.thinmp.view.playlist

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.repository.PlaylistRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * その曲がすでに入っているプレイリストには追加できないので、ポップアップは登録済みと表示し、
 * タップできないようにする。
 * そうしないと他の行と同じに見え、タップしても何も起きずに閉じるだけになる。
 *
 * タップが効いたかどうかはポップアップが閉じるかで判断する。
 * 行のタップは曲を追加してからコールバックを呼ぶが、重複は主キーで無視されるので、
 * 書き込みの有無では判断できない。
 *
 * ポップアップは自分でPlaylistsViewModelを作るので、インメモリではなくアプリのデータベースを使い、
 * テストの前後でプレイリストを消す。
 * 曲idをMediaStoreで引くことはないので、音声ファイルは要らない。
 */
@RunWith(AndroidJUnit4::class)
class PlaylistRegisterPopupRegisteredTest {
    private val timeoutMs = 10_000L
    private val registeredName = "registered"
    private val otherName = "other"
    private val songId = SongId("1")
    private val otherSongId = SongId("2")

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var application: Application
    private lateinit var registeredText: String

    @Before
    fun setUp() = runBlocking {
        application = ApplicationProvider.getApplicationContext()
        registeredText = application.getString(R.string.already_added)
        clear()
        // create()は曲を1つ入れて作るので、1つ目はsongIdを含むプレイリスト、2つ目は含まないプレイリストになる。
        val repository = PlaylistRepository()
        repository.create(songId, registeredName)
        repository.create(otherSongId, otherName)
    }

    @After
    fun tearDown() = runBlocking {
        clear()
    }

    @Test
    fun marksThePlaylistTheSongIsAlreadyIn() {
        showPopup()

        awaitRegisteredMark()

        composeTestRule.onNodeWithText(registeredText).assertExists()
    }

    @Test
    fun doesNotRespondToATapOnThePlaylistTheSongIsAlreadyIn() {
        var closed = false

        showPopup { closed = true }

        awaitRegisteredMark()

        composeTestRule.onNodeWithText(registeredName).performClick()
        composeTestRule.waitForIdle()

        assertFalse(closed)
    }

    /**
     * 印が付く前にタップすると、入っていないプレイリストに誤って印が付いていても押せてしまうので、印を待ってからタップする。
     * 書き込みはviewModelScopeで行い、コールバックはその完了を待たないので、データベースに入るまで待つ。
     */
    @Test
    fun stillAddsToAPlaylistTheSongIsNotIn() {
        var closed = false

        showPopup { closed = true }

        awaitRegisteredMark()

        composeTestRule.onNodeWithText(otherName).performClick()
        composeTestRule.waitForIdle()

        assertTrue(closed)

        val repository = PlaylistRepository()
        val otherId = runBlocking { repository.findAll().single { it.name == otherName }.id }

        composeTestRule.waitUntil(timeoutMs) {
            runBlocking { repository.findPlaylistIdsBySongId(songId) }.contains(PlaylistId(otherId))
        }
    }

    /**
     * ViewModelは画面に残るので、別の曲で開き直すと、読み込みが終わるまで前の曲の結果が入っている。
     * その間に前の曲の印を出すと、今の曲が入っていないプレイリストが押せなくなる。
     *
     * 読み込みはRoomのスレッドで行うので、フレームを1つだけ進めれば、その時点ではまだ終わっていない。
     * 曲を切り替えた最初のフレームで印がないことを確かめる。
     */
    @Test
    fun doesNotShowThePreviousSongsMarkWhenReopenedForAnotherSong() {
        val popupSongId = mutableStateOf(songId)
        var closed = false

        composeTestRule.setContent {
            PlaylistRegisterPopupView(popupSongId.value, callback = { closed = true })
        }
        awaitRegisteredMark()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread { popupSongId.value = otherSongId }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithText(registeredText).assertDoesNotExist()

        // 読み込みが終われば、今の曲が入っているプレイリストに印が付き、押せなくなる。
        composeTestRule.mainClock.autoAdvance = true
        awaitRegisteredMark()

        assertEquals(1, composeTestRule.onAllNodesWithText(registeredText).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText(otherName).performClick()
        composeTestRule.waitForIdle()

        assertFalse(closed)
    }

    /**
     * 一覧の上の「プレイリストを作成」と「キャンセル」は、48dp四方以上のボタンになる。
     */
    @Test
    fun buttonsAboveTheListAreLargeEnoughToTap() {
        showPopup()

        listOf(R.string.create_playlist, R.string.cancel).forEach {
            composeTestRule.onNodeWithText(application.getString(it))
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    private fun showPopup(callback: () -> Unit = {}) {
        composeTestRule.setContent {
            PlaylistRegisterPopupView(songId, callback = callback)
        }

        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(otherName).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * 登録済みかどうかは一覧とは別に読み込むので、一覧が先に表示され、印は後から付く。
     * 印が付いてからタップしなければならない。
     */
    private fun awaitRegisteredMark() {
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(registeredText).fetchSemanticsNodes().isNotEmpty() }
    }

    private suspend fun clear() {
        val repository = PlaylistRepository()

        repository.findAll().forEach { repository.delete(PlaylistId(it.id)) }
    }
}
