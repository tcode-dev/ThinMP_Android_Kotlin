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
import dev.tcode.thinmp.view.dropdownMenu.FavoriteArtistDropdownMenuItemView
import dev.tcode.thinmp.view.dropdownMenu.ShortcutDropdownMenuItemView
import dev.tcode.thinmp.view.empty.EmptyLibraryView
import dev.tcode.thinmp.view.layout.MiniPlayerLayoutView
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.view.row.DropdownMenuView
import dev.tcode.thinmp.view.row.PlainRowView
import dev.tcode.thinmp.view.util.CustomLifecycleEventObserver
import dev.tcode.thinmp.view.util.tapAndLongPress
import dev.tcode.thinmp.viewModel.ArtistsViewModel

@Composable
fun ArtistsScreen(viewModel: ArtistsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val navigator = LocalNavigator.current

    CustomLifecycleEventObserver(viewModel)

    MiniPlayerLayoutView {
        ColumnCollapsingTopAppBarView(stringResource(R.string.artists)) {
            if (uiState.loaded && uiState.artists.isEmpty()) {
                item {
                    EmptyLibraryView()
                }
            }
            items(uiState.artists, key = { it.id }) { artist ->
                DropdownMenuView(dropdownContent = { callback ->
                    FavoriteArtistDropdownMenuItemView(artist.artistId, callback)
                    ShortcutDropdownMenuItemView(artist.artistId, callback)
                }) { callback ->
                    PlainRowView(artist.name, Modifier.tapAndLongPress(onLongPress = callback) { navigator.artistDetail(artist.artistId) })
                }
            }
        }
    }
}