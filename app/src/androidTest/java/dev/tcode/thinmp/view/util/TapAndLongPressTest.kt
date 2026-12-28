package dev.tcode.thinmp.view.util

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TalkBackは指の動きではなくセマンティクスのアクションで行を操作するので、
 * どちらからでも同じ操作が1回だけ呼ばれることを確かめる。
 */
@RunWith(AndroidJUnit4::class)
class TapAndLongPressTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()

    @Before
    fun setUp() {
        composeTestRule.setContent {
            Column(Modifier.tapAndLongPress(onLongPress = { calls.add("longPress") }) { calls.add("tap") }) {
                Text("song")
                Text("artist")
            }
        }
    }

    @Test
    fun touch() {
        composeTestRule.onNodeWithText("song").performClick()
        composeTestRule.onNodeWithText("song").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        assertEquals(listOf("tap", "longPress"), calls)
    }

    @Test
    fun semanticsActions() {
        composeTestRule.onNodeWithText("song").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithText("song").performSemanticsAction(SemanticsActions.OnLongClick)
        composeTestRule.waitForIdle()

        assertEquals(listOf("tap", "longPress"), calls)
    }

    @Test
    fun readsTheRowAsOne() {
        composeTestRule.onNodeWithText("song").assertTextEquals("song", "artist")
    }
}
