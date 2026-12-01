package dev.tcode.thinmp.view.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.constraintlayout.compose.ConstraintLayout
import dev.tcode.thinmp.view.player.MiniPlayerView

@Composable
fun MiniPlayerLayoutView(isVisibleMiniPlayer: Boolean = true, content: @Composable (() -> Unit)) {
    ConstraintLayout(Modifier.fillMaxSize()) {
        val (miniPlayer) = createRefs()

        content()

        if (isVisibleMiniPlayer) {
            // MiniPlayerViewはナビゲーションバーの余白を自分で持つので、高さを計算せずに下端を揃える
            Box(modifier = Modifier.constrainAs(miniPlayer) {
                bottom.linkTo(parent.bottom)
            }) {
                MiniPlayerView()
            }
        }
    }
}