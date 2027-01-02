package dev.tcode.thinmp.view.screen

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tcode.thinmp.R
import dev.tcode.thinmp.activity.HiltTestActivity
import dev.tcode.thinmp.constant.NavConstant
import dev.tcode.thinmp.model.media.valueObject.PlaylistId
import dev.tcode.thinmp.model.room.PlaylistEntity
import dev.tcode.thinmp.repository.AppDatabase
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.view.nav.Navigator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * 保存中はキャンセルも戻るキーも効かず、保存が終わったら編集画面だけが閉じる。
 * 効くと、保存がキャンセルされたり、後から届いた保存済みで下の画面まで閉じたりする。
 *
 * 保存中の状態を保つため、別のスレッドでデータベースに書き込みのロックをかける。
 *
 * 保存するのは読み込んだ内容そのものなので、端末のデータは変わらない。
 */
@RunWith(AndroidJUnit4::class)
class EditBackDuringSaveTest {
    private val timeoutMs = 10_000L
    private val start = "start"
    private val edit = "edit"
    private val playlist = PlaylistEntity(id = "edit_back_during_save_test", name = "test")

    @get:Rule
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private val unlock = CountDownLatch(1)
    private var locker: Thread? = null

    private lateinit var application: Application
    private lateinit var db: AppDatabase
    private lateinit var navController: NavHostController
    private lateinit var done: String
    private lateinit var cancel: String

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(application.packageName, "android.permission.READ_MEDIA_AUDIO")
        db = AppDatabase.getDatabase(application)
        done = application.getString(R.string.done)
        cancel = application.getString(R.string.cancel)
    }

    @After
    fun tearDown() {
        unlockDatabase()
        deletePlaylist()
    }

    @Test
    fun main() = assertBackWaitsForSave(NavConstant.MAIN_EDIT)

    @Test
    fun favoriteArtists() = assertBackWaitsForSave(NavConstant.FAVORITE_ARTISTS_EDIT)

    @Test
    fun favoriteSongs() = assertBackWaitsForSave(NavConstant.FAVORITE_SONGS_EDIT)

    @Test
    fun playlists() = assertBackWaitsForSave(NavConstant.PLAYLISTS_EDIT)

    @Test
    fun playlistDetail() {
        deletePlaylist()
        db.openHelper.writableDatabase.execSQL("INSERT INTO playlists (id, name, position) VALUES (?, ?, ?)", arrayOf<Any>(playlist.id, playlist.name, 1_000))

        assertBackWaitsForSave(NavConstant.PLAYLIST_DETAIL_EDIT)
    }

    private fun assertBackWaitsForSave(route: String) {
        openEditScreen(route)
        lockDatabase()

        composeTestRule.onNodeWithText(done).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(cancel).performClick()
        composeTestRule.waitForIdle()
        assertEquals("cancel closed the screen while saving", listOf(start, edit), backStack())

        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        assertEquals("back closed the screen while saving", listOf(start, edit), backStack())

        unlockDatabase()
        composeTestRule.waitUntil(timeoutMs) { backStack() != listOf(start, edit) }
        awaitResumed()

        assertEquals(listOf(start), backStack())
    }

    /**
     * プレイリストの編集画面はSavedStateHandleからidを読むので、本物と同じ引数付きのrouteにする。
     */
    private fun openEditScreen(route: String) {
        composeTestRule.setContent {
            navController = rememberNavController()

            CompositionLocalProvider(LocalNavigator provides Navigator(navController)) {
                NavHost(navController = navController, startDestination = start) {
                    composable(start) { Text(start) }
                    composable("$edit/{${NavConstant.ID}}") {
                        when (route) {
                            NavConstant.MAIN_EDIT -> MainEditScreen()
                            NavConstant.FAVORITE_ARTISTS_EDIT -> FavoriteArtistsEditScreen()
                            NavConstant.FAVORITE_SONGS_EDIT -> FavoriteSongsEditScreen()
                            NavConstant.PLAYLISTS_EDIT -> PlaylistsEditScreen()
                            NavConstant.PLAYLIST_DETAIL_EDIT -> PlaylistDetailEditScreen(PlaylistId(playlist.id))
                        }
                    }
                }
            }
        }

        awaitResumed()
        composeTestRule.runOnUiThread { navController.navigate("$edit/${playlist.id}") }
        awaitResumed()
        // 完了ボタンは読み込みが終わるまで無効で、押しても何も起きない。
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodesWithText(done).fetchSemanticsNodes().firstOrNull()?.config?.contains(SemanticsProperties.Disabled) == false
        }
    }

    private fun lockDatabase() {
        val locked = CountDownLatch(1)

        locker = thread {
            val database = db.openHelper.writableDatabase

            database.beginTransaction()
            locked.countDown()
            unlock.await(timeoutMs, TimeUnit.MILLISECONDS)
            database.endTransaction()
        }
        locked.await()
    }

    private fun unlockDatabase() {
        unlock.countDown()
        locker?.join()
    }

    private fun deletePlaylist() {
        db.openHelper.writableDatabase.execSQL("DELETE FROM playlists WHERE id = ?", arrayOf<Any>(playlist.id))
    }

    private fun awaitResumed() {
        composeTestRule.waitUntil(timeoutMs) { composeTestRule.runOnUiThread { navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED } }
    }

    private fun backStack(): List<String> {
        return composeTestRule.runOnUiThread { navController.currentBackStack.value.mapNotNull { it.destination.route?.substringBefore("/") }.filter { it == start || it == edit } }
    }
}
