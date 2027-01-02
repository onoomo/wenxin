package com.fortune.stall.engine.xiaoqimen

import com.fortune.stall.engine.jishiyu.BaziChart
import com.fortune.stall.util.LunarCalendar
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 飞宫小奇门排盘引擎 —— 移植自「易学工具 2.0.0」APK（作者已公开授权反编译/修改/二次分发）。
 *
 * 原 APK 为 DCloud/uni-app 打包，核心逻辑位于 app-service.js：
 *  - 结果页模块 df6b：日期归一化、四柱/旬空/生肖/十神、按时支选九宫盘图、数字起宫 baixiao/liuyeargzFun
 *  - 共享数据表模块 9fcf：SYnum / cznum / LSYnum
 *  - 农历八字库模块 1ff9：lunar-javascript（Solar / Lunar / EightChar，默认 sect=2 晚子时换日）
 *  - 盘图：static/pages/xq/1.png ~ 12.png（按八字时柱地支 子→1 … 亥→12）
 *
 * 本移植与 wenxin 现有历法内核对齐：
 *  - 四柱用 BaziChart.fourPillars（立春换年、节换月、真太阳时区间），并补 sect=2 二十三时换日柱
 *  - 农历/公历互转用 LunarCalendar；阴历输入先正确换算为公历，修正了原程序 type=1 沿用农历数字当公历的偏差
 *  - 旬空按甲子旬序反查，修正原表「申酉」组中「壬戊」笔误（应为「壬午」）
 */
object FeiGongXiaoQiMen {
    const val GAN = "甲乙丙丁戊己庚辛壬癸"
    const val ZHI = "子丑寅卯辰巳午未申酉戌亥"
    const val HOURS = "23点,0点,1点,2点,3点,4点,5点,6点,7点,8点,9点,10点,11点,12点,13点,14点,15点,16点,17点,18点,19点,20点,21点,22点"
    val HOUR_NUMBERS = intArrayOf(23, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22)

    /** 洛书数字 → 八卦宫（原 APK 模块 9fcf.LSYnum） */
    data class Palace(
        val num: Int, val text: String, val model: String,
        val sh: String, val month: String, val color: String, val position: String, val cz: String
    ) {
        val label get() = "$text($model)"
    }

    /** 数字起宫结果（原 APK 模块 df6b.baixiao，历史版本保留算法） */
    data class BaiXiao(
        val mgNum: String,
        val qian: Palace, val bai: Palace, val shi: Palace, val ling: Palace,
        val qianWs: String, val baiWs: String, val shiWs: String, val lingWs: String
    ) {
        val palaces get() = listOf(
            Triple("乾", qian, qianWs),
            Triple("白", bai, baiWs),
            Triple("时", shi, shiWs),
            Triple("灵", ling, lingWs)
        )
    }

    data class LiuNian(
        val ganZhi: String,
        val mgNum: String,
        val palaces: List<Palace>
    )

    data class Result(
        val solar: LocalDate,
        val solarDate: String,
        val lunarDate: String,
        val year: String,
        val month: String,
        val day: String,
        val hour: String,
        val wuxing: String,
        val shengxiao: String,
        val shishen: List<String>,
        val week: String,
        val yearNum: String,
        val xunkongYear: String,
        val xunkongDay: String,
        val hourZhi: String,
        /** 1..12，对应 res/drawable-nodpi/xq_1.png … xq_12.png */
        val panIndex: Int,
        val baixiao: BaiXiao
    ) {
        val bazi get() = listOf(year, month, day, hour)
    }

