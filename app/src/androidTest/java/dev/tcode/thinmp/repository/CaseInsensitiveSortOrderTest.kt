package dev.tcode.thinmp.repository

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val PREFIX = "thinmp_test_case_"
private const val SHARED_ARTIST = "${PREFIX}shared"

/**
 * 曲、アルバム、アーティストの名前は、大文字と小文字を区別せずに並ぶ。
 * コードポイント順だと、大文字で始まるBananaが小文字で始まるappleより前になる。
 *
 * 挿入の順に並んで通ることがないよう、正しい順とは違う順で挿入する。
 *
 * 行はテストが挿入するので、端末に音声ファイルは要らない。
 */
@RunWith(AndroidJUnit4::class)
class CaseInsensitiveSortOrderTest {
    private val sorted = listOf("apple", "Banana", "cherry")
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, "android.permission.READ_MEDIA_AUDIO")
        deleteTracks()
    }

    @After
    fun tearDown() {
        deleteTracks()
    }

    @Test
    fun songsAreOrderedIgnoringCase() = runBlocking {
        insertTracks()

        assertEquals(sorted, names(SongRepository(context).findAll().map { it.name }))
    }

    @Test
    fun albumsAreOrderedIgnoringCase() = runBlocking {
        insertTracks()

        assertEquals(sorted, names(AlbumRepository(context).findAll().map { it.name }))
    }

    @Test
    fun artistsAreOrderedIgnoringCase() = runBlocking {
        insertTracks()

        assertEquals(sorted, names(ArtistRepository(context).findAll().map { it.name }))
    }

    @Test
    fun anArtistsAlbumsAndSongsAreOrderedByAlbumIgnoringCase() = runBlocking {
        insertTracks(SHARED_ARTIST)
        val artistId = SongRepository(context).findAll().first { it.name.startsWith(PREFIX) }.artistId

        assertEquals(sorted, names(AlbumRepository(context).findByArtistId(artistId).map { it.name }))
        assertEquals(sorted, names(SongRepository(context).findByArtistId(artistId).map { it.name }))
    }

    private fun names(names: List<String>): List<String> {
        return names.filter { it.startsWith(PREFIX) }.map { it.removePrefix(PREFIX) }
    }

    private fun insertTracks(artist: String? = null) {
        listOf("cherry", "Banana", "apple").forEach { name ->
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$PREFIX$name.mp3")
                put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.TITLE, "$PREFIX$name")
                put(MediaStore.Audio.Media.ARTIST, artist ?: "$PREFIX$name")
                put(MediaStore.Audio.Media.ALBUM, "$PREFIX$name")
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
            }

            context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        }
    }

    /**
     * 前回の実行がtearDownの前に止まっていても影響しないよう、挿入の前にも呼ぶ。
     */
    private fun deleteTracks() {
        context.contentResolver.delete(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "${MediaStore.Audio.Media.TITLE} LIKE ?", arrayOf("$PREFIX%")
        )
    }
}
