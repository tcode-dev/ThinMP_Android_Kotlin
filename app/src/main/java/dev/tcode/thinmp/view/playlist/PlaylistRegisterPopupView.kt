package dev.tcode.thinmp.view.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.tcode.thinmp.R
import dev.tcode.thinmp.constant.StyleConstant
import dev.tcode.thinmp.model.media.valueObject.SongId
import dev.tcode.thinmp.view.row.PlaylistRegisterRowView
import dev.tcode.thinmp.view.util.CustomLifecycleEventObserver
import dev.tcode.thinmp.view.util.screenWidth
import dev.tcode.thinmp.viewModel.PlaylistsViewModel

@Composable
fun PlaylistRegisterPopupView(songId: SongId, callback: () -> Unit, viewModel: PlaylistsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var isCreate by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }

    CustomLifecycleEventObserver(viewModel)

    // その曲が入っているプレイリストに印を付けるため、曲ごとに読み込む。
    LaunchedEffect(songId) { viewModel.load(songId) }

    // 読み込む前は一覧が空なので、作成フォームが一瞬出てしまう。
    if (!uiState.loaded) return

    Popup(
        alignment = Alignment.Center, onDismissRequest = { callback() }, properties = PopupProperties(focusable = true)
    ) {
        // Popupは表示領域の幅を上限に中身を測るが、その上限が画面の幅にならず、fillMaxWidthでは画面の外まで広がる。
        // 画面の幅を直接指定する。
        Column(
            modifier = Modifier
                .width(screenWidth())
                .padding(start = StyleConstant.PADDING_LARGE.dp, end = StyleConstant.PADDING_LARGE.dp)
                .background(color = MaterialTheme.colorScheme.onBackground)
                .padding(top = StyleConstant.PADDING_LARGE.dp, bottom = StyleConstant.PADDING_LARGE.dp)
        ) {
            if (uiState.playlists.isNotEmpty() && !isCreate) {
                // フォントを大きくすると2つのボタンが1行に収まらないことがあるので、折り返す。
                FlowRow(
                    modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PopupTextButton(stringResource(R.string.create_playlist)) { isCreate = true }
                    PopupTextButton(stringResource(R.string.cancel)) { callback() }
                }
                // Popupは画面からはみ出した部分を切り捨てるので、一覧の高さを抑えてスクロールさせる。
                // 上の「作成」「キャンセル」の行と余白が画面に収まるよう、画面の高さの6割を上限にする。
                Column(
                    modifier = Modifier
                        .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.6f).dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    uiState.playlists.forEach { playlist ->
                        // 前に開いた曲の結果が残っている間は、初めて開いたときと同じく印を付けない。
                        // ここで押しても、addSongが重複を見つけてToastで知らせる。
                        val registered = uiState.registeredSongId == songId && uiState.registeredPlaylistIds.contains(playlist.id)

                        PlaylistRegisterRowView(playlist.primaryText,
                            registered,
                            Modifier
                                .padding(end = StyleConstant.PADDING_LARGE.dp)
                                .clickable(enabled = !registered) {
                                    viewModel.addSong(playlist.id, songId)
                                    callback()
                                })
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.playlist_name),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = StyleConstant.PADDING_LARGE.dp)
                )
                OutlinedTextField(
                    value = name,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = StyleConstant.PADDING_LARGE.dp, end = StyleConstant.PADDING_LARGE.dp),
                    onValueChange = { name = it })
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = StyleConstant.PADDING_LARGE.dp), horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 名前のないプレイリストは一覧で見分けられないので、名前を入力するまで無効にする。
                    // スペースだけの名前も空と同じに見えるので、isNotBlankで判定する。
                    OutlinedButton(
                        enabled = name.isNotBlank(),
                        onClick = {
                            viewModel.create(songId, name)
                            callback()
                        },
                    ) {
                        Text(stringResource(R.string.done))
                    }
                    // プレイリストが1つもないときは一覧に戻れないので、ポップアップを閉じる。
                    OutlinedButton(
                        onClick = {
                            if (uiState.playlists.isEmpty()) callback() else isCreate = false
                        },
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
    }
}

/**
 * 文字だけでは小さくてタップしにくいので、ボタンをBUTTON_SIZE四方以上に広げる。
 */
@Composable
private fun PopupTextButton(text: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(StyleConstant.IMAGE_CORNER_SIZE.dp))
            .clickable { onClick() }
            .defaultMinSize(minWidth = StyleConstant.BUTTON_SIZE.dp, minHeight = StyleConstant.BUTTON_SIZE.dp)) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.primary)
    }
}
