package dev.tcode.thinmp.repository.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import dev.tcode.thinmp.constant.SqliteConstant
import dev.tcode.thinmp.model.room.PlaylistSongEntity

@Dao
interface PlaylistSongDao {
    @Query("SELECT * FROM playlist_songs WHERE playlist_id = :playlistId ORDER BY position")
    suspend fun findByPlaylistId(playlistId: String): List<PlaylistSongEntity>

    /**
     * その曲が登録されているプレイリスト。
     * song_idだけで絞り込むので、playlist_songsはsong_idにインデックスを持つ。
     */
    @Query("SELECT playlist_id FROM playlist_songs WHERE song_id = :songId")
    suspend fun findPlaylistIdsBySongId(songId: String): List<String>

    @Query("SELECT COALESCE(MAX(position), 0) FROM playlist_songs WHERE playlist_id = :playlistId")
    suspend fun getMaxPosition(playlistId: String): Int

    /**
     * 登録済みの曲は主キーで重複になるが、IGNOREなので例外にならず、何もしない。
     * 戻り値は新しいrowidで、すでにあった場合は-1。
     * 例外が出ないので、書き込まなかったことは戻り値でしか分からない。
     * IGNOREは外部キーの違反には効かないので、存在しないプレイリストへの挿入は例外になる。
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: PlaylistSongEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_songs WHERE playlist_id = :playlistId AND song_id IN (:songIds)")
    suspend fun deleteByPlaylistIdAndSongIdsChunk(playlistId: String, songIds: List<String>)

    /**
     * FavoriteSongDao.deleteBySongIdsを参照。
     * playlistIdもホストパラメーターを1つ使うので、チャンクを1つ小さくする。
     */
    @Transaction
    suspend fun deleteByPlaylistIdAndSongIds(playlistId: String, songIds: List<String>) {
        songIds.chunked(SqliteConstant.MAX_VARIABLES - 1).forEach {
            deleteByPlaylistIdAndSongIdsChunk(playlistId, it)
        }
    }

    @Query("DELETE FROM playlist_songs WHERE playlist_id = :playlistId")
    suspend fun deleteByPlaylistId(playlistId: String)

    /**
     * positionの最大値の取得と挿入を1つのトランザクションで行う。
     * 別々にすると、同時に追加したときに同じpositionが付いてしまう。
     * 戻り値はinsertと同じ。
     */
    @Transaction
    suspend fun insertAtEnd(playlistId: String, songId: String): Long {
        return insert(PlaylistSongEntity(playlistId = playlistId, songId = songId, position = getMaxPosition(playlistId) + 1))
    }

    /**
     * プレイリストの曲をsongIdsの順に入れ替える。
     * 重複したidは2つ目以降がIGNOREで捨てられ、positionが飛ぶだけで順序は保たれる。
     */
    @Transaction
    suspend fun replaceByPlaylistId(playlistId: String, songIds: List<String>) {
        deleteByPlaylistId(playlistId)
        insertAll(songIds.mapIndexed { index, songId ->
            PlaylistSongEntity(playlistId = playlistId, songId = songId, position = index + 1)
        })
    }
}
