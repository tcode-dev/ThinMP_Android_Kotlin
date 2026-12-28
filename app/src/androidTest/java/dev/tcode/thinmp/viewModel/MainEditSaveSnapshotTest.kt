package dev.tcode.thinmp.viewModel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.assertHasAudio
import dev.tcode.thinmp.config.ConfigStore
import dev.tcode.thinmp.constant.MainMenuEnum
import dev.tcode.thinmp.repository.ArtistRepository
import dev.tcode.thinmp.repository.ShortcutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 保存は複数の書き込みに分かれ、その間も画面は操作を受け付ける。
 * 保存中に変えた設定が一部の書き込みにだけ入ると、どの時点の画面とも違う組み合わせが保存される。
 *
 * save()と変更をメインスレッドの1つの処理で続けて行う。
 * 最初の書き込みで中断した保存はこの処理が終わるまで再開しないので、変更は必ず保存の途中に入る。
 *
 * 端末のアプリの設定とデータベースを使うので、触った値は前後で既定値に戻す。
 */
@RunWith(AndroidJUnit4::class)
class MainEditSaveSnapshotTest {
    private val timeoutMs = 10_000L

    private val application: Application = ApplicationProvider.getApplicationContext()
    private val config = ConfigStore(application)
    private val shortcuts = ShortcutRepository()

    @Before
    fun setUp() = runBlocking {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(application.packageName, "android.permission.READ_MEDIA_AUDIO")
        clear()
    }

    @After
    fun tearDown() = runBlocking {
        clear()
    }

    @Test
    fun changesMadeWhileSavingAreNotSaved() = runBlocking {
        val artists = ArtistRepository(application).findAll()
        assertHasAudio(artists.size)
        val artistId = artists.first().artistId
        shortcuts.add(artistId)

        lateinit var viewModel: MainEditViewModel
        onMain { viewModel = MainEditViewModel(application, MediaStoreFailure()) }
        withTimeout(timeoutMs) { viewModel.uiState.first { it.loaded } }

        onMain {
            viewModel.save()

            MainMenuEnum.entries.forEach { viewModel.setMainMenuVisibility(it.route) }
            viewModel.setShortcutVisibility()
            viewModel.setRecentlyAlbumsVisibility()
            viewModel.removeShortcut(viewModel.uiState.value.shortcuts.first().id)
        }
        withTimeout(timeoutMs) { viewModel.saved.flow.first() }

        val saved = mapOf(
            "menu" to MainMenuEnum.getList(application).all { it.visibility },
            "shortcut" to config.getShortcutVisibility(),
            "recentlyAlbums" to config.getRecentlyAlbumsVisibility(),
            "shortcuts" to (shortcuts.findAll().map { it.itemId } == listOf(artistId.id)),
        )

        assertEquals(saved.mapValues { true }, saved)
    }

    private fun onMain(block: () -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
    }

    private suspend fun clear() {
        MainMenuEnum.entries.forEach { config.saveMainMenuVisibility(it.configKey, true) }
        config.saveShortcutVisibility(true)
        config.saveRecentlyAlbumsVisibility(true)
        shortcuts.deleteByIds(shortcuts.findAll().map { it.id })
    }
}
