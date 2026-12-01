package dev.tcode.thinmp.view.util

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tcode.thinmp.constant.StyleConstant

/**
 * MiniPlayerViewと同じ高さを空けて、一覧の最後の行がミニプレーヤーに隠れないようにする。
 */
@Composable
fun EmptyMiniPlayerView() {
    Spacer(
        Modifier
            .navigationBarsPadding()
            .height((StyleConstant.BUTTON_SIZE + StyleConstant.PADDING_TINY * 2).dp)
    )
}