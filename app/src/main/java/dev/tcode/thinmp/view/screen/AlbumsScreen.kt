package dev.tcode.thinmp.view.screen

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.tcode.thinmp.R
import dev.tcode.thinmp.view.cell.AlbumCellView
import dev.tcode.thinmp.view.cell.GridCellView
import dev.tcode.thinmp.view.collapsingTopAppBar.GridCollapsingTopAppBarView
import dev.tcode.thinmp.view.dropdownMenu.ShortcutDropdownMenuItemView
import dev.tcode.thinmp.view.empty.EmptyLibraryView
import dev.tcode.thinmp.view.layout.MiniPlayerLayoutView
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.view.row.DropdownMenuView
import dev.tcode.thinmp.view.util.CustomGridCellsFixed
import dev.tcode.thinmp.view.util.CustomLifecycleEventObserver
import dev.tcode.thinmp.view.util.gridSpanCount
import dev.tcode.thinmp.view.util.tapAndLongPress
import dev.tcode.thinmp.viewModel.AlbumsViewModel

@Composable
fun AlbumsScreen(viewModel: AlbumsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val navigator = LocalNavigator.current
    val spanCount: Int = gridSpanCount()

    CustomLifecycleEventObserver(viewModel)

    MiniPlayerLayoutView {
        GridCollapsingTopAppBarView(title = stringResource(R.string.albums), columns = CustomGridCellsFixed(spanCount), spanCount) {
            if (uiState.loaded && uiState.albums.isEmpty()) {
                item(span = { GridItemSpan(spanCount) }) {
                    EmptyLibraryView()
                }
            }
            itemsIndexed(uiState.albums, key = { _, album -> album.id }) { index, album ->
                DropdownMenuView(dropdownContent = { callback ->
                    ShortcutDropdownMenuItemView(album.albumId, callback)
                }) { callback ->
                    GridCellView(index, spanCount) {
                        AlbumCellView(album.name, album.artistName, album.getImageUri(), Modifier.tapAndLongPress(onLongPress = callback) { navigator.albumDetail(album.albumId) })
                    }
                }
            }
        }
    }
}