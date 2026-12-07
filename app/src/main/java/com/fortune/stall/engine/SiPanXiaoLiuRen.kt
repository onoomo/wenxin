package com.fortune.stall.engine

import com.fortune.stall.util.LunarCalendar
import com.fortune.stall.engine.jishiyu.AlmanacData.NAYIN
import java.time.LocalDateTime

/**
 * 四盘小六壬 —— 六宫全排引擎。
 * 算法来源：yicepan.com/sipanxiaoliuren 前端逆向 + 后端 API 实调采样
 * （时间起课 67 组、三数 7 组、单数 19 组，公式 100% 命中）。
 *
 * 与 [XiaoLiuRen]（传统三宫马前课）、[DaoJiaLiuRen]（道家六宫）是三套独立体系。
 */
object SiPanXiaoLiuRen {
    val GONGS = arrayOf("大安", "留连", "速喜", "赤口", "小吉", "空亡")
    // 网页前端固定盘面顺序（195/195 样本验证，与落宫无关）：留连 速喜 赤口 / 大安 空亡 小吉
    val DISPLAY_ORDER = intArrayOf(1, 2, 3, 0, 5, 4)
    private val GONG_WUXING = mapOf("大安" to "木", "留连" to "土", "速喜" to "火",
        "赤口" to "金", "小吉" to "水", "空亡" to "土")
    // 六神：宫地支固定映射（与落宫、时间无关）
    private val GOD = mapOf("寅" to "青龙", "卯" to "青龙", "巳" to "朱雀", "午" to "朱雀",
        "辰" to "勾陈", "丑" to "勾陈", "未" to "腾蛇", "戌" to "腾蛇",
        "申" to "白虎", "酉" to "白虎", "子" to "玄武", "亥" to "玄武")
    private val GOD_NOTE = mapOf("青龙" to "吉昌", "朱雀" to "热烈", "勾陈" to "阻碍",
        "腾蛇" to "虚假", "白虎" to "打破", "玄武" to "暗昧")
    // 五星基准序（宫 index 0-5），由日落宫 d 旋转：star(i) = BASE[(i-d+6)%6]
    private val BASE_STAR = arrayOf("辅木", "英火", "芮土", "柱金", "蓬水", "任空")
    private val STAR_WUXING = mapOf("辅木" to "木", "英火" to "火", "芮土" to "土",
        "柱金" to "金", "蓬水" to "水", "任空" to "")
    private val SHENG = mapOf("木" to "火", "火" to "土", "土" to "金", "金" to "水", "水" to "木")
    private val KE = mapOf("木" to "土", "土" to "水", "水" to "火", "火" to "金", "金" to "木")
    // 六亲注释模式（API 采样验证）：key=模式，value=(六亲 → 注解词)
    val NOTE_MODE_LABELS = linkedMapOf(
        "default" to "默认", "love_male" to "感情（男问）", "love_female" to "感情（女问）",
        "career" to "事业", "fortune" to "运势")
    private val NOTE_MODES = mapOf(
        "default" to mapOf("自身" to "整体", "父母" to "贵人", "兄弟" to "同我", "子孙" to "结果", "妻财" to "状态", "官鬼" to "阻碍"),
        "love_male" to mapOf("自身" to "整体", "父母" to "联系", "兄弟" to "同我", "子孙" to "结果", "妻财" to "女方", "官鬼" to "状态"),
        "love_female" to mapOf("自身" to "整体", "父母" to "联系", "兄弟" to "同我", "子孙" to "结果", "妻财" to "状态", "官鬼" to "男方"),
        "career" to mapOf("自身" to "整体", "父母" to "公司", "兄弟" to "同事", "子孙" to "工资", "妻财" to "状态", "官鬼" to "领导"),
        "fortune" to mapOf("自身" to "整体", "父母" to "贵人", "兄弟" to "同伴", "子孙" to "心情", "妻财" to "钱财", "官鬼" to "阻碍"))
    // 六亲完整映射：自身宫地支五行 → 他宫具体地支 → 六亲（52 条，API 采样 100% 验证）。
    // 关键：土宫必须区分丑辰未戌，不能只用五行（土宫"兄弟"特例按具体地支分配）。
    private val LIUQIN = mapOf(
        "木" to mapOf("子" to "父母", "丑" to "妻财", "辰" to "兄弟", "巳" to "子孙", "午" to "子孙",
            "未" to "兄弟", "申" to "官鬼", "酉" to "官鬼", "戌" to "妻财", "亥" to "父母"),
        "火" to mapOf("子" to "官鬼", "丑" to "子孙", "寅" to "父母", "卯" to "父母", "辰" to "子孙",
            "未" to "兄弟", "申" to "妻财", "酉" to "妻财", "戌" to "兄弟", "亥" to "官鬼"),
        "土" to mapOf("子" to "妻财", "丑" to "兄弟", "寅" to "官鬼", "卯" to "官鬼", "辰" to "兄弟",
            "巳" to "父母", "午" to "父母", "未" to "兄弟", "申" to "子孙", "酉" to "子孙", "戌" to "兄弟", "亥" to "妻财"),
        "金" to mapOf("子" to "子孙", "丑" to "兄弟", "寅" to "妻财", "卯" to "妻财", "辰" to "父母",
            "巳" to "官鬼", "午" to "官鬼", "未" to "父母", "戌" to "兄弟", "亥" to "子孙"),
        "水" to mapOf("丑" to "兄弟", "寅" to "子孙", "卯" to "子孙", "辰" to "兄弟", "巳" to "妻财",
            "午" to "妻财", "未" to "官鬼", "申" to "父母", "酉" to "父母", "戌" to "官鬼")
    )
    private val GAN = LunarCalendar.TIANGAN
    private val ZHI = LunarCalendar.DIZHI
    private val GANZHI60 = List(60) { LunarCalendar.ganZhi(it) }

