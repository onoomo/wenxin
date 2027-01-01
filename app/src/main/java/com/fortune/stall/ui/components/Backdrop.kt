package com.fortune.stall.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** 纯黑底 #000000 —— 已彻底移除星空与 Canvas 绘制。 */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black))
}
