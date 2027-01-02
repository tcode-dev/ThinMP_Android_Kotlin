package dev.tcode.thinmp.view.topAppBar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.tcode.thinmp.R
import dev.tcode.thinmp.constant.StyleConstant
import dev.tcode.thinmp.view.nav.LocalNavigator
import dev.tcode.thinmp.view.title.PrimaryTitleView
import dev.tcode.thinmp.view.util.blockTap

/**
 * Materialの無効状態のアルファ値。
 * プレーヤーの非アクティブなアイコンと同じ。
 */
private const val DISABLED_ALPHA = 0.38F

/**
 * [visible]は一覧のスクロールに合わせてバーの背景を表示する。
 * ボタンは常に表示する。
 * [enabled]は完了ボタンだけに効く。
 * 一覧の読み込み前に保存すると空の一覧で上書きしてしまうので、読み込みが終わるまで無効にし、
 * 見た目も無効にする。
 * [saving]の間は、キャンセルも戻るキーも戻るジェスチャーも無視し、保存が終わって画面が閉じるのを待つ。
 * 保存はふつう一瞬で終わるので、ちらつかないようにキャンセルの見た目は変えない。
 */
@Composable
fun EditTopAppBarView(visible: Boolean, enabled: Boolean, saving: Boolean, callback: () -> Unit) {
    val navigator = LocalNavigator.current

    BackHandler(enabled = saving) {}

    Box {
        AnimatedVisibility(
            visible = visible, enter = fadeIn(initialAlpha = 0.3F), exit = fadeOut(targetAlpha = 0.3F)
        ) {
            Box(
                modifier = Modifier
                    .background(color = MaterialTheme.colorScheme.onBackground)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(StyleConstant.ROW_HEIGHT.dp)
            ) {}
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(StyleConstant.ROW_HEIGHT.dp)
                .padding(horizontal = (StyleConstant.PADDING_LARGE - StyleConstant.PADDING_SMALL).dp)
                .blockTap(),
        ) {
            Box(contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(alignment = Alignment.CenterStart)
                    .clip(RoundedCornerShape(StyleConstant.IMAGE_CORNER_SIZE.dp))
                    .clickable(enabled = !saving) { navigator.back() }
                    .editButtonSize()) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.align(alignment = Alignment.Center)) {
                PrimaryTitleView(stringResource(R.string.edit))
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier
                .align(alignment = Alignment.CenterEnd)
                .clip(RoundedCornerShape(StyleConstant.IMAGE_CORNER_SIZE.dp))
                .clickable(enabled = enabled) {
                    callback()
                }
                .editButtonSize()) {
                Text(
                    stringResource(R.string.done),
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = DISABLED_ALPHA)
                )
            }
        }
    }
}

/**
 * 文字だけでは小さくてタップしにくいので、ボタンを広げる。
 * 左右に広げた分はバーの余白から引いているので、文字は画面の端からPADDING_LARGEの位置に来る。
 */
private fun Modifier.editButtonSize(): Modifier {
    return defaultMinSize(minWidth = StyleConstant.BUTTON_SIZE.dp, minHeight = StyleConstant.BUTTON_SIZE.dp).padding(horizontal = StyleConstant.PADDING_SMALL.dp)
}
