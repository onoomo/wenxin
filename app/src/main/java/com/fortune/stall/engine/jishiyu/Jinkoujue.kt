package com.fortune.stall.engine.jishiyu

import com.fortune.stall.util.SolarTerm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 金口诀（大六壬金口诀）离线排盘 —— 与 onoomo/wenxin 静态/金口诀 本地引擎.js 同源
 * 规则已用 26 个服务端样本逐字段验证（十二贵神常量表/昼夜贵人/顺逆/月将加时/五子遁/
 * 四大空亡=旬中缺的纳音五行/用爻时支奇偶+甲子日翻转/晚子时日柱进一天/节气月支旺衰）
 */
object Jinkoujue {
    val ZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    val GAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    val GODS = arrayOf("贵人", "腾蛇", "朱雀", "六合", "勾陈", "青龙", "天空", "白虎", "太常", "玄武", "太阴", "天后")
    val GODZHI = arrayOf("丑", "巳", "午", "卯", "辰", "寅", "戌", "申", "未", "子", "酉", "亥")
    val JNAMES = mapOf(
        "子" to "神后", "丑" to "大吉", "寅" to "功曹", "卯" to "太冲", "辰" to "天罡", "巳" to "太乙",
        "午" to "胜光", "未" to "小吉", "申" to "传送", "酉" to "从魁", "戌" to "河魁", "亥" to "登明"
    )
    /** 昼贵/夜贵支 */
    val GUI = mapOf(
        "甲" to arrayOf("丑", "未"), "戊" to arrayOf("丑", "未"), "庚" to arrayOf("丑", "未"),
        "乙" to arrayOf("子", "申"), "己" to arrayOf("子", "申"),
        "丙" to arrayOf("亥", "酉"), "丁" to arrayOf("亥", "酉"),
        "壬" to arrayOf("巳", "卯"), "癸" to arrayOf("巳", "卯"), "辛" to arrayOf("午", "寅")
    )
    /** 五子遁遁干起点：甲己起甲子，乙庚丙子，丙辛戊子，丁壬庚子，戊癸壬子 */
    val DUN = mapOf("甲" to 0, "己" to 0, "乙" to 2, "庚" to 2, "丙" to 4, "辛" to 4, "丁" to 6, "壬" to 6, "戊" to 8, "癸" to 8)
    val WXG = mapOf("甲" to "木", "乙" to "木", "丙" to "火", "丁" to "火", "戊" to "土", "己" to "土",
        "庚" to "金", "辛" to "金", "壬" to "水", "癸" to "水")
    val WXZ = mapOf("子" to "水", "丑" to "土", "寅" to "木", "卯" to "木", "辰" to "土", "巳" to "火",
        "午" to "火", "未" to "土", "申" to "金", "酉" to "金", "戌" to "土", "亥" to "水")

    data class Palace(
        val zhi: String,
        val renYuan: String, val renWs: String,
        val guiName: String, val guiZhi: String, val guiGan: String, val guiWs: String,
        val jiangName: String, val jiangZhi: String, val jiangGan: String, val jiangWs: String,
        val diFenWs: String,
        val isYongGui: Boolean,   // 该宫贵神为用
        val isYongJiang: Boolean  // 该宫将神为用
    )

    data class Result(
        val siZhu: List<String>,
        val lunarDate: String,
        val solarDate: String,
        val xunkong: String,
        val yearXunKong: String,
        val riXun: String,
        val siDaKongWang: String,
        val yueJiang: String,
        val diFen: String,
        val yongMode: String,          // 「贵神为用」/「将神为用」
        val palaces: List<Palace>,
        val selectedIndex: Int,
        val monthZhi: String,
        val isDayGui: Boolean
    )

    private fun zhiIdx(z: String) = ZHI.indexOf(z)
    private fun ganIdx(g: String) = GAN.indexOf(g)
    private fun gz(i: Int): String = GAN[((i % 10) + 10) % 10] + ZHI[((i % 12) + 12) % 12]

    private fun nayin(gzStr: String): String? = AlmanacData.NAYIN[gzStr]

