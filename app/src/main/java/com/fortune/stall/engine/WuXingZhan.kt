package com.fortune.stall.engine

import com.fortune.stall.engine.jishiyu.AlmanacData.NAYIN
import com.fortune.stall.engine.jishiyu.BaziChart
import com.fortune.stall.util.LunarCalendar
import java.time.LocalDateTime

/**
 * 五行占 —— 四数 + 主位，四象（主/客/介/辅）配五行、六亲、旺衰、长生。
 *
 * 算法来源：yicepan.com/wuxingzhan 前端逆向 + 后端 /api/pan.php 实调采样。
 * 225 组样本（数字起课 97、时间起课 128）逐字段比对：四数映射、主位排布、
 * 六亲、旺衰、长生十二宫、四空、基本关系 100% 命中。
 */
object WuXingZhan {
    enum class Mode(val label: String) { NUMBER("数字起课"), TIME("时间起课") }

    data class Pillar(val name: String, val gz: String, val xk: String, val ny: String)

    data class Yao(
        val num: Int, val type: String, val wuxing: String,
        val liuqin: String, val status: String, val changsheng: String,
        val isFourGreatVoid: Boolean
    ) {
        /** 网页只显示长生首字（冠带→冠、帝旺→帝） */
        val changshengShort: String get() = changsheng.take(1)
    }

    data class Relation(val title: String, val rel: String, val target: String)

    data class Chart(
        val mode: Mode, val digits: List<Int>, val displayNums: List<Int>,
        val zhu: Int, val recommendedZhu: Int,
        val pillars: List<Pillar>, val fourGreatVoid: String,
        val yaos: List<Yao>, val relations: List<Relation>,
        val solarText: String, val lunarText: String
    )

    private val GAN = LunarCalendar.TIANGAN
    private val ZHI = LunarCalendar.DIZHI
    private val GANZHI60 = List(60) { LunarCalendar.ganZhi(it) }
    private val SHENG = mapOf("木" to "火", "火" to "土", "土" to "金", "金" to "水", "水" to "木")
    private val KE = mapOf("木" to "土", "土" to "水", "水" to "火", "火" to "金", "金" to "木")
    private val GAN_WX = LunarCalendar.GAN_WUXING
    private val NUM_WX = arrayOf("水", "火", "木", "金", "土") // 1/6水 2/7火 3/8木 4/9金 5/10土
    private val CHANGSHENG = arrayOf("长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养")
    // 五行长生十二宫起点地支索引：木亥、火寅、金巳、水/土申
    private val CS_START = mapOf("木" to 11, "火" to 2, "金" to 5, "水" to 8, "土" to 8)
    // 主位 1-4 → 四个数位的四象（网页 API 采样固定表）
    private val TYPES = arrayOf(
        arrayOf("主", "介", "客", "辅"),
        arrayOf("辅", "主", "介", "客"),
        arrayOf("客", "介", "主", "辅"),
        arrayOf("辅", "客", "介", "主")
    )
    private val XUN_KONG = mapOf("甲子" to "戌亥", "甲戌" to "申酉", "甲申" to "午未",
        "甲午" to "辰巳", "甲辰" to "寅卯", "甲寅" to "子丑")

    /** 第 pos 位（1-4）原始数 0-9 → 显示数 1-10；前两位取 1-5，后两位取 6-10 */
    fun displayValue(pos: Int, value: Int): Int {
        val v = if (value == 0) 10 else value
        return if (pos == 1 || pos == 2) (v - 1) % 5 + 1 else (v - 1) % 5 + 6
    }

    /** 主位推荐：第二数与第三数显示值之和 mod 4（余 0 取 4），与网页 updateZhuRecommendation 一致 */
    fun recommendZhu(digits: List<Int>): Int {
        if (digits.size != 4) return 1
        val sum = displayValue(2, digits[1]) + displayValue(3, digits[2])
        val r = sum % 4
        return if (r == 0) 4 else r
    }

    private fun xunkong(gz: String): String {
        val idx = GANZHI60.indexOf(gz)
        if (idx < 0) return ""
        return (XUN_KONG[GANZHI60[idx / 10 * 10]] ?: "") + "空"
    }

    /** 旬空五行：甲子/甲午旬水空，甲申/甲寅旬金空，甲戌/甲辰旬无 */
    private fun fourGreatVoid(dayGz: String): String {
        val idx = GANZHI60.indexOf(dayGz)
        if (idx < 0) return "无"
        return when (GANZHI60[idx / 10 * 10][1].toString()) {
            "子", "午" -> "水空"
            "申", "寅" -> "金空"
            else -> "无"
        }
    }

    /** 六亲：以主位五行为「我」 */
    private fun liuqin(me: String, other: String): String = when {
        other == me -> "兄"
        SHENG[other] == me -> "父"
        SHENG[me] == other -> "子"
        KE[other] == me -> "官"
        else -> "妻"
    }

    /** 旺相休囚死：日干五行为当令 */
    private fun status(dayGan: String, wx: String): String {
        val me = GAN_WX[dayGan] ?: return ""
        return when {
            wx == me -> "旺"
            SHENG[me] == wx -> "相"
            SHENG[wx] == me -> "休"
            KE[me] == wx -> "死"
            else -> "囚"
        }
    }

