package dev.tcode.thinmp.view.playlist

import android.app.Application
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.repository.PlaylistRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * プレイリストが1つもないとき、ポップアップは一覧ではなく作成フォームを出す。
 * 戻る一覧がないので、キャンセルはポップアップを閉じなければならない。
 *
 * ポップアップは自分でPlaylistsViewModelを作るので、インメモリではなくアプリのデータベースを使い、
 * テストの前後でプレイリストを消す。
 * 曲idをMediaStoreで引くことはないので、音声ファイルは要らない。
 */
@RunWith(AndroidJUnit4::class)
class PlaylistRegisterPopupEmptyTest {
    private val timeoutMs = 10_000L
    private val songId = SongId("1")

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var doneText: String
    private lateinit var cancelText: String

    @Before
    fun setUp() = runBlocking {
        val application: Application = ApplicationProvider.getApplicationContext()

        doneText = application.getString(R.string.done)
        cancelText = application.getString(R.string.cancel)
        clear()
    }

    @After
    fun tearDown() = runBlocking {
        clear()
    }

    @Test
    fun cancelClosesThePopupWhenThereAreNoPlaylists() {
        var closed = false

        composeTestRule.setContent {
            PlaylistRegisterPopupView(songId, callback = { closed = true })
        }
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(doneText).fetchSemanticsNodes().isNotEmpty() }

        composeTestRule.onNodeWithText(cancelText).performClick()
        composeTestRule.waitForIdle()

        assertTrue(closed)
    }

    private suspend fun clear() {
        val repository = PlaylistRepository()

        repository.findAll().forEach { repository.delete(PlaylistId(it.id)) }
    }
}
