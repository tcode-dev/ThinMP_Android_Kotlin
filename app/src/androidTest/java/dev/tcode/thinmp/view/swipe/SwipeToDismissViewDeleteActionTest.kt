package dev.tcode.thinmp.view.swipe

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tcode.thinmp.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TalkBackではスワイプで行を消せないので、操作メニューの「削除」でその行だけが消えることを確かめる。
 */
@RunWith(AndroidJUnit4::class)
class SwipeToDismissViewDeleteActionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val rows = mutableStateListOf("a", "b", "c")

    @Test
    fun removesOnlyItsRow() {
        composeTestRule.setContent {
            LazyColumn(Modifier.fillMaxSize()) {
                items(rows, key = { it }) { row ->
                    SwipeToDismissView(callback = { rows.remove(row) }) { Text(row) }
                }
            }
        }

        val label = ApplicationProvider.getApplicationContext<Application>().getString(R.string.delete)
        val action = composeTestRule.onNodeWithText("b").fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == label }

        composeTestRule.runOnIdle { action.action() }
        composeTestRule.waitForIdle()

        assertEquals(listOf("a", "c"), rows.toList())
    }
}
