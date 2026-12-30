package dev.tcode.thinmp.view.empty

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.tcode.thinmp.R
import dev.tcode.thinmp.constant.StyleConstant

/**
 * 端末に曲が1曲もないときに、一覧の代わりに出すメッセージ。
 * アルバムとアーティストは曲から作られるので、どちらの一覧が空のときも同じメッセージにする。
 */
@Composable
fun EmptyLibraryView() {
    Text(
        stringResource(R.string.library_empty),
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(StyleConstant.PADDING_LARGE.dp)
    )
}
