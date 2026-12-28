package dev.tcode.thinmp.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import dev.tcode.thinmp.model.media.AlbumModel
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId

/**
 * [uri]はテストで問い合わせの失敗を起こすためだけに差し替える。
 */
class AlbumRepository(context: Context, uri: Uri = MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI) : MediaStoreRepository<AlbumModel>(
    context, uri, arrayOf(MediaStore.Audio.Albums._ID, MediaStore.Audio.Albums.ALBUM, MediaStore.Audio.Media.ARTIST_ID, MediaStore.Audio.Albums.ARTIST)
) {
    /**
     * 同じ名前のアルバムの順序が不定にならないように、最後は_IDで決める。
     */
    private val albumSortOrder = "${MediaStore.Audio.Albums.ALBUM} COLLATE NOCASE ASC, ${MediaStore.Audio.Albums._ID} ASC"

    suspend fun findAll(): List<AlbumModel> {
        return getList(sortOrder = albumSortOrder)
    }

    suspend fun findById(albumId: AlbumId): AlbumModel? {
        return get(MediaStore.Audio.Albums._ID + " = ?", arrayOf(albumId.id))
    }

    suspend fun findByIds(albumIds: List<AlbumId>): List<AlbumModel> {
        return getListByIds(MediaStore.Audio.Albums._ID, albumIds.map { it.id })
    }

    suspend fun findByArtistId(artistId: ArtistId): List<AlbumModel> {
        return getList(
            MediaStore.Audio.Media.ARTIST_ID + " = ?",
            arrayOf(artistId.id),
            albumSortOrder
        )
    }

    private fun getId(cursor: Cursor): AlbumId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums._ID)) ?: ""

        return AlbumId(id)
    }

    private fun getArtistId(cursor: Cursor): ArtistId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)) ?: ""

        return ArtistId(id)
    }

    private fun getArtistName(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)) ?: ""
    }

    private fun getAlbumName(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums.ALBUM)) ?: ""
    }

    private fun getAlbum(cursor: Cursor): AlbumModel {
        return AlbumModel(
            getId(cursor),
            getAlbumName(cursor),
            getArtistId(cursor),
            getArtistName(cursor),
        )
    }

    override fun fetch(cursor: Cursor): AlbumModel {
        return getAlbum(cursor)
    }
}
