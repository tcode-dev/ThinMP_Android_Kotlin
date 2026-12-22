package dev.tcode.thinmp.config

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private const val PREFERENCES_NAME = "thinmp_preferences"
/**
 * リピートは名前で保存するので、RepeatStateの並び順を変えても保存した値の意味は変わらない。
 * ordinalのIntを入れていた"repeat"とは別のキーにしている。
 * DataStoreのキーは名前だけで比べるので、同じキーを文字列として読むとClassCastExceptionになるからだ。
 */
private const val PREFERENCES_REPEAT_KEY = "repeatState"
private const val PREFERENCES_SHUFFLE_KEY = "shuffle"
private const val PREFERENCES_SHORTCUT_KEY = "shortcut"
private const val PREFERENCES_RECENTLY_ALBUMS_KEY = "recentlyAlbums"

enum class RepeatState {
    OFF, ONE, ALL
}

/**
 * ファイルが壊れていたら空の設定で置き換え、既定値に戻す。
 * 置き換えないと、読むたびにCorruptionExceptionが投げられ、起動のたびにクラッシュする。
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * アクセサーはすべてsuspend。
 * 呼び出し元にはメインスレッド(MusicService.onCreate()、リピート・シャッフルのボタン)があり、
 * 保存はfsyncを伴うので、ブロックしてはいけない。
 *
 * withContext(Dispatchers.IO)で囲まないこと。
 * DataStoreは自前のディスパッチャーでファイルにアクセスする。
 */
class ConfigStore(private val context: Context) {
    suspend fun getRepeat(): RepeatState {
        val value = getString(PREFERENCES_REPEAT_KEY) ?: return RepeatState.OFF

        // 名前を変えたり値を消したりしたときは、読めない値が残るのでOFFとして扱う。
        return RepeatState.entries.find { it.name == value } ?: RepeatState.OFF
    }

    suspend fun saveRepeat(value: RepeatState) {
        saveString(PREFERENCES_REPEAT_KEY, value.name)
    }

    suspend fun getShuffle(): Boolean {
        return getBoolean(PREFERENCES_SHUFFLE_KEY) ?: false
    }

    suspend fun saveShuffle(value: Boolean) {
        saveBoolean(PREFERENCES_SHUFFLE_KEY, value)
    }

    suspend fun getMainMenuVisibility(key: String): Boolean {
        return getBoolean(key) ?: true
    }

    suspend fun saveMainMenuVisibility(key: String, value: Boolean) {
        saveBoolean(key, value)
    }

    suspend fun getShortcutVisibility(): Boolean {
        return getBoolean(PREFERENCES_SHORTCUT_KEY) ?: true
    }

    suspend fun saveShortcutVisibility(value: Boolean) {
        saveBoolean(PREFERENCES_SHORTCUT_KEY, value)
    }

    suspend fun getRecentlyAlbumsVisibility(): Boolean {
        return getBoolean(PREFERENCES_RECENTLY_ALBUMS_KEY) ?: true
    }

    suspend fun saveRecentlyAlbumsVisibility(value: Boolean) {
        saveBoolean(PREFERENCES_RECENTLY_ALBUMS_KEY, value)
    }

    private suspend fun getString(key: String): String? {
        val preferences = context.dataStore.data.first()
        val preferencesKey = stringPreferencesKey(key)

        return preferences[preferencesKey]
    }

    private suspend fun saveString(key: String, value: String) {
        val preferencesKey = stringPreferencesKey(key)

        context.dataStore.edit { preferences ->
            preferences[preferencesKey] = value
        }
    }

    private suspend fun getBoolean(key: String): Boolean? {
        val preferences = context.dataStore.data.first()
        val preferencesKey = booleanPreferencesKey(key)

        return preferences[preferencesKey]
    }

    private suspend fun saveBoolean(key: String, value: Boolean) {
        val preferencesKey = booleanPreferencesKey(key)

        context.dataStore.edit { preferences ->
            preferences[preferencesKey] = value
        }
    }
}
