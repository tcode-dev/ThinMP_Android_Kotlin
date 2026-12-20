package dev.tcode.thinmp.constant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.config.ConfigStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * メニューの表示の設定は、ルートではなくconfigKeyで保存する。
 * ルートの名前を変えても、保存した設定が既定値に戻らないようにするためだ。
 *
 * 端末のアプリの設定を使うので、触った値は後で既定値に戻す。
 */
@RunWith(AndroidJUnit4::class)
class MainMenuConfigTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val config = ConfigStore(context)

    @After
    fun tearDown() = runBlocking {
        MainMenuEnum.entries.forEach { config.saveMainMenuVisibility(it.configKey, true) }
    }

    @Test
    fun theVisibilityIsReadByTheConfigKey() = runBlocking {
        config.saveMainMenuVisibility(MainMenuEnum.ARTISTS.configKey, false)

        val visibility = MainMenuEnum.getList(context).associate { it.route to it.visibility }

        assertEquals(false, visibility[NavConstant.ARTISTS])
        assertEquals(true, visibility[NavConstant.ALBUMS])
    }

    /**
     * ほかの設定("repeat"、"shortcut"など)と同じDataStoreに置くので、ルートの名前と同じキーを使わない。
     */
    @Test
    fun configKeysAreUniqueAndDifferFromTheRoutes() {
        val configKeys = MainMenuEnum.entries.map { it.configKey }
        val routes = MainMenuEnum.entries.map { it.route }

        assertEquals(configKeys.size, configKeys.toSet().size)
        assertEquals(emptySet<String>(), configKeys.toSet() intersect routes.toSet())
    }
}
