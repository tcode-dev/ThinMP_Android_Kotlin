package dev.tcode.thinmp.view.util

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import dev.tcode.thinmp.R

/**
 * 一覧の行のタップと、メニューを開く長押し。
 *
 * detectTapGesturesはセマンティクスに何も出さず、TalkBackからは押せない行に見えるので、同じ操作をセマンティクスにも足す。
 * 行の文字は1つにまとめて読ませる。
 */
@Composable
fun Modifier.tapAndLongPress(onLongPress: () -> Unit, onTap: () -> Unit): Modifier {
    val longPressLabel = stringResource(R.string.open_menu)

    return this
        .pointerInput(Unit) { detectTapGestures(onLongPress = { onLongPress() }, onTap = { onTap() }) }
        .semantics(mergeDescendants = true) {
            onClick {
                onTap()
                true
            }
            onLongClick(longPressLabel) {
                onLongPress()
                true
            }
        }
}
