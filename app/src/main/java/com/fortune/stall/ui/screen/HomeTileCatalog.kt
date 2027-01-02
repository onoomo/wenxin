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
    HomeTile("五行占", "wuxingzhan", Glyph.WUXING, "四 象 五 行",
        "报四数与主位，排主客介辅四象，配五行、六亲、旺衰长生与基本生克关系，直看主客格局。"),
    HomeTile("小六壬", "xiaoliuren", Glyph.XIAOLIUREN, "掐 指 快 卦",
        "掐指三宫，问急事小事。按时起课或摇骰报数，一掐即得答案，是随身携带的快捷占法。"),
    HomeTile("戚都翁", "qiduweng", Glyph.QIDU, "未 卜 先 知",
        "以时间起课，定体用星、月令旺衰与五行类象，断来人办事的成败迟速，属古法未卜先知。"),
    HomeTile("金口诀", "jinkoujue", Glyph.JINKOU, "月 将 地 分",
        "大六壬金口诀：定月将、立地分、起贵神、派人元，四位一体断吉凶，快而准的袖中神课。"),
    HomeTile("飞宫小奇门", "xiaoqimen", Glyph.XIAOQIMEN, "九 宫 飞 宫",
        "以四柱定旬空、按时支取九宫飞盘，兼存乾白时灵数字起宫与流年飞宫古法。"),
    HomeTile("归藏易", "guizangyi", Glyph.GUIZANGYI, "九 宫 归 藏",
        "九位数字定九宫，字诀断语全离线内置；配四柱旬空纳音与十二流年窗口。"),
)

/** 图标类型 */
enum class Glyph {
    XIAOLIUREN, WUXING, QIDU, JINKOU, QIANXU, XIAOQIMEN, GUIZANGYI
}

fun glyphRes(g: Glyph): Int = when (g) {
    Glyph.XIAOLIUREN -> R.drawable.ic_g_xiaoliuren
    Glyph.WUXING -> R.drawable.ic_g_wuxing
    Glyph.QIDU -> R.drawable.ic_g_qidu
    Glyph.JINKOU -> R.drawable.ic_g_qidu   // 首页走字符「金」，此为兜底
    Glyph.QIANXU -> R.drawable.ic_g_qianxu
    Glyph.XIAOQIMEN -> R.drawable.ic_g_qidu // 首页走字符「奇」，此为兜底
    Glyph.GUIZANGYI -> R.drawable.ic_g_qidu // 首页走字符「归」，此为兜底
}