    private fun wsTable(mb: String): Map<String, String> = when (mb) {
        "辰", "未", "戌", "丑" -> mapOf("土" to "旺", "金" to "相", "火" to "休", "木" to "囚", "水" to "死")
        "寅", "卯" -> mapOf("木" to "旺", "火" to "相", "水" to "休", "金" to "囚", "土" to "死")
        "巳", "午" -> mapOf("火" to "旺", "土" to "相", "木" to "休", "水" to "囚", "金" to "死")
        "申", "酉" -> mapOf("金" to "旺", "水" to "相", "土" to "休", "火" to "囚", "木" to "死")
        else -> mapOf("水" to "旺", "木" to "相", "金" to "休", "土" to "囚", "火" to "死")
    }

    /** 排盘。lunarInput 非空时为阴历输入 (月, 日, 闰)，按 dt.year 农历年换算阳历。 */
    fun paipan(dt: LocalDateTime, yueJiangNum: Int, diFenNum: Int, lunarInput: Triple<Int, Int, Boolean>? = null): Result {
        val solarDt: LocalDateTime = if (lunarInput != null) {
            lunarToSolar(lunarInput.first, lunarInput.second, lunarInput.third, dt.year)
                ?.atTime(dt.hour, dt.minute) ?: dt
        } else dt

        // ---- 四柱（晚子时日柱进一天）----
        val hourShift = solarDt.hour >= 23
        val dayAnchorDt = solarDt.toLocalDate().plusDays(if (hourShift) 1L else 0L)
        val dayIdx = ChronoUnit.DAYS.between(LocalDate.of(2000, 1, 7), dayAnchorDt).toInt()
        val dayGZ = gz(dayIdx)
        val rg = dayGZ[0].toString()

        // 年柱：立春为界（节气精确时刻）
        val yearNum = run {
            val lc = SolarTerm.termTime(solarDt.year, "立春")
            if (lc != null && solarDt >= lc) solarDt.year else solarDt.year - 1
        }
        val yearGZ = gz(yearNum - 4)
        // 月柱：节气月支 + 五虎遁
        val range = SolarTerm.rangeAt(solarDt)
        val mb = monthZhiOf(range?.from?.name ?: "")
        val WH = mapOf("甲" to "丙", "己" to "丙", "乙" to "戊", "庚" to "戊", "丙" to "庚", "辛" to "庚", "丁" to "壬", "壬" to "壬", "戊" to "甲", "癸" to "甲")
        val mStart = ganIdx(WH[yearGZ[0].toString()] ?: "丙")
        val monthGZ = GAN[(mStart + ((zhiIdx(mb) - 2 + 12) % 12)) % 10] + mb
        // 时柱：五子遁（用进位后的日干）
        val hIdx = ((solarDt.hour + 1) / 2) % 12
        val shiStart = (ganIdx(rg) % 5) * 2
        val hourGZ = GAN[(shiStart + hIdx) % 10] + ZHI[hIdx]
        val siZhu = listOf(yearGZ, monthGZ, dayGZ, hourGZ)

        // ---- 旬 / 空亡 / 四大空亡 ----
        val dayIdxInJiazi = ((dayIdx % 60) + 60) % 60
        val xunStart = dayIdxInJiazi - dayIdxInJiazi % 12
        val riXun = gz(xunStart)
        val kong = ZHI[(xunStart % 12 + 10) % 12] + ZHI[(xunStart % 12 + 11) % 12]
        val yearIdxInJiazi = (((yearNum - 4) % 60) + 60) % 60
        val yXunStart = yearIdxInJiazi - yearIdxInJiazi % 12
        val yearXunKong = ZHI[(yXunStart % 12 + 10) % 12] + ZHI[(yXunStart % 12 + 11) % 12]
        val seen = mutableSetOf<String>()
        for (i in 0..9) nayin(gz(xunStart + i))?.let { seen.add(it.takeLast(1)) }
        val missing = listOf("金", "木", "水", "火", "土").firstOrNull { it !in seen } ?: ""

        // ---- 贵人 / 顺逆 ----
        val isDayGui = hIdx in 3..8
        val guiZhiGui = GUI[rg]!!.let { if (isDayGui) it[0] else it[1] }
        val O = zhiIdx(guiZhiGui)
        val shun = O >= 11 || O <= 4

        // ---- 用爻模式（时支阴阳；甲子日翻转）----
        val jkInv = dayGZ == "甲子"
        val fuYong = ((hIdx % 2 == 1) != jkInv)   // true = 将神为用

        val wt = wsTable(mb)
        val yj = (yueJiangNum - 1 + 12) % 12
        val dfIdx = (diFenNum - 1 + 12) % 12
        val startGan = DUN[rg]!!
        val palaces = mutableListOf<Palace>()
        for (i in 0..11) {
            val k = if (shun) ((i - O) % 12 + 12) % 12 else ((O - i) % 12 + 12) % 12
            val gname = GODS[k]; val gzhi = GODZHI[k]
            val jz = ((yj + i - hIdx) % 12 + 12) % 12
            val jZ = ZHI[jz]
            val renGan = GAN[(startGan + i) % 10]
            fun dunZhi(z: String) = GAN[(startGan + zhiIdx(z)) % 10]
            val guiYong = !fuYong && (JK_TRIO(gname) != (if (jkInv) 0 else 2))
            val jiangYong = fuYong || JK_TRIO(gname) == (if (jkInv) 0 else 2)
            palaces.add(Palace(
                zhi = ZHI[i],
                renYuan = renGan, renWs = wt[WXG[renGan]] ?: "",
                guiName = gname, guiZhi = gzhi, guiGan = dunZhi(gzhi), guiWs = wt[WXZ[gzhi]] ?: "",
                jiangName = JNAMES[jZ] ?: "", jiangZhi = jZ, jiangGan = dunZhi(jZ), jiangWs = wt[WXZ[jZ]] ?: "",
                diFenWs = wt[WXZ[ZHI[i]]] ?: "",
                isYongGui = guiYong, isYongJiang = jiangYong
            ))
        }
        val lunar = com.fortune.stall.util.LunarCalendar.fromDateTime(solarDt)
        val lunarStr = lunarCn(lunar.year, lunar.month, lunar.day, lunar.isLeap)
        return Result(
            siZhu = siZhu, lunarDate = lunarStr, solarDate = solarDt.toLocalDate().toString(),
            xunkong = kong, yearXunKong = yearXunKong, riXun = riXun, siDaKongWang = missing,
            yueJiang = ZHI[yj], diFen = ZHI[dfIdx],
            yongMode = if (fuYong) "将神为用" else "贵神为用",
            palaces = palaces, selectedIndex = dfIdx, monthZhi = mb, isDayGui = isDayGui
        )
    }

