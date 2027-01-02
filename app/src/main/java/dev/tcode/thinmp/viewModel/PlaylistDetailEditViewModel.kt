package dev.tcode.thinmp.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.register.PlaylistRegister
import dev.tcode.thinmp.service.PlaylistDetailService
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
data class PlaylistDetailEditUiState(
    val primaryText: String = "", val songs: List<SongModel> = emptyList(), val loaded: Boolean = false, val saving: Boolean = false
)

@HiltViewModel
class PlaylistDetailEditViewModel @Inject constructor(
    application: Application, savedStateHandle: SavedStateHandle, private val mediaStoreFailure: MediaStoreFailure
) : AndroidViewModel(application), PlaylistRegister {
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow(PlaylistDetailEditUiState())
    val uiState: StateFlow<PlaylistDetailEditUiState> = _uiState.asStateFlow()
    val saved = OneShotEvent<Unit>()
    val id: PlaylistId

    init {
        id = PlaylistId(savedStateHandle.get<String>("id").toString())

        load()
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

    fun changeName(name: String) {
        _uiState.update { currentState ->
            currentState.copy(
                primaryText = name
            )
        }
    }

    /**
     * PlaylistsEditViewModel.save()を参照。
     */
    fun save() {
        if (uiState.value.saving) return
        if (!uiState.value.loaded) return
        if (uiState.value.primaryText.isBlank()) return

        _uiState.update { it.copy(saving = true) }

        viewModelScope.launch {
            updatePlaylist(id, uiState.value.primaryText, uiState.value.songs.map { it.songId })
            saved.emit(Unit)
        }
    }

    /**
     * PlaylistsEditViewModel.load()を参照。
     */
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mediaStoreFailure.catching {
                val service = PlaylistDetailService(getApplication())
                val playlist = service.findById(id) ?: return@launch

                _uiState.update { currentState ->
                    currentState.copy(
                        primaryText = playlist.primaryText, songs = playlist.songs, loaded = true
                    )
                }
            }
        }
    }
}