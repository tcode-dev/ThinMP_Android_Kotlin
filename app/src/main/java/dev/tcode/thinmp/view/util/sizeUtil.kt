package dev.tcode.thinmp.view.util

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import dev.tcode.thinmp.constant.StyleConstant
import java.lang.Integer.max

@Composable
fun gridSpanCount(): Int {
    val spanCount = LocalConfiguration.current.screenWidthDp / StyleConstant.GRID_SPAN_BASE_SIZE

    return max(spanCount, StyleConstant.GRID_MIN_SPAN_COUNT)
}

@Composable
fun screenWidth(): Dp {
    return LocalConfiguration.current.screenWidthDp.dp
}

/**
 * targetSdk 35以上では`screenHeightDp`がシステムバーを含むので、インセットは足さない。
 */
@Composable
fun screenHeight(): Dp {
    return LocalConfiguration.current.screenHeightDp.dp
}

@Composable
fun systemBars(): Dp {
    return WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
}

@Composable
fun isHeightMedium(): Boolean {
    return LocalConfiguration.current.screenHeightDp.dp >= 480f.dp
}

@Composable
fun isHeightExpanded(): Boolean {
    return LocalConfiguration.current.screenHeightDp.dp >= 900.dp
}

@Composable
fun minSize(): Dp {
    return min(screenWidth(), screenHeight())
}

@Composable
fun maxSize(): Dp {
    return max(screenWidth(), screenHeight())
}

@Composable
fun isLandscape(): Boolean {
    return LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
}