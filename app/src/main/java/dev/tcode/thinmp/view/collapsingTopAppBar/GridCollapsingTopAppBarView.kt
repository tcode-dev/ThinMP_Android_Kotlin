package dev.tcode.thinmp.view.collapsingTopAppBar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import dev.tcode.thinmp.view.topAppBar.PlainTopAppBarView
import dev.tcode.thinmp.view.util.EmptyMiniPlayerView
import dev.tcode.thinmp.view.util.EmptyTopAppBarView

@Composable
fun GridCollapsingTopAppBarView(title: String, columns: GridCells, spanCount: Int, content: LazyGridScope.() -> Unit) {
    val lazyGridState = rememberLazyGridState()
    // オフセットは先頭に見えている項目の中での値で、行の境目で0に戻る。
    // 2行目以降が先頭にあるときは、オフセットに関係なく背景を出す。
    val visible = remember { derivedStateOf { lazyGridState.firstVisibleItemIndex > 0 || lazyGridState.firstVisibleItemScrollOffset > 1 } }

    Box(Modifier.zIndex(1F)) {
        PlainTopAppBarView(title, visible = visible.value)
    }
    LazyVerticalGrid(columns = columns, state = lazyGridState) {
        item(span = { GridItemSpan(spanCount) }) {
            EmptyTopAppBarView()
        }
        content()
        item(span = { GridItemSpan(spanCount) }) {
            EmptyMiniPlayerView()
        }
    }
}