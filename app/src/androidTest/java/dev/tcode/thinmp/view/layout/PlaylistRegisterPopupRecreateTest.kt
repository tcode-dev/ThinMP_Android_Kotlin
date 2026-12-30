package dev.tcode.thinmp.view.layout

import android.app.Application
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * ダークの切り替えなどでActivityが再生成されても、
 * プレイリストのポップアップは、開いた曲、作成フォーム、入力中の名前を保ったまま残る。
 *
 * ポップアップは自分でPlaylistsViewModelを作るので、インメモリではなくアプリのデータベースを使い、
 * テストの前後でプレイリストを消す。
 * ミニプレーヤーは出さず、曲idをMediaStoreで引くこともないので、音声ファイルは要らない。
 */
@RunWith(AndroidJUnit4::class)
class PlaylistRegisterPopupRecreateTest {
    private val timeoutMs = 10_000L
    private val existingName = "existing"
    private val newName = "popup"
    private val songId = SongId("1")

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var application: Application

    @Before
    fun setUp() = runBlocking {
        application = ApplicationProvider.getApplicationContext()
        clear()
        // 一覧から作成フォームに切り替えた状態も確かめるため、プレイリストを1つ用意する。
        PlaylistRepository().create(SongId("2"), existingName)
    }

    @After
    fun tearDown() = runBlocking {
        clear()
    }

    @Test
    fun keepsThePopupAndTheNameAfterTheActivityIsRecreated() {
        setContent()
        composeTestRule.onNodeWithText("open").performClick()
        awaitText(application.getString(R.string.create_playlist))
        composeTestRule.onNodeWithText(application.getString(R.string.create_playlist)).performClick()
        composeTestRule.onNode(hasSetTextAction()).performTextInput(newName)

        composeTestRule.activityRule.scenario.recreate()
        setContent()

        awaitText(newName)
        composeTestRule.onNodeWithText(application.getString(R.string.done)).performClick()

        composeTestRule.waitUntil(timeoutMs) { findSongIds(newName).isNotEmpty() }
        assertEquals(listOf(songId.id), findSongIds(newName))
    }

    /**
     * composeTestRule.setContent()は1つのテストで1回しか呼べないので、Activityに直接描く。
     */
    private fun setContent() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CommonLayoutView(isVisibleMiniPlayer = false) { showPlaylistRegisterPopup ->
                    Text("open", modifier = Modifier.clickable { showPlaylistRegisterPopup(songId) })
                }
            }
        }
    }

    private fun awaitText(text: String) {
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun findSongIds(name: String): List<String> = runBlocking {
        val repository = PlaylistRepository()
        val playlist = repository.findAll().firstOrNull { it.name == name } ?: return@runBlocking emptyList()

        repository.findSongsByPlaylistId(PlaylistId(playlist.id)).map { it.songId }
    }

    private suspend fun clear() {
        val repository = PlaylistRepository()

        repository.findAll().forEach { repository.delete(PlaylistId(it.id)) }
    }
}
