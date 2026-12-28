package dev.tcode.thinmp.view.util

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 重なった下の要素がタップに反応しないようにする。
 *
 * 空のclickableでも止められるが、セマンティクスにクリックが出て、TalkBackが押せる項目として扱ってしまう。
 */
fun Modifier.blockTap(): Modifier = pointerInput(Unit) { detectTapGestures { } }
