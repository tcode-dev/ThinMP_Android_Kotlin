package dev.tcode.thinmp.view.collapsingTopAppBar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import dev.tcode.thinmp.view.topAppBar.EditTopAppBarView
import dev.tcode.thinmp.view.util.EmptyTopAppBarView

@Composable
fun EditCollapsingTopAppBarView(enabled: Boolean, saving: Boolean, callback: () -> Unit, content: LazyListScope.() -> Unit) {
    val lazyListState = rememberLazyListState()
    // オフセットは先頭に見えている項目の中での値で、行の境目で0に戻る。
    // 2行目以降が先頭にあるときは、オフセットに関係なく背景を出す。
    val visible = remember { derivedStateOf { lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 1 } }

    Box(Modifier.zIndex(1F)) {
        EditTopAppBarView(visible = visible.value, enabled = enabled, saving = saving, callback)
    }
    LazyColumn(state = lazyListState) {
        item {
            EmptyTopAppBarView()
        }
        content()
        // 編集画面にはミニプレーヤーがないので、ナビゲーションバーの高さだけ空ける。
        item {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}