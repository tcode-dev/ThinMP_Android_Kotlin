package dev.tcode.thinmp.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import dev.tcode.thinmp.model.media.ArtistModel
import dev.tcode.thinmp.model.media.valueObject.ArtistId

/**
 * [uri]はテストで問い合わせの失敗を起こすためだけに差し替える。
 */
class ArtistRepository(context: Context, uri: Uri = MediaStore.Audio.Artists.EXTERNAL_CONTENT_URI) : MediaStoreRepository<ArtistModel>(
    context, uri, arrayOf(
        MediaStore.Audio.Artists._ID,
        MediaStore.Audio.Artists.ARTIST,
        MediaStore.Audio.Artists.NUMBER_OF_ALBUMS,
        MediaStore.Audio.Artists.NUMBER_OF_TRACKS
    )
) {
    suspend fun findAll(): List<ArtistModel> {
        return getList(sortOrder = MediaStore.Audio.Artists.ARTIST + " COLLATE NOCASE ASC")
    }

    suspend fun findById(artistId: ArtistId): ArtistModel? {
        return get(MediaStore.Audio.Media._ID + " = ?", arrayOf(artistId.id))
    }

    suspend fun findByIds(artistIds: List<ArtistId>): List<ArtistModel> {
        return getListByIds(MediaStore.Audio.Media._ID, artistIds.map { it.id })
    }

    private fun getId(cursor: Cursor): ArtistId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Artists._ID)) ?: ""

        return ArtistId(id)
    }

    private fun getArtistName(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)) ?: ""
    }

    private fun getNumberOfAlbums(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Artists.NUMBER_OF_ALBUMS)) ?: ""
    }

    private fun getNumberOfTracks(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Artists.NUMBER_OF_TRACKS)) ?: ""
    }

    private fun getArtist(cursor: Cursor): ArtistModel {
        return ArtistModel(
            getId(cursor),
            getArtistName(cursor),
            getNumberOfAlbums(cursor),
            getNumberOfTracks(cursor),
        )
    }

    override fun fetch(cursor: Cursor): ArtistModel {
        return getArtist(cursor)
    }
}
