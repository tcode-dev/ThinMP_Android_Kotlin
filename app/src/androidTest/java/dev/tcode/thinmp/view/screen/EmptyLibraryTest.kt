package dev.tcode.thinmp.view.screen

import android.app.Application
import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.view.nav.INavigator
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.viewModel.AlbumsViewModel
import dev.tcode.thinmp.viewModel.ArtistsViewModel
import dev.tcode.thinmp.viewModel.MediaStoreFailure
import dev.tcode.thinmp.viewModel.SongsViewModel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 曲が1曲もないとき、曲、アルバム、アーティストの一覧はメッセージを出す。
 * 読み込みが終わるまでは空でも出さない。出すと、曲がある端末でも画面を開くたびに一瞬見える。
 *
 * 端末の曲はテストから消せないので、行を返さないプロバイダーをViewModelに渡す。
 */
@RunWith(AndroidJUnit4::class)
class EmptyLibraryTest {
    private val timeoutMs = 10_000L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val message = context.getString(R.string.library_empty)
    private val provider = FakeProvider()
    private val application = FakeApplication(context, provider)

    @After
    fun tearDown() {
        provider.release.countDown()
    }

    @Test
    fun songsShowTheMessageOnlyAfterLoading() {
        val viewModel = SongsViewModel(application, PlaybackController.from(context), MediaStoreFailure())

        assertMessageAppearsOnlyAfterLoading { SongsScreen(viewModel) }
    }

    @Test
    fun albumsShowTheMessageOnlyAfterLoading() {
        val viewModel = AlbumsViewModel(application, MediaStoreFailure())

        assertMessageAppearsOnlyAfterLoading { AlbumsScreen(viewModel) }
    }

    @Test
    fun artistsShowTheMessageOnlyAfterLoading() {
        val viewModel = ArtistsViewModel(application, MediaStoreFailure())

        assertMessageAppearsOnlyAfterLoading { ArtistsScreen(viewModel) }
    }

    @Test
    fun theMessageIsNotShownWhenThereIsARow() {
        provider.artistName = "thinmp_test_artist"
        provider.release.countDown()

        val viewModel = ArtistsViewModel(application, MediaStoreFailure())

        setContent { ArtistsScreen(viewModel) }

        awaitText("thinmp_test_artist")
        composeTestRule.onNodeWithText(message).assertDoesNotExist()
    }

    private fun assertMessageAppearsOnlyAfterLoading(screen: @Composable () -> Unit) {
        setContent(screen)

        // 問い合わせが始まっていて、まだ結果を返していない状態で確かめる。
        composeTestRule.waitUntil(timeoutMs) { provider.queried.count == 0L }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(message).assertDoesNotExist()

        provider.release.countDown()

        awaitText(message)
    }

    private fun setContent(screen: @Composable () -> Unit) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalNavigator provides NoNavigator) {
                screen()
            }
        }
    }

    private fun awaitText(text: String) {
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * [release]が開くまで問い合わせの結果を返さない。
     * [artistName]を入れると、その名前の行を1行返す。
     */
    private class FakeProvider : ContentProvider() {
        val queried = CountDownLatch(1)
        val release = CountDownLatch(1)

        @Volatile
        var artistName: String? = null

        override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor {
            queried.countDown()
            release.await(30, TimeUnit.SECONDS)

            val columns = projection ?: emptyArray()
            val cursor = MatrixCursor(columns)

            artistName?.let { name -> cursor.addRow(columns.map { if (it == "artist") name else "1" }) }

            return cursor
        }

        override fun onCreate(): Boolean = true
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0
    }

    private class FakeApplication(context: Context, provider: ContentProvider) : Application() {
        private val resolver = ContentResolver.wrap(provider)

        init {
            attachBaseContext(context)
        }

        override fun getContentResolver(): ContentResolver = resolver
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
