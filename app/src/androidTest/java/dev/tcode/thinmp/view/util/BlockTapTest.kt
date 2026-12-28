package dev.tcode.thinmp.view.util

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 下の要素へのタップを止めながら、自分は押せる項目としてTalkBackに見えない。
 */
@RunWith(AndroidJUnit4::class)
class BlockTapTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun blocksTheTapWithoutAClickAction() {
        var count = 0

        composeTestRule.setContent {
            Box {
                Box(Modifier
                    .size(100.dp)
                    .clickable { count++ })
                Box(Modifier
                    .size(100.dp)
                    .testTag("bar")
                    .blockTap())
            }
        }

        composeTestRule.onNodeWithTag("bar").assertHasNoClickAction().performClick()
        composeTestRule.waitForIdle()

        assertEquals("taps that reached the element below", 0, count)
    }
}
