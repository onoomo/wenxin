package com.fortune.stall.engine.guizangyi

import com.fortune.stall.engine.jishiyu.AlmanacData
import com.fortune.stall.util.LunarCalendar
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 归藏易（九宫归藏易）离线引擎。
 * 依据易学工具服务端 GET /guizangyi/index 全量 90 宫响应还原：
 *   num(i) = (i+1)*10 + num9 第 i 位；九宫字诀/旺衰/吉凶/断语只依赖 num，与日期无关；
 *   日期仅决定四柱、旬空、纳音与 12 年流年窗口（pageDown 每次平移 12 年）。
 */
object GuiZangYi {
    private const val GAN = "甲乙丙丁戊己庚辛壬癸"
    private const val ZHI = "子丑寅卯辰巳午未申酉戌亥"
    private val XUNKONG_GROUPS = arrayOf("戌亥", "申酉", "午未", "辰巳", "寅卯", "子丑")
    private val LUNAR_MONTH = arrayOf("", "正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    private val CN_DIGIT = arrayOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九")

    data class Pillar(val label: String, val gz: String, val xunkong: String, val naYin: String)
    data class YearItem(val zhi: String, val num: Int)
    data class Result(
        val num9: String,
        val solarDate: String,
        val lunarDate: String,
        val pillars: List<Pillar>,
        /** 按 one..nine 顺序的九宫，num = 宫序*10 + num9 对应位 */
        val gongs: List<GzyGong>,
        /** 12 年流年窗口 */
        val yearWindow: List<YearItem>,
        val pageDown: Int
    ) {
        val bazi: String get() = pillars.joinToString(" ") { it.gz }
    }

    /** 六十甲子旬空（两字，如「戌亥」） */
    fun xunkongOf(gz: String): String {
        if (gz.length < 2) return ""
        val g = GAN.indexOf(gz[0]); val z = ZHI.indexOf(gz[1])
        if (g < 0 || z < 0) return ""
        for (i in 0..59) if (i % 10 == g && i % 12 == z) return XUNKONG_GROUPS[i / 10]
        return ""
    }

    private fun gan(offset: Int): Char = GAN[Math.floorMod(offset, 10)]
    private fun zhi(offset: Int): Char = ZHI[Math.floorMod(offset, 12)]

    /** 九宫起数：num9 必须为 9 位数字，返回 9 个 10..99 的宫数 */
    fun palaceNums(num9: String): List<Int> {
        val s = num9.filter { it.isDigit() }.padStart(9, '0').take(9)
        require(s.length == 9) { "请输入 9 位数字" }
        return (0..8).map { (it + 1) * 10 + (s[it] - '0') }
    }

    /**
     * 离线起盘。
     * @param num9 9 位数字
     * @param solar 公历起课时间
     * @param pageDown 流年窗口翻页，0 为当前年起 12 年，±1 平移 12 年
     */
    fun cast(num9: String, solar: LocalDateTime, pageDown: Int = 0): Result {
        val digits = num9.filter { it.isDigit() }.take(9)
        require(digits.length == 9) { "请输入 9 位数字" }
        val lun = LunarCalendar.fromDateTime(solar)
        val pillars = listOf(
            Pillar("年", lun.yearGanZhi, xunkongOf(lun.yearGanZhi), AlmanacData.NAYIN[lun.yearGanZhi] ?: ""),
            Pillar("月", lun.monthGanZhi, xunkongOf(lun.monthGanZhi), AlmanacData.NAYIN[lun.monthGanZhi] ?: ""),
            Pillar("日", lun.dayGanZhi, xunkongOf(lun.dayGanZhi), AlmanacData.NAYIN[lun.dayGanZhi] ?: ""),
            Pillar("时", lun.hourGanZhi, xunkongOf(lun.hourGanZhi), AlmanacData.NAYIN[lun.hourGanZhi] ?: "")
        )
        val gongs = palaceNums(digits).map { GzyTable.of(it)!! }
        // 服务端规则：窗口首项 = 起课公历年 + pageDown*12，其地支取起课时刻的农历年太岁地支，逐年顺推
        val startYear = solar.year + pageDown * 12
        val baseZhi = ZHI.indexOf(lun.yearGanZhi.getOrNull(1).toString())
        val window = (0..11).map { k ->
            YearItem(zhi = zhi(baseZhi + k).toString(), num = startYear + k)
        }
        val yearText = lun.year.toString().map { CN_DIGIT[it - '0'] }.joinToString("")
        val dayText = when {
            lun.day <= 10 -> "初" + CN_DIGIT[lun.day]
            lun.day < 20 -> "十" + CN_DIGIT[lun.day - 10]
            lun.day == 20 -> "二十"
            lun.day < 30 -> "廿" + CN_DIGIT[lun.day - 20]
            else -> "三十"
        }
        val lunarText = "农历${yearText}年" +
            (if (lun.isLeap) "闰" else "") + LUNAR_MONTH[lun.month] + "月" +
            dayText + " " + lun.hourZhi + "时"
        return Result(
            num9 = digits,
            solarDate = solar.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
            lunarDate = lunarText,
            pillars = pillars,
            gongs = gongs,
            yearWindow = window,
            pageDown = pageDown
        )
    }
}
