package dev.tcode.thinmp.view.dropdownMenu

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.tcode.thinmp.R

/**
 * 編集画面に遷移する項目。
 * 遷移のアニメーション中にメニューが残らないように、遷移の前にcallbackで閉じる。
 */
@Composable
fun EditDropdownMenuItemView(callback: () -> Unit, navigate: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(R.string.edit), color = MaterialTheme.colorScheme.primary) }, onClick = {
        callback()
        navigate()
    })
}
