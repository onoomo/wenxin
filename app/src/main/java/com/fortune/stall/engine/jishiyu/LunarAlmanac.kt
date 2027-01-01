package com.fortune.stall.engine.jishiyu

import com.fortune.stall.util.LunarCalendar
import com.fortune.stall.util.SolarTerm
import java.time.LocalDate
import java.time.LocalDateTime

object LunarAlmanac {
    fun solarMonthGanzhi(dt: LocalDateTime): Pair<String, Int> {
        val zhiSeq = arrayOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")
        // 十二"节"（月首）及其进入的地支月：小寒→丑, 立春→寅, 惊蛰→卯, 清明→辰...
        val jie = arrayOf(
            "小寒" to 1, "立春" to 2, "惊蛰" to 3, "清明" to 4, "立夏" to 5, "芒种" to 6,
            "小暑" to 7, "立秋" to 8, "白露" to 9, "寒露" to 10, "立冬" to 11, "大雪" to 0
        )
        // 找 <= dt 当天的最近一个"节"，取其月支。
        // 原版 lunar.js getMonthInGanZhi 用「日」精度（toYmd 比较）：交接当天整天算新月，不看具体时刻。
        var best: LocalDate? = null
        var monthZhiIdx = 1
        val today = dt.toLocalDate()
        for (yy in (dt.year - 1)..(dt.year + 1)) {
            for ((name, zhi) in jie) {
                val t = SolarTerm.termTime(yy, name) ?: continue
                val td = t.toLocalDate()
                if (!td.isAfter(today) && (best == null || td.isAfter(best))) {
                    best = td; monthZhiIdx = zhi
                }
            }
        }
        // 节气年以立春为界（日精度）：立春当天起属新年，立春前属上一年
        val lichun = SolarTerm.termTime(dt.year, "立春")
        val year = if (lichun != null && dt.toLocalDate().isBefore(lichun.toLocalDate())) dt.year - 1 else dt.year
        val yearGanIdx = ((year - 4) % 10 + 10) % 10
        // 五虎遁: 寅月天干 = (yearGanIdx%5)*2+2
        val yinGanStart = (yearGanIdx % 5) * 2 + 2
        // 月支索引: 子=0 -> 对应 monthGan = yinGanStart + (monthZhiIdx - 2) (寅=2 起)
        var diff = monthZhiIdx - 2
        if (diff < 0) diff += 12
        val monthGanIdx = (yinGanStart + diff) % 10
        val monthGan = LunarCalendar.TIANGAN[monthGanIdx]
        val monthZhi = zhiSeq[monthZhiIdx]
        return Pair(monthGan + monthZhi, monthZhiIdx)
    }

}
