package dev.tcode.thinmp.viewModel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tcode.thinmp.model.media.SongModel
import dev.tcode.thinmp.model.media.valueObject.AlbumId
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.service.AlbumDetailService
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class AlbumDetailUiState(
    val primaryText: String = "", val secondaryText: String = "", val imageUri: Uri = Uri.EMPTY, val songs: List<SongModel> = emptyList()
)

@HiltViewModel
class AlbumDetailViewModel @Inject constructor(
    application: Application, savedStateHandle: SavedStateHandle, playbackController: PlaybackController, private val mediaStoreFailure: MediaStoreFailure
) : SongListViewModel(application, playbackController) {
    private var loadJob: Job? = null
    private val _uiState = MutableStateFlow(AlbumDetailUiState())
    val uiState: StateFlow<AlbumDetailUiState> = _uiState.asStateFlow()
    val id: AlbumId

    override val songs: List<SongModel>
        get() = uiState.value.songs

    init {
        id = AlbumId(savedStateHandle.get<String>("id").toString())

        load()
    }

    override fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mediaStoreFailure.catching {
                val service = AlbumDetailService(getApplication())
                val album = service.findById(id)

                // 曲がすべて消えると、MediaStoreからアルバムの行もなくなる。
                // 消えた曲を残さないように一覧を空にし、何の画面か分かるように見出しは残す。
                if (album == null) {
                    _uiState.update { it.copy(songs = emptyList()) }

                    return@launch
                }

                _uiState.update { currentState ->
                    currentState.copy(
                        primaryText = album.primaryText, secondaryText = album.secondaryText, imageUri = album.imageUri, songs = album.songs
                    )
                }
            }
        }
    }
}
