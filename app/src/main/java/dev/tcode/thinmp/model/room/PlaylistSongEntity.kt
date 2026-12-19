package dev.tcode.thinmp.model.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * 同じ曲は1つのプレイリストに1回だけなので、(playlist_id, song_id)をそのまま主キーにする。
 * これで重複登録が防がれ、主キーのインデックスの先頭がplaylist_idなので、
 * プレイリストで絞り込むクエリと外部キーの検査にも使える。
 *
 * `findPlaylistIdsBySongId`は`song_id`だけで絞り込むが、主キーのインデックスは使えないので、
 * `song_id`に別のインデックスを付ける。
 *
 * プレイリストを削除すると、外部キーのCASCADEでその曲の行も消える。
 * 曲順はpositionで持つ(理由はFavoriteSongEntityを参照)。
 */
@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlist_id", "song_id"],
    indices = [Index(value = ["song_id"])],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaylistSongEntity(
    @ColumnInfo(name = "playlist_id")
    val playlistId: String = "",
    @ColumnInfo(name = "song_id")
    val songId: String = "",
    val position: Int = 0
)
