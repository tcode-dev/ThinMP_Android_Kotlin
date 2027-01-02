package dev.tcode.thinmp.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tcode.thinmp.model.media.ArtistModel
import dev.tcode.thinmp.model.media.valueObject.ArtistId
import dev.tcode.thinmp.register.FavoriteArtistRegister
import dev.tcode.thinmp.service.FavoriteArtistsService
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
data class FavoriteArtistsEditUiState(
    val artists: List<ArtistModel> = emptyList(), val loaded: Boolean = false, val saving: Boolean = false
)

@HiltViewModel
class FavoriteArtistsEditViewModel @Inject constructor(application: Application, private val mediaStoreFailure: MediaStoreFailure) : AndroidViewModel(application), FavoriteArtistRegister {
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow(FavoriteArtistsEditUiState())
    val uiState: StateFlow<FavoriteArtistsEditUiState> = _uiState.asStateFlow()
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
                val service = FavoriteArtistsService(getApplication())
                val artists = service.findAll()

                _uiState.update { currentState ->
                    currentState.copy(
                        artists = artists, loaded = true
                    )
                }
            }
        }
    }

    /**
     * PlaylistsEditViewModel.removePlaylist()を参照。
     */
    fun removeArtist(id: ArtistId) {
        _uiState.update { currentState ->
            currentState.copy(
                artists = currentState.artists.filter { it.artistId != id }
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
            replaceFavoriteArtists(uiState.value.artists.map { it.artistId })
            saved.emit(Unit)
        }
    }
}