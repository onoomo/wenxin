package com.fortune.stall.engine.jishiyu

import com.fortune.stall.util.LunarCalendar
import com.fortune.stall.util.SolarTerm
import java.time.LocalDateTime

/** 四柱计算（年立春、月节、日干支、晚子换日）—— 供五行占使用。 */
object BaziChart {
    /**
     * 八字四柱（1:1 lunar.js EightChar 默认 getYear/getMonth/getDay/getTime）：
     * - 年柱以「立春」精确时刻为界；
     * - 月柱以十二「节」精确时刻为界，月干五虎遁；
     * - 日柱用公历日干支；
     * - 时柱五鼠遁，晚子时(23时)用次日日干起时干。
     */
    fun fourPillars(dt: LocalDateTime, termOffsetSeconds: (Int) -> Double = { 0.0 }): List<String> {
        val gan = LunarCalendar.TIANGAN; val zhi = LunarCalendar.DIZHI
        // 年柱：立春时刻为界
        val lichun = SolarTerm.termTime(dt.year, "立春")?.plusNanos(Math.round(termOffsetSeconds(dt.year) * 1_000_000_000.0))
        val gzYear = if (lichun != null && !dt.isAfter(lichun)) dt.year - 1 else dt.year
        val yearIdx = gzYear - 4
        val yearGz = LunarCalendar.ganZhi(yearIdx)
        val yearGanIdx = ((yearIdx % 10) + 10) % 10

        // 月柱：找 <= dt 的最近一个「节」(精确时刻)，定月支
        val jie = arrayOf(
            "小寒" to 1, "立春" to 2, "惊蛰" to 3, "清明" to 4, "立夏" to 5, "芒种" to 6,
            "小暑" to 7, "立秋" to 8, "白露" to 9, "寒露" to 10, "立冬" to 11, "大雪" to 0
        )
        var best: LocalDateTime? = null
        var monthZhiIdx = 1
        for (yy in (dt.year - 1)..(dt.year + 1)) for ((name, zi) in jie) {
            val t = SolarTerm.termTime(yy, name)?.plusNanos(Math.round(termOffsetSeconds(yy) * 1_000_000_000.0)) ?: continue
            if (t.isBefore(dt) && (best == null || t.isAfter(best))) { best = t; monthZhiIdx = zi }
        }
        // 五虎遁：寅月干 = (yearGan%5)*2+2
        val yinGanStart = (yearGanIdx % 5) * 2 + 2
        var diff = monthZhiIdx - 2; if (diff < 0) diff += 12
        val monthGanIdx = (yinGanStart + diff) % 10
        val monthGz = gan[monthGanIdx] + zhi[monthZhiIdx]

        // 日柱
        val dayGz = LunarCalendar.fromDateTime(dt).dayGanZhi
        val dayGanIdx = gan.indexOf(dayGz[0].toString())

        // 时柱：晚子时(23)用次日日干
        val hourZhiIdx = ((dt.hour + 1) / 2) % 12
        val stemForHour = if (dt.hour == 23) (dayGanIdx + 1) % 10 else dayGanIdx
        val hourStart = (stemForHour % 5) * 2
        val hourGz = gan[(hourStart + hourZhiIdx) % 10] + zhi[hourZhiIdx]

        return listOf(yearGz, monthGz, dayGz, hourGz)
    }
}
