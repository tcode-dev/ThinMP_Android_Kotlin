package dev.tcode.thinmp.repository

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.model.media.valueObject.SongId

/**
 * [uri]はテストで問い合わせの失敗を起こすためだけに差し替える。
 */
class SongRepository(context: Context, uri: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI) : MediaStoreRepository<SongModel>(
    context, uri, arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST_ID,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.CD_TRACK_NUMBER
    )
) {
    /**
     * トラック番号が同じ曲や番号のない曲の順序が不定にならないように、最後は_IDで決める。
     */
    private val trackSortOrder =
        "${numberSortOrder(MediaStore.Audio.Media.DISC_NUMBER)}, ${numberSortOrder(MediaStore.Audio.Media.CD_TRACK_NUMBER)}, ${MediaStore.Audio.Media._ID} ASC"

    suspend fun findById(songId: SongId): SongModel? {
        return get(MediaStore.Audio.Media._ID + " = ? AND " + MediaStore.Audio.Media.IS_MUSIC + " = 1", arrayOf(songId.id))
    }

    suspend fun findByIds(songIds: List<SongId>): List<SongModel> {
        return getListByIds(MediaStore.Audio.Media._ID, songIds.map { it.id }, MediaStore.Audio.Media.IS_MUSIC + " = 1")
    }

    /**
     * 同じ名前の別のアルバムの曲が混ざらないように、ALBUMの後にALBUM_IDで並べる。
     */
    suspend fun findByArtistId(artistId: ArtistId): List<SongModel> {
        return getList(
            MediaStore.Audio.Media.ARTIST_ID + " = ? AND " + MediaStore.Audio.Media.IS_MUSIC + " = 1",
            arrayOf(artistId.id),
            "${MediaStore.Audio.Media.ALBUM} COLLATE NOCASE ASC, ${MediaStore.Audio.Media.ALBUM_ID} ASC, $trackSortOrder"
        )
    }

    suspend fun findByAlbumId(albumId: AlbumId): List<SongModel> {
        return getList(
            MediaStore.Audio.Media.ALBUM_ID + " = ? AND " + MediaStore.Audio.Media.IS_MUSIC + " = 1",
            arrayOf(albumId.id),
            trackSortOrder
        )
    }

    /**
     * 最近追加された曲を含むアルバムから順に、アルバムごとに1曲ずつ、最大[limit]件返す。
     * アルバムのテーブルには追加日時がないので、曲の追加日時で判断する。
     *
     * グループ化と件数の制限はSQLで行う(MediaStoreはQUERY_ARG_SQL_GROUP_BYに対応している)ので、
     * 全曲を取得してから絞り込む必要はない。
     *
     * GROUP BYで素のdate_addedを使うと、グループ内のどの行の値になるかは不定なので、
     * MAX()でアルバム内で最も新しい曲の日時を使う。
     */
    suspend fun findRecentlyAddedByAlbum(limit: Int): List<SongModel> {
        val bundle = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, MediaStore.Audio.Media.IS_MUSIC + " = 1")
            putString(ContentResolver.QUERY_ARG_SQL_GROUP_BY, MediaStore.Audio.Media.ALBUM_ID)
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "MAX(${MediaStore.Audio.Media.DATE_ADDED}) DESC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
        }

        return getList(bundle)
    }

    suspend fun findAll(): List<SongModel> {
        return getList(
            MediaStore.Audio.Media.IS_MUSIC + " = 1",
            null,
            MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC"
        )
    }

    /**
     * ディスク番号とトラック番号の列にはタグの値が入り、"3/12"のように全体の数を含むことがある。
     * 文字列のまま比べると"10"が"2"より前になるので、先頭の数値で比べる。
     */
    private fun numberSortOrder(column: String): String {
        return "CASE " +
                "WHEN $column LIKE '%/%' THEN " +
                "CAST(SUBSTR($column, 0, INSTR($column, '/')) AS INTEGER) " +
                "ELSE " +
                "CAST($column AS INTEGER) " +
                "END ASC"
    }

    private fun getId(cursor: Cursor): SongId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)) ?: ""

        return SongId(id)
    }

    private fun getTitle(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)) ?: ""
    }

    private fun getArtistId(cursor: Cursor): ArtistId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)) ?: ""

        return ArtistId(id)
    }

    private fun getArtistName(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)) ?: ""
    }

    private fun getAlbumId(cursor: Cursor): AlbumId {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)) ?: ""

        return AlbumId(id)
    }

    private fun getAlbumName(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)) ?: ""
    }

    private fun getDuration(cursor: Cursor): Int {
        return cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION))
    }

    private fun getTrackNumber(cursor: Cursor): String {
        return cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.CD_TRACK_NUMBER)) ?: ""
    }

    private fun getSong(cursor: Cursor): SongModel {
        return SongModel(
            getId(cursor),
            getTitle(cursor),
            getArtistId(cursor),
            getArtistName(cursor),
            getAlbumId(cursor),
            getAlbumName(cursor),
            getDuration(cursor),
            getTrackNumber(cursor)
        )
    }

    override fun fetch(cursor: Cursor): SongModel {
        return getSong(cursor)
    }
}
