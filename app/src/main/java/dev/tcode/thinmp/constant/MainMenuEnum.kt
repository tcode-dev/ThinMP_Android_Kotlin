package dev.tcode.thinmp.constant

import android.content.Context
import androidx.compose.runtime.Immutable
import dev.tcode.thinmp.R
import dev.tcode.thinmp.config.ConfigStore

@Immutable
data class MainMenuItem(
    val id: Int,
    val route: String,
    val configKey: String,
    val visibility: Boolean
)

/**
 * configKeyは表示の設定を保存するDataStoreのキーで、routeとは別に固定の名前を持たせる。
 * ルートの名前を変えても、保存した設定が黙って既定値に戻らないようにするためだ。
 * configKeyを変えると保存した設定が読めなくなるので、変えないこと。
 */
enum class MainMenuEnum(val route: String, val configKey: String, val id: Int) {
    ARTISTS(NavConstant.ARTISTS, "mainMenuArtists", R.string.artists),
    ALBUMS(NavConstant.ALBUMS, "mainMenuAlbums", R.string.albums),
    SONGS(NavConstant.SONGS, "mainMenuSongs", R.string.songs),
    FAVORITE_ARTISTS(NavConstant.FAVORITE_ARTISTS, "mainMenuFavoriteArtists", R.string.favorite_artists),
    FAVORITE_SONGS(NavConstant.FAVORITE_SONGS, "mainMenuFavoriteSongs", R.string.favorite_songs),
    PLAYLISTS(NavConstant.PLAYLISTS, "mainMenuPlaylists", R.string.playlists);

    companion object {
        suspend fun getList(context: Context): List<MainMenuItem> {
            val config = ConfigStore(context)

            return MainMenuEnum.entries.map {
                MainMenuItem(it.id, it.route, it.configKey, config.getMainMenuVisibility(it.configKey))
            }
        }
    }
}
