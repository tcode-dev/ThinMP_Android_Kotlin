package dev.tcode.thinmp.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tcode.thinmp.config.ConfigStore
import dev.tcode.thinmp.constant.MainMenuItem
import dev.tcode.thinmp.model.media.ShortcutModel
import dev.tcode.thinmp.model.media.valueObject.ShortcutId
import dev.tcode.thinmp.register.ShortcutRegister
import dev.tcode.thinmp.service.MainService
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
data class MainEditUiState(
    val menu: List<MainMenuItem> = emptyList(), val shortcuts: List<ShortcutModel> = emptyList(), val recentlyAlbumsVisibility: Boolean = true, val shortcutVisibility: Boolean = true, val loaded: Boolean = false, val saving: Boolean = false
)

@HiltViewModel
class MainEditViewModel @Inject constructor(application: Application, private val mediaStoreFailure: MediaStoreFailure) : AndroidViewModel(application), ShortcutRegister {
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow(MainEditUiState())
    val uiState: StateFlow<MainEditUiState> = _uiState.asStateFlow()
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
                val service = MainService(getApplication())
                val menu = service.getMenu()
                val shortcutVisibility = service.getShortcutVisibility()
                val recentlyAlbumsVisibility = service.getRecentlyAlbumsVisibility()
                val shortcuts = service.getShortcuts()

                _uiState.update { currentState ->
                    currentState.copy(
                        menu = menu, shortcuts = shortcuts, recentlyAlbumsVisibility = recentlyAlbumsVisibility, shortcutVisibility = shortcutVisibility, loaded = true
                    )
                }
            }
        }
    }

    fun setMainMenuVisibility(route: String) {
        _uiState.update { currentState ->
            val map = currentState.menu.map {
                if (it.route == route) {
                    it.copy(visibility = !it.visibility)
                } else {
                    it
                }
            }
            currentState.copy(
                menu = map
            )
        }
    }

    fun setRecentlyAlbumsVisibility() {
        _uiState.update { currentState ->
            currentState.copy(
                recentlyAlbumsVisibility = !currentState.recentlyAlbumsVisibility
            )
        }
    }

    fun setShortcutVisibility() {
        _uiState.update { currentState ->
            currentState.copy(
                shortcutVisibility = !currentState.shortcutVisibility
            )
        }
    }

    /**
     * PlaylistsEditViewModel.removePlaylist()を参照。
     */
    fun removeShortcut(id: ShortcutId) {
        _uiState.update { currentState ->
            currentState.copy(
                shortcuts = currentState.shortcuts.filter { it.id != id }
            )
        }
    }

    /**
     * PlaylistsEditViewModel.save()を参照。
     *
     * 書き込みが複数に分かれ、その間も画面は操作を受け付けるので、
     * 状態は最初に1回だけ読み、完了を押した時点の設定を保存する。
     */
    fun save() {
        if (uiState.value.saving) return

        val state = uiState.value

        if (!state.loaded) return

        _uiState.update { it.copy(saving = true) }

        viewModelScope.launch {
            val config = ConfigStore(getApplication())

            state.menu.forEach {
                config.saveMainMenuVisibility(it.configKey, it.visibility)
            }

            config.saveShortcutVisibility(state.shortcutVisibility)
            config.saveRecentlyAlbumsVisibility(state.recentlyAlbumsVisibility)

            reorderShortcuts(state.shortcuts.map { it.id })
            saved.emit(Unit)
        }
    }
}