    private val WEEK = arrayOf("", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
    private val LUNAR_MONTH = arrayOf("", "正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    private val CN_NUM = arrayOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九")
    private val WANGXIANG = mapOf(
        "寅" to "木旺、火相、水休、金囚、土死", "卯" to "木旺、火相、水休、金囚、土死",
        "巳" to "火旺、土相、木休、水囚、金死", "午" to "火旺、土相、木休、水囚、金死",
        "申" to "金旺、水相、土休、火囚、木死", "酉" to "金旺、水相、土休、火囚、木死",
        "亥" to "水旺、木相、金休、土囚、火死", "子" to "水旺、木相、金休、土囚、火死",
        "辰" to "土旺、金相、火休、木囚、水死", "未" to "土旺、金相、火休、木囚、水死",
        "戌" to "土旺、金相、火休、木囚、水死", "丑" to "土旺、金相、火休、木囚、水死"
    )
    private val XUNKONG_GROUPS = arrayOf("戌亥", "申酉", "午未", "辰巳", "寅卯", "子丑")
    private val GAN_WX = mapOf(
        "甲" to "木", "乙" to "木", "丙" to "火", "丁" to "火", "戊" to "土",
        "己" to "土", "庚" to "金", "辛" to "金", "壬" to "水", "癸" to "水"
    )
    private val ZHI_WX = LunarCalendar.ZHI_WUXING

    @Suppress("unused")
    private val SY_NUM = arrayOf(
        "甲子" to 84, "甲戌" to 117, "甲申" to 221, "甲午" to 91, "甲辰" to 195, "甲寅" to 130,
        "乙丑" to 162, "乙亥" to 289, "乙酉" to 170, "乙未" to 136, "乙巳" to 84, "乙卯" to 221,
        "丙寅" to 10, "丙子" to 28, "丙戌" to 100, "丙申" to 117, "丙午" to 50, "丙辰" to 63,
        "丁卯" to 42, "丁丑" to 54, "丁亥" to 187, "丁酉" to 36, "丁未" to 180, "丁巳" to 48,
        "戊辰" to 54, "戊寅" to 72, "戊子" to 24, "戊戌" to 204, "戊申" to 187, "戊午" to 56,
        "己巳" to 70, "己卯" to 81, "己丑" to 35, "己亥" to 169, "己酉" to 60, "己未" to 156,
        "庚午" to 72, "庚辰" to 66, "庚寅" to 108, "庚子" to 48, "庚戌" to 238, "庚申" to 78,
        "辛未" to 182, "辛巳" to 54, "辛卯" to 99, "辛丑" to 70, "辛亥" to 135, "辛酉" to 80,
        "壬申" to 221, "壬午" to 91, "壬辰" to 195, "壬寅" to 130, "壬子" to 84, "壬戌" to 117,
        "癸酉" to 170, "癸未" to 136, "癸巳" to 84, "癸卯" to 221, "癸丑" to 162, "癸亥" to 289
    )

    private val CZ_NUM = mapOf(
        "子" to 720, "寅" to 720, "辰" to 720, "未" to 720, "酉" to 720, "亥" to 720,
        "午" to 360, "申" to 360, "戌" to 360, "丑" to 360, "卯" to 360, "巳" to 360
    )

    val LSY_NUM: List<Palace> = listOf(
        Palace(1, "艮", "土", "申,子,辰", "七、十一、三", "brown", "东北", "寅,丑"),
        Palace(2, "兑", "金", "巳,酉,丑", "四、八、十二", "yellow", "西", "酉"),
        Palace(3, "坎", "水", "申,子,辰", "七、十一、三", "blue", "北", "子"),
        Palace(4, "离", "火", "寅,午,戌", "正、五、九", "red", "南", "午"),
        Palace(5, "震", "木", "亥,卯,未", "十、二、六", "green", "东", "卯"),
        Palace(6, "巽", "木", "亥,卯,未", "十、二、六", "green", "东南", "辰,巳"),
        Palace(7, "巽*", "木", "亥,卯,未", "十、二、六", "green", "东南", "辰,巳"),
        Palace(8, "坤", "土", "申,子,辰", "七、十一、三", "brown", "西南", "未,申"),
        Palace(9, "乾", "金", "巳,酉,丑", "四、八、十二", "yellow", "西北", "戌,亥"),
        Palace(0, "艮*", "土", "申,子,辰", "七、十一、三", "brown", "东北", "寅,丑")
    )

    /** 公历起盘；原 APK 将 "HH" 归一为 HH:18:00，此处保持一致 */
    fun cast(solar: LocalDateTime, yearOfLife: Int = solar.year): Result {
        val dt = solar.withMinute(18).withSecond(0).withNano(0)
        val pillars = BaziChart.fourPillars(dt).toMutableList()
        // lunar-javascript EightChar 默认 sect=2：23 时后日柱算次日，时干亦随次日日干
        if (dt.hour == 23) pillars[2] = LunarCalendar.dayGanZhi(dt.toLocalDate().plusDays(1))
        val lun = LunarCalendar.fromDateTime(dt)
        val wuxing = pillars.joinToString(" ") { (GAN_WX[it[0].toString()] ?: "") + (ZHI_WX[it[1].toString()] ?: "") }
        val shishen = pillars.map { shiShen(pillars[2][0], it[0]) }
        val yearNum = "" + gan(yearOfLife - 4) + zhi(yearOfLife - 4)
        val hourZhi = pillars[3][1].toString()
        return Result(
            solar = dt.toLocalDate(),
            solarDate = dt.toLocalDate().toString(),
            lunarDate = "农历${yearInChinese(lun.year)}年" +
                (if (lun.isLeap) "闰" else "") + LUNAR_MONTH[lun.month] + "月" + dayInChinese(lun.day),
            year = pillars[0], month = pillars[1], day = pillars[2], hour = pillars[3],
            wuxing = wuxing,
            shengxiao = lun.zodiac,
            shishen = shishen,
            week = WEEK[dt.dayOfWeek.value],
            yearNum = yearNum,
            xunkongYear = xunkongOf(pillars[0]),
            xunkongDay = xunkongOf(pillars[2]),
            hourZhi = hourZhi,
            panIndex = ZHI.indexOf(hourZhi) + 1,
            baixiao = baixiao(pillars)
        )
    }

    /** 农历起盘：先按农历年月日（含闰月）换算公历，再走同一排盘流程 */
    fun castLunar(
        lunarYear: Int, lunarMonth: Int, lunarDay: Int, isLeap: Boolean, hour: Int,
        yearOfLife: Int = lunarYear
    ): Result? {
        val solar = LunarCalendar.lunarToSolar(lunarYear, lunarMonth, lunarDay, isLeap) ?: return null
        return cast(solar.atTime(hour, 18), yearOfLife)
    }

    /** 日/年柱 → 旬空，如「戌亥空」 */
    fun xunkongOf(gz: String): String {
        val g = GAN.indexOf(gz[0]); val z = ZHI.indexOf(gz[1])
        if (g < 0 || z < 0) return ""
        for (i in 0..59) if (i % 10 == g && i % 12 == z) return XUNKONG_GROUPS[i / 10] + "空"
        return ""
    }

    /** 原 APK findMatch：按月支查五行旺相休囚死 */
    fun findMatch(monthZhi: String, model: String): String {
        val parts = (WANGXIANG[monthZhi] ?: "").split("、")
        for (p in parts) if (p.contains(model)) return p
        return "没有匹配项"
    }

    /** 十神（以日干为我），对应 lunar.js SHI_SHEN / 原 APK tgsslist/dzsslist */
    fun shiShen(dayGan: Char, otherGan: Char): String {
        val me = GAN_WX[dayGan.toString()] ?: return ""
        val it = GAN_WX[otherGan.toString()] ?: return ""
        val same = GAN.indexOf(dayGan) % 2 == GAN.indexOf(otherGan) % 2
        return when {
            me == it -> if (same) "比肩" else "劫财"
            generates(me, it) -> if (same) "食神" else "伤官"
            generates(it, me) -> if (same) "正印" else "偏印"
            controls(me, it) -> if (same) "偏财" else "正财"
            controls(it, me) -> if (same) "七杀" else "正官"
            else -> ""
        }
    }

    private fun generates(a: String, b: String) =
        (a == "木" && b == "火") || (a == "火" && b == "土") || (a == "土" && b == "金") ||
            (a == "金" && b == "水") || (a == "水" && b == "木")

    private fun controls(a: String, b: String) =
        (a == "木" && b == "土") || (a == "土" && b == "水") || (a == "水" && b == "火") ||
            (a == "火" && b == "金") || (a == "金" && b == "木")

    /** 数字起宫（原 APK df6b.baixiao） */
    fun baixiao(pillars: List<String>): BaiXiao {
        val nums = mutableListOf<Int>()
        for (p in pillars) SY_NUM.firstOrNull { it.first == p }?.let { nums += it.second }
        // 原 APK 以月柱地支查 cznum
        CZ_NUM[pillars[1][1].toString()]?.let { nums += it }
        val sum = nums.sum()
        val s = if (sum < 1000) "0$sum" else "$sum/"
        val palaces = (0..3).map { i -> LSY_NUM.first { it.num.toString() == s[i].toString() } }
        val mz = pillars[1][1].toString()
        val ws = palaces.map { findMatch(mz, it.model) }
        return BaiXiao(s, palaces[0], palaces[1], palaces[2], palaces[3], ws[0], ws[1], ws[2], ws[3])
    }

    /** 流年起宫（原 APK df6b.liuyeargzFun） */
    fun liuNian(bx: BaiXiao, year: Int): LiuNian? {
        val gz = "" + gan(year - 4) + zhi(year - 4)
        val sy = SY_NUM.firstOrNull { it.first == gz }?.second ?: return null
        val n = bx.mgNum.toIntOrNull() ?: return null
        val sum = n + sy
        val s = if (sum < 1000) "0$sum" else "$sum/"
        return LiuNian(gz, s, (0..3).map { i -> LSY_NUM.first { it.num.toString() == s[i].toString() } })
    }

    /** 完整盘面文本：供存档、复制、AI 解读共用 */
    fun faceText(r: Result, question: String = "", liuYear: Int? = null): String = buildString {
        appendLine("【飞宫小奇门 · 九宫盘】")
        if (question.isNotBlank()) appendLine("事项：$question")
        appendLine("公历：${r.solarDate} 　${r.week}")
        appendLine("农历：${r.lunarDate}")
        appendLine("四柱：${r.year}(${r.xunkongYear}) ${r.month} ${r.day}(${r.xunkongDay}) ${r.hour}")
        appendLine("五行：${r.wuxing}　生肖：${r.shengxiao}　年命：${r.yearNum}")
        appendLine("十神(年月日时)：${r.shishen.joinToString(" ")}")
        appendLine("时支：${r.hourZhi}　对应盘图：第${r.panIndex}盘")
        appendLine()
        appendLine("── 数字起宫（古法遗留） ──")
        appendLine("起数：${r.baixiao.mgNum}")
        r.baixiao.palaces.forEach { (name, p, ws) ->
            appendLine("${name}宫：${p.text} ${p.num}　五行${p.model}　${ws}　方位${p.position}　三合${p.sh}　月份${p.month}")
        }
        if (liuYear != null) liuNian(r.baixiao, liuYear)?.let { ln ->
            appendLine("流年${ln.ganZhi}：起数${ln.mgNum}　${ln.palaces.joinToString(" ") { it.label }}")
        }
    }

    private fun gan(i: Int) = GAN[((i % 10) + 10) % 10]
    private fun zhi(i: Int) = ZHI[((i % 12) + 12) % 12]
    private fun yearInChinese(y: Int) = y.toString().map { CN_NUM[it - '0'] }.joinToString("")
    private fun dayInChinese(d: Int) = when {
        d <= 10 -> "初" + CN_NUM[d]
        d < 20 -> "十" + CN_NUM[d - 10]
        d == 20 -> "二十"
        d < 30 -> "廿" + CN_NUM[d - 20]
        else -> "三十"
    }
}
