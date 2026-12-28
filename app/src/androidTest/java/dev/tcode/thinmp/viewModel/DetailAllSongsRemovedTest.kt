package dev.tcode.thinmp.viewModel

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.os.SystemClock
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.repository.SongRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val NAME = "thinmp_test_all_songs_removed"

/**
 * 詳細画面を開いている間に曲がすべて消えたら、読み込み直しで一覧が空になる。
 * このときMediaStoreからはアルバムやアーティストの行もなくなる。
 *
 * 行はテストが挿入するので、端末に音声ファイルは要らない。
 */
@RunWith(AndroidJUnit4::class)
class DetailAllSongsRemovedTest {
    private val timeoutMs = 15_000L
    private val pollMs = 50L

    private lateinit var context: Context
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, "android.permission.READ_MEDIA_AUDIO")
        deleteTrack()
    }

    @After
    fun tearDown() {
        onMain { store.clear() }
        deleteTrack()
    }

    @Test
    fun theAlbumDetailBecomesEmpty() {
        val song = insertTrack()
        val viewModel = onMain {
            create { AlbumDetailViewModel(it, SavedStateHandle(mapOf("id" to song.albumId.id)), PlaybackController.from(it), MediaStoreFailure()) }
        }
        await("the album was not loaded") { viewModel.uiState.value.songs.isNotEmpty() }

        deleteTrack()
        resume(viewModel)

        await("the removed song is still listed") { viewModel.uiState.value.songs.isEmpty() }
        assertEquals(NAME, viewModel.uiState.value.primaryText)
    }

    @Test
    fun theArtistDetailBecomesEmpty() {
        val song = insertTrack()
        val viewModel = onMain {
            create { ArtistDetailViewModel(it, SavedStateHandle(mapOf("id" to song.artistId.id)), PlaybackController.from(it), MediaStoreFailure()) }
        }
        await("the artist was not loaded") { viewModel.uiState.value.songs.isNotEmpty() }

        deleteTrack()
        resume(viewModel)

        await("the removed song is still listed") { viewModel.uiState.value.songs.isEmpty() }
        val state = viewModel.uiState.value
        assertTrue("the removed album is still listed", state.albums.isEmpty())
        assertEquals(NAME, state.primaryText)
        assertEquals("0 albums, 0 songs", state.secondaryText)
    }

    /**
     * 最初のonResume()では読み込まないので、2回呼んで画面に戻ったときと同じにする。
     */
    private fun resume(viewModel: SongListViewModel) {
        onMain {
            viewModel.onResume()
            viewModel.onResume()
        }
    }

    private inline fun <reified T : ViewModel> create(crossinline build: (Application) -> T): T {
        val factory = viewModelFactory { initializer { build(context as Application) } }

        return ViewModelProvider(store, factory)[T::class.java]
    }

    private fun insertTrack(): SongModel {
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "$NAME.mp3")
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/")
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
            put(MediaStore.Audio.Media.TITLE, NAME)
            put(MediaStore.Audio.Media.ARTIST, NAME)
            put(MediaStore.Audio.Media.ALBUM, NAME)
            put(MediaStore.Audio.Media.IS_MUSIC, 1)
        }

        context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)

        return runBlocking { SongRepository(context).findAll() }.first { it.name == NAME }
    }

    /**
     * 前回の実行がtearDownの前に止まっていても影響しないよう、挿入の前にも呼ぶ。
     */
    private fun deleteTrack() {
        context.contentResolver.delete(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "${MediaStore.Audio.Media.TITLE} = ?", arrayOf(NAME))
    }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs

        while (!condition()) {
            assertTrue(message, SystemClock.uptimeMillis() < deadline)
            Thread.sleep(pollMs)
        }
    }

    private fun <T> onMain(block: () -> T): T {
        var result: T? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync { result = block() }

        @Suppress("UNCHECKED_CAST")
        return result as T
    }
}
