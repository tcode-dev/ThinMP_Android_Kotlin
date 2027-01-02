package dev.tcode.thinmp.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.register.FavoriteSongRegister
import dev.tcode.thinmp.service.FavoriteSongsService
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * `loaded`と`saving`が必要な理由はPlaylistsEditUiStateを参照。
 */
data class FavoriteSongsEditUiState(
    val songs: List<SongModel> = emptyList(), val loaded: Boolean = false, val saving: Boolean = false
)

@HiltViewModel
class FavoriteSongsEditViewModel @Inject constructor(application: Application, private val mediaStoreFailure: MediaStoreFailure) : AndroidViewModel(application), FavoriteSongRegister {
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow(FavoriteSongsEditUiState())
    val uiState: StateFlow<FavoriteSongsEditUiState> = _uiState.asStateFlow()
    val saved = OneShotEvent<Unit>()

    init {
        load()
    }

    /**
     * PlaylistsEditViewModel.load()を参照。
     */
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mediaStoreFailure.catching {
                val service = FavoriteSongsService(getApplication())
                val songs = service.findAll()

                _uiState.update { currentState ->
                    currentState.copy(
                        songs = songs, loaded = true
                    )
                }
            }
        }
    }

    /**
     * PlaylistsEditViewModel.removePlaylist()を参照。
     */
    fun removeSong(id: SongId) {
        _uiState.update { currentState ->
            currentState.copy(
                songs = currentState.songs.filter { it.songId != id }
            )
        }
    }

    /**
     * PlaylistsEditViewModel.save()を参照。
     */
    fun save() {
        if (uiState.value.saving) return
        if (!uiState.value.loaded) return

        _uiState.update { it.copy(saving = true) }

        viewModelScope.launch {
            replaceFavoriteSongs(uiState.value.songs.map { it.songId })
            saved.emit(Unit)
        }
    }
}