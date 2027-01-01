package com.fortune.stall.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 问心处 · 深空星幕配色（源自 fortune-stall 的 :root CSS 变量） */
object AppColors {
    val Ink = Color(0xFF141412)
    val Shop2 = Color(0xFF232330)
    val Paper = Color(0xFFF4F3EF)
    val Muted = Color(0xFF8A857C)
    val Dim = Color(0xFF5C5952)
    val Lantern = Color(0xFFD9A441)   // 灯笼金
    val Ember = Color(0xFFC96442)     // 余烬红
    val Jade = Color(0xFF8FAE9A)      // 青玉
    val GoldLine = Color(0x52D9A441)  // rgba(217,164,65,.32)
    val BlueLine = Color(0x6693C9F5)  // 浅蓝细边 rgba(147,201,245,.40)
    val Line = Color(0x14FFFFFF)      // rgba(255,255,255,.08)
}

/** 页面统一使用 AppColors 与显式字号，无需 Material3 主题容器 */
@Composable
fun FortuneTheme(content: @Composable () -> Unit) {
    content()
}