    /** 旬空：按该柱所在旬（甲子/甲戌/甲申/甲午/甲辰/甲寅）查空亡二支 */
    private val XUN_KONG = mapOf("甲子" to "戌亥", "甲戌" to "申酉", "甲申" to "午未",
        "甲午" to "辰巳", "甲辰" to "寅卯", "甲寅" to "子丑")
    private fun xunkong(gz: String): String {
        val idx = GANZHI60.indexOf(gz)
        if (idx < 0) return ""
        return (XUN_KONG[GANZHI60[(idx / 10) * 10]] ?: "") + "空"
    }

    enum class Mode(val label: String) { TIME("时间起课"), THREE("三数起课"), SINGLE("单数起课") }

    /** 单宫数据 */
    data class Cell(
        val index: Int, val gong: String, val gongNote: String,
        val stem: String, val branch: String,
        val relative: String, val relativeNote: String,
        val deadGod: String, val deadGodNote: String,
        val star: String, val starStatus: String,
        val isSelf: Boolean, val mark: String
    )

    /** 四柱：干支 + 空亡 + 纳音（对齐网页前端四柱卡） */
    data class Pillar(val name: String, val gz: String, val xk: String, val ny: String)

    /** 整盘 */
    data class Chart(
        val mode: Mode, val inputs: List<Int>,
        val monthPalace: Int?, val dayPalace: Int, val selfPalace: Int,
        val cells: List<Cell>,
        val solarText: String, val lunarText: String, val ganzhiText: String,
        val yearGz: String, val monthGz: String, val dayGz: String, val hourGz: String,
        val pillars: List<Pillar>,
        val noteMode: String = "default"
    )

    /** 时辰序号：子=1 ... 亥=12（23点或0点均子时） */
    fun hourIndex(hour: Int): Int = if (hour == 23 || hour == 0) 1 else (hour + 1) / 2 + 1

