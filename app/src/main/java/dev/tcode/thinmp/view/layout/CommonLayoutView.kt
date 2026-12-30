package dev.tcode.thinmp.view.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.view.playlist.PlaylistRegisterPopupView
import dev.tcode.thinmp.view.util.SongIdSaver

@Composable
fun CommonLayoutView(isVisibleMiniPlayer: Boolean = true, content: @Composable ((showPlaylistRegisterPopup: (songId: SongId) -> Unit) -> Unit)) {
    // ポップアップは開いたときの曲を保持し、閉じている間はnullにする。
    val popupSongId = rememberSaveable(stateSaver = SongIdSaver) { mutableStateOf(null) }

    MiniPlayerLayoutView(isVisibleMiniPlayer) {
        content { songId -> popupSongId.value = songId }

        popupSongId.value?.let { songId ->
            PlaylistRegisterPopupView(songId, { popupSongId.value = null })
        }
    }
}
