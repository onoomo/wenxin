package com.fortune.stall.ui.screen

import com.fortune.stall.R

/** 首页术法条目：名称 + 目标 key + 图标 + 眉标 + 详细说明 */
data class HomeTile(
    val label: String, val key: String, val glyph: Glyph,
    val eyebrow: String, val desc: String
)

/** 首页术法清单（默认顺序）。图标/详细两种模式、排序与隐藏设置共用这一份。 */
val HOME_TILES = listOf(
    HomeTile("潜虚筮法", "qianxu", Glyph.QIANXU, "七 十 演 策",
        "取七十策虚其五，分二挂一揲十定名，得五十五名之一；再揲以求变位，按阴阳取显幽，断吉凶臧否。"),
    HomeTile("牌卡占卜", "cards", Glyph.CARDS, "塔 罗 · 雷 诺 曼",
        "一页切换塔罗与雷诺曼：七十八张塔罗照心象，三十六张雷诺曼依易测盘扇形洗牌抽牌，二/三/五/九张与大圆桌牌阵，牌面组合一览。"),
    HomeTile("五行占", "wuxingzhan", Glyph.WUXING, "四 象 五 行",
        "报四数与主位，排主客介辅四象，配五行、六亲、旺衰长生与基本生克关系，直看主客格局。"),
    HomeTile("小六壬", "xiaoliuren", Glyph.XIAOLIUREN, "掐 指 快 卦",
        "掐指三宫，问急事小事。按时起课或摇骰报数，一掐即得答案，是随身携带的快捷占法。"),
    HomeTile("戚都翁", "qiduweng", Glyph.QIDU, "未 卜 先 知",
        "以时间起课，定体用星、月令旺衰与五行类象，断来人办事的成败迟速，属古法未卜先知。"),
    HomeTile("金口诀", "jinkoujue", Glyph.JINKOU, "月 将 地 分",
        "大六壬金口诀：定月将、立地分、起贵神、派人元，四位一体断吉凶，快而准的袖中神课。"),
)

/** 图标类型 */
enum class Glyph {
    XIAOLIUREN, WUXING,
    QIDU, JINKOU, CARDS, QIANXU
}

/** 原版 ji.js.cn 的 SVG 图标资源（1:1 移植） */
fun glyphRes(g: Glyph): Int = when (g) {
    Glyph.XIAOLIUREN -> R.drawable.ic_g_xiaoliuren
    Glyph.WUXING -> R.drawable.ic_g_wuxing
    Glyph.QIDU -> R.drawable.ic_g_qidu
    Glyph.JINKOU -> R.drawable.ic_g_qidu   // 首页走字符「金」，此为兜底
    Glyph.CARDS -> R.drawable.ic_g_tarot
    Glyph.QIANXU -> R.drawable.ic_g_qianxu
}
