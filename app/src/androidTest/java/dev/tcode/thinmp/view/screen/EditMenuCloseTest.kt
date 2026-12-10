package dev.tcode.thinmp.view.screen

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.constant.StyleConstant
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.view.nav.INavigator
import dev.tcode.thinmp.view.nav.LocalNavigator
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * トップバーのメニューで編集を押すと、編集画面に遷移し、メニューも閉じる。
 * 閉じないと、遷移のアニメーションの間ずっとメニューが残る。
 *
 * 遷移すると画面ごとメニューが消えて見分けられないので、Navigatorは呼ばれたことを記録するだけにする。
 */
@RunWith(AndroidJUnit4::class)
class EditMenuCloseTest {
    private val timeoutMs = 10_000L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private val navigator = RecordingNavigator()
    private lateinit var edit: String

    @Before
    fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()

        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(application.packageName, "android.permission.READ_MEDIA_AUDIO")
        edit = application.getString(R.string.edit)
    }

    @Test
    fun main() = assertMenuCloses("mainEdit") { MainScreen() }

    @Test
    fun playlistDetail() = assertMenuCloses("playlistDetailEdit") { PlaylistDetailScreen(PlaylistId("edit_menu_close_test")) }

    @Test
    fun favoriteArtists() = assertMenuCloses("favoriteArtistsEdit") { FavoriteArtistsScreen() }

    @Test
    fun favoriteSongs() = assertMenuCloses("favoriteSongsEdit") { FavoriteSongsScreen() }

    @Test
    fun playlists() = assertMenuCloses("playlistsEdit") { PlaylistsScreen() }

    private fun assertMenuCloses(destination: String, screen: @Composable () -> Unit) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalNavigator provides navigator) { screen() }
        }

        openMenu()
        awaitEdit(present = true)
        composeTestRule.onNodeWithText(edit).performClick()
        awaitEdit(present = false)

        assertEquals(listOf(destination), navigator.destinations)
    }

    /**
     * メニューのボタンには文字も説明もないので、ボタンの大きさの要素のうち、いちばん上の段の右端にあるものを選ぶ。
     */
    private fun openMenu() {
        val buttonPx = StyleConstant.BUTTON_SIZE * composeTestRule.density.density
        val button = composeTestRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.size.width <= buttonPx + 1 }
            .minWith(compareBy({ it.positionInRoot.y }, { -it.positionInRoot.x }))

        composeTestRule.onNode(SemanticsMatcher("menu button") { it.id == button.id }).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun awaitEdit(present: Boolean) {
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(edit).fetchSemanticsNodes().isNotEmpty() == present }
    }

    private class RecordingNavigator : INavigator {
        val destinations = mutableListOf<String>()

        override fun back() {}
        override fun backFromEvent() {}
        override fun navigate(route: String) {}
        override fun mainEdit() {
            destinations.add("mainEdit")
        }
        override fun artistDetail(id: ArtistId) {}
        override fun albumDetail(id: AlbumId) {}
        override fun favoriteArtistsEdit() {
            destinations.add("favoriteArtistsEdit")
        }
        override fun favoriteSongsEdit() {
            destinations.add("favoriteSongsEdit")
        }
        override fun playlistsEdit() {
            destinations.add("playlistsEdit")
        }
        override fun playlistDetail(id: PlaylistId) {}
        override fun playlistDetailEdit(id: PlaylistId) {
            destinations.add("playlistDetailEdit")
        }
        override fun player() {}
    }
}