    /**
     * 起盘。
     * @param mode 起课模式
     * @param dt 公历时间（三种模式都用于四柱干支；时间模式还用于农历月日时）
     * @param numbers 三数起课的三个数（1-99）
     * @param single 单数起课的数（1-99）
     */
    fun cast(mode: Mode, dt: LocalDateTime, numbers: List<Int> = emptyList(), single: Int = 0,
             noteMode: String = "default"): Chart {
        val lun = LunarCalendar.fromDateTime(dt)
        val notes = NOTE_MODES[noteMode] ?: NOTE_MODES["default"]!!
        val inputs: List<Int>
        val monthPalace: Int?
        val dayPalace: Int
        val selfPalace: Int
        when (mode) {
            Mode.TIME -> {
                val a = kotlin.math.abs(lun.month)   // 农历月
                val b = lun.day                       // 农历日
                val c = hourIndex(dt.hour)            // 时辰序号
                inputs = listOf(a, b, c)
                monthPalace = (a - 1) % 6
                dayPalace = (monthPalace + b - 1) % 6
                selfPalace = (dayPalace + c - 1) % 6
            }
            Mode.THREE -> {
                require(numbers.size == 3) { "三数起课需三个数" }
                val (a, b, c) = numbers
                inputs = numbers
                monthPalace = (a - 1) % 6
                dayPalace = (monthPalace + b - 1) % 6
                selfPalace = (dayPalace + c - 1) % 6
            }
            Mode.SINGLE -> {
                val n = single.coerceAtLeast(1)
                inputs = listOf(n, 6)               // 单数拆为 [n,6]，无月传
                monthPalace = null
                dayPalace = (n - 1) % 6
                selfPalace = (dayPalace + 5) % 6     // = (n+4)%6
            }
        }

        // 自身宫干支 = 时柱干支（128/128 样本验证）；其余宫按六十甲子序号 +2*(i-self)
        val hourGz = lun.hourGanZhi
        val selfJz = jzIndex(hourGz)
        val cells = (0..5).map { i ->
            val off = i - selfPalace
            val step = if (off >= 0) 2 * off else 2 * off + 12  // 六十甲子跨旬修正（402/402 验证）
            val jz = GANZHI60[((selfJz + step) % 60 + 60) % 60]
            val stem = jz[0].toString(); val branch = jz[1].toString()
            val branchWx = LunarCalendar.ZHI_WUXING[branch] ?: ""
            val meWx = LunarCalendar.ZHI_WUXING[hourGz[1].toString()] ?: ""
            val relative = if (i == selfPalace) "自身" else (LIUQIN[meWx]?.get(branch) ?: "兄弟")
            val god = GOD[branch] ?: ""
            val star = BASE_STAR[(i - dayPalace + 6) % 6]
            val starWx = STAR_WUXING[star] ?: ""
            val status = qiStatus(branchWx, starWx)
            val marks = mutableListOf<String>()
            if (monthPalace == i) marks.add("月")
            if (dayPalace == i) marks.add("日")
            if (i == selfPalace) marks.add("时")
            Cell(
                index = i, gong = GONGS[i], gongNote = gongNote(GONGS[i]),
                stem = stem, branch = branch,
                relative = relative, relativeNote = notes[relative] ?: "",
                deadGod = god, deadGodNote = GOD_NOTE[god] ?: "",
                star = star, starStatus = status,
                isSelf = i == selfPalace, mark = marks.joinToString("")
            )
        }

        // 四柱展示数据：干支 + 空亡 + 纳音（对齐网页前端 renderFourPillars）
        val pillars = listOf(
            Pillar("年", lun.yearGanZhi, xunkong(lun.yearGanZhi), NAYIN[lun.yearGanZhi] ?: ""),
            Pillar("月", lun.monthGanZhi, xunkong(lun.monthGanZhi), NAYIN[lun.monthGanZhi] ?: ""),
            Pillar("日", lun.dayGanZhi, xunkong(lun.dayGanZhi), NAYIN[lun.dayGanZhi] ?: ""),
            Pillar("时", lun.hourGanZhi, xunkong(lun.hourGanZhi), NAYIN[lun.hourGanZhi] ?: "")
        )

        return Chart(
            mode = mode, inputs = inputs,
            monthPalace = monthPalace, dayPalace = dayPalace, selfPalace = selfPalace,
            // 盘面按网页前端固定布局 [留连,速喜,赤口,大安,空亡,小吉] 排列；cell.index 保留原宫序供断语查询
            cells = DISPLAY_ORDER.map { cells[it] },
            solarText = "${dt.monthValue}月${dt.dayOfMonth}日 ${lun.hourZhi}时",
            lunarText = "农历${LunarCalendar.cnNumber(kotlin.math.abs(lun.month))}月${LunarCalendar.cnNumber(lun.day)}日 ${lun.hourZhi}时",
            ganzhiText = "${lun.yearGanZhi}年 ${lun.monthGanZhi}月 ${lun.dayGanZhi}日 ${lun.hourGanZhi}时",
            yearGz = lun.yearGanZhi, monthGz = lun.monthGanZhi,
            dayGz = lun.dayGanZhi, hourGz = lun.hourGanZhi,
            pillars = pillars,
            noteMode = noteMode
        )
    }

    private fun jzIndex(gz: String): Int = GANZHI60.indexOf(gz).let { if (it < 0) 0 else it }

    private fun gongNote(g: String) = mapOf(
        "大安" to "保持", "留连" to "反复", "速喜" to "迅速",
        "赤口" to "破碎", "小吉" to "发展", "空亡" to "无果"
    )[g] ?: ""

    /** 气盛气弱：宫地支五行 vs 五星五行；相生气盛、相克气弱、比和/任空无状态 */
    private fun qiStatus(branchWx: String, starWx: String): String = when {
        starWx.isEmpty() || branchWx.isEmpty() -> ""
        branchWx == starWx -> ""
        SHENG[branchWx] == starWx || SHENG[starWx] == branchWx -> "气盛"
        KE[branchWx] == starWx || KE[starWx] == branchWx -> "气弱"
        else -> ""
    }

    /** 生成可复制 / 存档的卦面文本 */
    fun faceText(c: Chart): String = buildString {
        appendLine("【四盘小六壬 · ${c.mode.label}】")
        appendLine("起课：${c.solarText}（${c.lunarText}）")
        appendLine("四柱：${c.ganzhiText}")
        appendLine("三传：${c.inputs.joinToString(" / ")}")
        appendLine("自身宫：${GONGS[c.selfPalace]}　日落宫：${GONGS[c.dayPalace]}" +
            (c.monthPalace?.let { "　月落宫：${GONGS[it]}" } ?: ""))
        appendLine()
        c.cells.forEach { cell ->
            val mk = if (cell.mark.isNotEmpty()) "[${cell.mark}]" else ""
            appendLine("${cell.gong}$mk ${cell.stem}${cell.branch}　${cell.relative}·${cell.deadGod}　${cell.star}${cell.starStatus}")
        }
    }
}
