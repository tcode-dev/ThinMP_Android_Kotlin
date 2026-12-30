package dev.tcode.thinmp.view.screen

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.tcode.thinmp.R
import dev.tcode.thinmp.view.collapsingTopAppBar.ColumnCollapsingTopAppBarView
import dev.tcode.thinmp.view.dropdownMenu.FavoriteSongDropdownMenuItemView
import dev.tcode.thinmp.view.dropdownMenu.PlaylistDropdownMenuItemView
import dev.tcode.thinmp.view.empty.EmptyLibraryView
import dev.tcode.thinmp.view.layout.CommonLayoutView
import dev.tcode.thinmp.view.row.DropdownMenuView
import dev.tcode.thinmp.view.row.MediaRowView
import dev.tcode.thinmp.view.util.CustomLifecycleEventObserver
import dev.tcode.thinmp.view.util.tapAndLongPress
import dev.tcode.thinmp.viewModel.SongsViewModel

@Composable
fun SongsScreen(viewModel: SongsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val isVisiblePlayer by viewModel.isVisiblePlayer.collectAsState()

    CustomLifecycleEventObserver(viewModel)

    CommonLayoutView(isVisiblePlayer) { showPlaylistRegisterPopup ->
        ColumnCollapsingTopAppBarView(stringResource(R.string.songs)) {
            if (uiState.loaded && uiState.songs.isEmpty()) {
                item {
                    EmptyLibraryView()
                }
            }
            items(uiState.songs, key = { it.id }) { song ->
                DropdownMenuView(dropdownContent = { callback ->
                    val callbackPlaylist = {
                        showPlaylistRegisterPopup(song.songId)
                        callback()
                    }
                    FavoriteSongDropdownMenuItemView(song.songId, callback)
                    PlaylistDropdownMenuItemView(callbackPlaylist)
                }) { callback ->
                    MediaRowView(song.name, song.artistName, song.getImageUri(), Modifier.tapAndLongPress(onLongPress = callback) { viewModel.start(song.songId) })
                }
            }
        }
    }
}