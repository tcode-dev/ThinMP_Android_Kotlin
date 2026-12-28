package dev.tcode.thinmp.view.swipe

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import dev.tcode.thinmp.R

/**
 * 一覧はitemのkeyに行のidを使うので、このcompositionは行と一緒に破棄され、
 * dismissのstateが次の行に引き継がれることはない。
 * そのため、1つの一覧に同じidが2回現れてはいけない。
 * プレイリストは重複を禁止し、お気に入りとショートカットはidそのものをkeyにしている。
 *
 * confirmValueChangeは指を離したときとアニメーションが止まったときの両方で呼ばれ、1回のスワイプで2回呼ばれる。
 * そのため、コールバックはconfirmValueChangeではなく、currentValueがEndToStartに変わったときに1回だけ呼ぶ。
 *
 * 編集画面のコールバックは行のidだけを取り込み、位置は取り込まない。
 * 位置で消すと、スワイプの確定までに一覧が入れ替わったときに別の行を消すか、範囲外で落ちる。
 *
 * TalkBackではスワイプで消せないので、同じコールバックを操作メニューの「削除」からも呼べるようにする。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDismissView(callback: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState()
    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
        LaunchedEffect(Unit) { callback() }
    }

    val deleteLabel = stringResource(R.string.delete)

    SwipeToDismissBox(state = dismissState, modifier = Modifier.semantics(mergeDescendants = true) {
        customActions = listOf(CustomAccessibilityAction(deleteLabel) {
            callback()
            true
        })
    }, backgroundContent = {}, enableDismissFromStartToEnd = false, content = content)
}