    private fun JK_TRIO(g: String): Int = when (g) {
        "腾蛇", "六合", "天后" -> 0
        "贵人", "太常", "太阴" -> 2
        else -> 1
    }

    private fun monthZhiOf(jieName: String): String = when (jieName) {
        "小寒", "大寒" -> "丑"
        "立春", "雨水" -> "寅"
        "惊蛰", "春分" -> "卯"
        "清明", "谷雨" -> "辰"
        "立夏", "小满" -> "巳"
        "芒种", "夏至" -> "午"
        "小暑", "大暑" -> "未"
        "立秋", "处暑" -> "申"
        "白露", "秋分" -> "酉"
        "寒露", "霜降" -> "戌"
        "立冬", "小雪" -> "亥"
        else -> "子"
    }

    private val CN_NUM = arrayOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九")
    private fun lunarCn(y: Int, m: Int, d: Int, leap: Boolean): String {
        val ys = y.toString().map { CN_NUM[it.toString().toInt()] }.joinToString("")
        val ms = when (m) { 1 -> "正"; 11 -> "冬"; 12 -> "腊"; else -> CN_NUM[m] }
        val ds = when {
            d == 10 -> "初十"; d == 20 -> "二十"; d == 30 -> "三十"
            d < 10 -> "初" + CN_NUM[d]
            d < 20 -> "十" + CN_NUM[d - 10]
            d < 30 -> "廿" + CN_NUM[d - 20]
            else -> "卅" + CN_NUM[d - 30]
        }
        return (if (leap) "闰" else "") + ys + "年" + ms + "月" + ds
    }

    /** 阴历→阳历：在目标农历年前后扫描匹配 */
    fun lunarToSolar(m: Int, d: Int, leap: Boolean, yearHint: Int): LocalDate? {
        for (yOff in listOf(0, -1, 1)) {
            var cur = LocalDate.of(yearHint + yOff, 1, 1)
            for (i in 0 until 500) {
                val lc = com.fortune.stall.util.LunarCalendar.fromDateTime(cur.atTime(12, 0))
                if (lc.month == m && lc.day == d && lc.isLeap == leap && lc.year == yearHint) return cur
                cur = cur.plusDays(1)
            }
        }
        return null
    }
}