    /** 主 vs 目标的关系措辞（网页 rel：被生/生/被克/克/同） */
    private fun relation(me: String, other: String): String = when {
        other == me -> "同"
        SHENG[other] == me -> "被生"
        SHENG[me] == other -> "生"
        KE[other] == me -> "被克"
        else -> "克"
    }

    /** 时间起课四数：网页口径 —— 前两位用「年干支+农历日+时支」，后两位用「农历年/月/日(+时支)」 */
    private fun timeDigits(dt: LocalDateTime): List<Int> {
        val lun = LunarCalendar.fromDateTime(dt)
        val ly = lun.year % 5
        val lm = lun.month % 5
        val ld = lun.day % 5
        val hz = SiPanXiaoLiuRen.hourIndex(dt.hour) % 5
        val yearGz = BaziChart.fourPillars(dt)[0]
        val yg = (GAN.indexOf(yearGz[0].toString()) + 1) % 5
        val yz = (ZHI.indexOf(yearGz[1].toString()) + 1) % 5
        val yearPart = (4 * yg + yz) % 5
        return listOf(
            (ld + hz + yearPart) % 5 + 1,
            (lm + ld + hz + yearPart) % 5 + 1,
            (ly + lm + ld) % 5 + 1,
            (ly + lm + ld + hz) % 5 + 1
        )
    }

    /** 时间起课主位：(农历日 + 时辰序号 + 3) mod 4 + 1，网页后端口径，63 组采样全中 */
    private fun timeZhu(dt: LocalDateTime): Int {
        val lun = LunarCalendar.fromDateTime(dt)
        val hz = SiPanXiaoLiuRen.hourIndex(dt.hour)
        return (lun.day + hz + 3) % 4 + 1
    }

    fun cast(mode: Mode, dt: LocalDateTime, digits: List<Int> = emptyList(), zhu: Int = 0): Chart {
        val gz = BaziChart.fourPillars(dt) // 年柱立春界、月柱节气界、时柱晚子换日干
        val dayGz = gz[2]
        val ds = if (mode == Mode.TIME) timeDigits(dt) else digits
        require(ds.size == 4 && ds.all { it in 0..9 }) { "请完整选择起课四数（0-9）" }
        val recommended = if (mode == Mode.TIME) timeZhu(dt) else recommendZhu(ds)
        val z = if (zhu in 1..4) zhu else recommended
        val display = (1..4).map { displayValue(it, ds[it - 1]) }
        val types = TYPES[z - 1]

        val fv = fourGreatVoid(dayGz)
        val hourZhi = LunarCalendar.hourToZhi(dt.hour)
        val hi = ZHI.indexOf(hourZhi)
        val selfIndex = types.indexOf("主")
        val me = NUM_WX[(display[selfIndex] - 1) % 5]
        val yaos = (0..3).map { i ->
            val num = display[i]
            val wx = NUM_WX[(num - 1) % 5]
            Yao(
                num = num, type = types[i], wuxing = wx,
                liuqin = if (types[i] == "主") "身" else liuqin(me, wx),
                status = status(dayGz[0].toString(), wx),
                changsheng = CHANGSHENG[(hi - (CS_START[wx] ?: 8) + 12) % 12],
                isFourGreatVoid = fv != "无" && wx == fv[0].toString()
            )
        }
        val relationList = listOf("客", "介", "辅").map { t ->
            val tw = yaos.first { it.type == t }.wuxing
            Relation("主${t}关系：", relation(me, tw), t)
        }
        val lun = LunarCalendar.fromDateTime(dt)
        return Chart(
            mode = mode, digits = ds, displayNums = display, zhu = z, recommendedZhu = recommended,
            pillars = listOf("年", "月", "日", "时").mapIndexed { i, name ->
                Pillar(name, gz[i], xunkong(gz[i]), NAYIN[gz[i]] ?: "")
            },
            fourGreatVoid = fv, yaos = yaos, relations = relationList,
            solarText = "${dt.monthValue}月${dt.dayOfMonth}日 ${hourZhi}时",
            lunarText = "农历${LunarCalendar.cnNumber(lun.month)}月${LunarCalendar.cnNumber(lun.day)}日 ${hourZhi}时"
        )
    }

    fun faceText(c: Chart): String = buildString {
        appendLine("【五行占 · ${c.mode.label}】")
        appendLine("起课：${c.solarText}（${c.lunarText}）")
        appendLine("四柱：${c.pillars.joinToString(" ") { it.gz }}")
        appendLine("四数：${c.digits.joinToString(" / ")}　主位：${c.zhu}")
        if (c.fourGreatVoid != "无") appendLine("四空：${c.fourGreatVoid}")
        appendLine()
        c.yaos.forEach { y ->
            appendLine("${y.num} ${y.type} ${y.wuxing} ${y.liuqin} ${y.status} ${y.changshengShort}" +
                if (y.isFourGreatVoid) "（空）" else "")
        }
        appendLine()
        c.relations.forEach { appendLine("${it.title} 主（${it.rel}）${it.target}") }
    }
}
