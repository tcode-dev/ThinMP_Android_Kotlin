package dev.tcode.thinmp.view.topAppBar

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.R
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.view.nav.Navigator
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 編集画面のキャンセルと完了は、文字の大きさによらず48dp四方以上のボタンになる。
 */
@RunWith(AndroidJUnit4::class)
class EditTopAppBarViewTouchTargetTest {
    private val minimumSize = 48.dp

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalNavigator provides Navigator(rememberNavController())) {
                EditTopAppBarView(visible = true, enabled = true, saving = false, callback = {})
            }
        }
    }

    @Test
    fun cancelIsLargeEnoughToTap() {
        assertLargeEnough(R.string.cancel)
    }

    @Test
    fun doneIsLargeEnoughToTap() {
        assertLargeEnough(R.string.done)
    }

    private fun assertLargeEnough(@StringRes text: Int) {
        composeTestRule.onNodeWithText(composeTestRule.activity.getString(text))
            .assertWidthIsAtLeast(minimumSize)
            .assertHeightIsAtLeast(minimumSize)
    }
}
