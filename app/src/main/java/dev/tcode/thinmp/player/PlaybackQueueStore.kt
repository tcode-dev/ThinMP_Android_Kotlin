package dev.tcode.thinmp.player

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.tcode.thinmp.model.media.valueObject.SongId

/**
 * data_extraction_rules.xmlが、この名前のファイルをバックアップから除いている。
 */
private const val PREFERENCES_NAME = "playback_queue"
private const val SEPARATOR = ","

private val SONG_IDS_KEY = stringPreferencesKey("songIds")
private val INDEX_KEY = intPreferencesKey("index")
private val POSITION_KEY = longPreferencesKey("positionMs")

/**
 * DataStoreは書くたびにファイル全体を書き直すので、設定とは別のファイルにする。
 */
private val Context.queueDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class StoredQueue(val songIds: List<SongId>, val index: Int, val positionMs: Long)

/**
 * サービスが破棄された後に再生を再開するための、最後のキュー。
 * 曲の情報はMediaStoreから読み直せるので、idだけを保存する。
 */
class PlaybackQueueStore(private val context: Context) {
    /**
     * 空のキューも保存する。
     * 残しておくと、再生できずに外した曲から再開してしまう。
     */
    suspend fun save(queue: StoredQueue) {
        context.queueDataStore.edit { preferences ->
            preferences[SONG_IDS_KEY] = queue.songIds.joinToString(SEPARATOR) { it.id }
            preferences[INDEX_KEY] = queue.index
            preferences[POSITION_KEY] = queue.positionMs
        }
    }

    /**
     * 保存したキューがないか、空ならnull。
     *
     * dataではなくupdateData()で読むのは、先に始めた書き込みが終わるのを待つためだ。
     * 値を変えないので、ファイルには書かない。
     */
    suspend fun load(): StoredQueue? {
        val preferences = context.queueDataStore.updateData { it }
        val songIds = preferences[SONG_IDS_KEY].orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }.map { SongId(it) }

        if (songIds.isEmpty()) return null

        return StoredQueue(songIds, preferences[INDEX_KEY] ?: 0, preferences[POSITION_KEY] ?: 0)
    }
}
