package com.fortune.stall.engine.xinliuren

/**
 * 新小六壬 8.1.6.5 排盘引擎 —— 逐字段对照原 APK 的 x0.r.b(int, 时支, 时干) 复刻。
 *
 * 起课参数：
 *  - n       起课数（默认取农历日，可手动输入）
 *  - branch  时支 / 所选地支（默认按时辰取）
 *  - timeGan 时干（默认按时柱取）
 *
 * 六宫下标固定：0 大安、1 留连、2 速喜、3 赤口、4 小吉、5 空亡。
 * start = (n % 6 == 0 ? 6 : n % 6) - 1
 * body  = (时支索引 + start) % 6
 */
object XinLiuRen {

    val PALACES = arrayOf("大安", "留连", "速喜", "赤口", "小吉", "空亡")
    val DIZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    val TIANGAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")

    // 六兽（字段 0）：青龙 朱雀 勾陈 白虎 玄武 腾蛇
    private val BEASTS6 = arrayOf("青龙", "朱雀", "勾陈", "白虎", "玄武", "腾蛇")
    // 六神（字段 8）：青龙 朱雀 勾陈 腾蛇 白虎 玄武
    private val LIUSHEN6 = arrayOf("青龙", "朱雀", "勾陈", "腾蛇", "白虎", "玄武")
    private val LS_SHORT = arrayOf("龙", "雀", "陈", "蛇", "虎", "武")
    // 地支 → 六神简写（原表 f4591m）
    private val LS_BY_ZHI = mapOf(
        "寅" to "龙", "卯" to "龙", "巳" to "雀", "午" to "雀",
        "申" to "虎", "酉" to "虎", "亥" to "武", "子" to "武",
        "辰" to "陈", "丑" to "陈", "未" to "蛇", "戌" to "蛇"
    )

    // 九星：时支索引偶数（阳支）用 STAR_P，奇数用 STAR_O
    private val STAR_P = arrayOf("冲", "英", "芮", "心", "蓬", "天")
    private val STAR_O = arrayOf("辅", "英", "芮", "柱", "蓬", "天")
    private val STAR_WX = arrayOf("木", "火", "土", "金", "水", "空")

    // 九星五行 → 天干对（原表 f4580A）
    private val STAR_GAN = mapOf(
        "冲木" to arrayOf("甲", "乙"), "辅木" to arrayOf("甲", "乙"),
        "英火" to arrayOf("丙", "丁"), "芮土" to arrayOf("戊", "己"),
        "柱金" to arrayOf("庚", "辛"), "心金" to arrayOf("庚", "辛"),
        "蓬水" to arrayOf("壬", "癸"), "天空" to arrayOf("旬空", "旬空")
    )

    // 五行序（六亲表 f4599u）：水 火 木 金 土
    private val WX_ORDER = arrayOf("水", "火", "木", "金", "土")
    private val WX_BY_ZHI = mapOf(
        "子" to "水", "丑" to "土", "寅" to "木", "卯" to "木", "辰" to "土", "巳" to "火",
        "午" to "火", "未" to "土", "申" to "金", "酉" to "金", "戌" to "土", "亥" to "水"
    )
    // 六亲（原表 f4601w）：行=我，列=他
    private val LIUQIN_MATRIX = arrayOf(
        arrayOf("兄弟", "妻财", "子孙", "父母", "官鬼"),
        arrayOf("官鬼", "兄弟", "父母", "妻财", "子孙"),
        arrayOf("父母", "子孙", "兄弟", "官鬼", "妻财"),
        arrayOf("子孙", "官鬼", "妻财", "兄弟", "父母"),
        arrayOf("妻财", "父母", "官鬼", "子孙", "兄弟")
    )
    // 身宫六亲特殊五行（原表 f4600v，按宫位）
    private val BODY_WX_FIXED = arrayOf("木", "水", "火", "金", "木", "土")
    // 三组地支（原表 f4598t）：四正 / 四生 / 四墓
    private val ZHI_GROUPS = arrayOf(
        arrayOf("子", "午", "卯", "酉"),
        arrayOf("寅", "申", "巳", "亥"),
        arrayOf("辰", "戌", "丑", "未")
    )

    // 十二宫（原表 f4582c，按宫号 0..5）
    private val SHEN12 = arrayOf(
        arrayOf("命宫", "奴仆", "婚姻", "朋友", "子女", "父母"),
        arrayOf("事业", "田宅", "感情", "疾厄", "♞", "福德")
    )
    // 地支分组（原表 f4583d，按宫号 0..5）
    private val PLACE_BRANCH = arrayOf(
        arrayOf("寅", "戌", "午", "申", "子", "辰"),
        arrayOf("卯", "未", "巳", "酉", "亥", "丑")
    )

    // 宫地支 → 星宿（原表 f）
    private val XIU_MAP = mapOf(
        "子" to "虚", "午" to "星", "丑" to "室", "未" to "翼",
        "寅" to "亢", "申" to "奎", "卯" to "房", "酉" to "昴",
        "辰" to "尾", "戌" to "觜", "巳" to "鬼", "亥" to "斗"
    )
    // 宫地支 → 八卦（原表 g）
    private val GUA_BY_ZHI = mapOf(
        "子" to "坎", "午" to "离", "丑" to "艮", "未" to "坤",
        "寅" to "艮", "申" to "坤", "卯" to "震", "酉" to "兑",
        "辰" to "巽", "戌" to "乾", "巳" to "巽", "亥" to "乾"
    )
    // 六宫固定卦（字段 9）：时支为阳支 → 乾/艮，阴支 → 兑/坤
    private val GUA_YANG = arrayOf("震", "坎", "离", "乾", "巽", "艮")
    private val GUA_YIN = arrayOf("震", "坎", "离", "兑", "巽", "坤")
    private val GUA_NAMES8 = arrayOf("乾", "兑", "离", "震", "巽", "坎", "艮", "坤")
    // 六十四卦（原表 i）：行=下卦(宫固定卦)，列=上卦(宫支卦)
    private val GUA64 = arrayOf(
        arrayOf("乾为天", "泽天夬", "火天大有", "雷天大壮", "风天小畜", "水天需", "山天大畜", "地天泰"),
        arrayOf("天泽履", "兑为泽", "火泽睽", "雷泽归妹", "风泽中孚", "水泽节", "山泽损", "地泽临"),
        arrayOf("天火同人", "泽火革", "离为火", "雷火丰", "风火家人", "水火既济", "山火贲", "地火明夷"),
        arrayOf("天雷无妄", "泽雷随", "火雷噬嗑", "震为雷", "风雷益", "水雷屯", "山雷颐", "地雷复"),
        arrayOf("天风姤", "泽风大过", "火风鼎", "雷风恒", "巽为风", "水风井", "山风蛊", "地风升"),
        arrayOf("天水讼", "泽水困", "火水未济", "雷水解", "风水涣", "坎为水", "山水蒙", "地水师"),
        arrayOf("天山遁", "泽山咸", "火山旅", "雷山小过", "风山渐", "水山蹇", "艮为山", "地山谦"),
        arrayOf("天地否", "泽地萃", "火地晋", "雷地豫", "风地观", "水地比", "山地剥", "坤为地")
    )

    // 六兽 × 地支 象意（原表 z），按地支子..亥
    val BEAST_YI: Map<String, Array<String>> = mapOf(
        "青龙" to arrayOf("入海", "蟠泥", "乘云", "驱雷", "飞天", "掩目", "烧身", "在陆", "伤鳞", "摧角", "登魁", "游江"),
        "白虎" to arrayOf("溺水", "在野", "登山", "临门", "噬人", "焚身", "焚身", "在野", "衔牒", "临门", "落井", "溺水"),
        "朱雀" to arrayOf("损羽", "掩面", "安巢", "安巢", "投网", "昼翔", "衔符", "临坟", "励嘴", "夜噪", "投网", "入水"),
        "玄武" to arrayOf("散发", "升堂", "入林", "窥户", "失路", "反顾", "截路", "不成", "折足", "拔剑", "遭囚", "伏藏"),
        "腾蛇" to arrayOf("掩目", "蟠龟", "生角", "当门", "象龙", "乘雾", "飞空", "入林", "衔剑", "露齿", "入冢", "堕水"),
        "勾陈" to arrayOf("投机", "受越", "遭囚", "临门", "升堂", "捧印", "反目", "入驿", "趋户", "披刃", "下狱", "蹇裳")
    )

    // 十二建除（原表 h）：行=宫地支，列=时支
    private val JIANCHU = arrayOf(
        arrayOf("定", "满", "建", "开", "成", "破", "定", "满", "建", "开", "成", "破"),
        arrayOf("执", "平", "除", "闭", "收", "危", "执", "平", "除", "闭", "收", "危"),
        arrayOf("破", "定", "满", "建", "开", "成", "破", "定", "满", "建", "开", "成"),
        arrayOf("危", "执", "平", "除", "闭", "收", "危", "执", "平", "除", "闭", "收"),
        arrayOf("成", "破", "定", "满", "建", "开", "成", "破", "定", "满", "建", "开"),
        arrayOf("收", "危", "执", "平", "除", "闭", "收", "危", "执", "平", "除", "闭"),
        arrayOf("开", "成", "破", "定", "满", "建", "开", "成", "破", "定", "满", "建"),
        arrayOf("闭", "收", "危", "执", "平", "除", "闭", "收", "危", "执", "平", "除"),
        arrayOf("建", "开", "成", "破", "定", "满", "建", "开", "成", "破", "定", "满"),
        arrayOf("除", "闭", "收", "危", "执", "平", "除", "闭", "收", "危", "执", "平"),
        arrayOf("满", "建", "开", "成", "破", "定", "满", "建", "开", "成", "破", "定"),
        arrayOf("平", "除", "闭", "收", "危", "执", "平", "除", "闭", "收", "危", "执")
    )

    // 九宫数（原表 r）
    private val GONG_NUM = mapOf(
        "戊" to 1, "乙" to 2, "癸" to 2, "庚" to 3, "辛" to 4, "壬" to 6, "甲" to 6,
        "丁" to 7, "丙" to 8, "己" to 9,
        "子" to 1, "戌" to 6, "亥" to 6, "酉" to 7, "未" to 2, "申" to 2,
        "午" to 9, "辰" to 4, "巳" to 4, "卯" to 3, "丑" to 8, "寅" to 8
    )
    // 干支关系 / 归藏（原表 s）key = 干九宫数 + 支九宫数
    private val REL64: Map<String, String> = mapOf(
        "18" to "甲长", "81" to "甲长", "97" to "乙长", "79" to "乙长", "36" to "丙长", "63" to "丙长", "42" to "丁长", "24" to "丁长",
        "16" to "甲育", "61" to "甲育", "74" to "乙育", "47" to "乙育", "38" to "丙育", "83" to "丙育", "92" to "丁育", "29" to "丁育",
        "11" to "甲动", "22" to "甲动", "99" to "乙动", "88" to "乙动", "66" to "丙动", "77" to "丙动", "33" to "丁动", "44" to "丁动",
        "17" to "甲藏", "71" to "甲藏", "89" to "乙藏", "98" to "乙藏", "64" to "丙藏", "46" to "丙藏", "32" to "丁藏", "23" to "丁藏",
        "13" to "甲止", "31" to "甲止", "68" to "乙止", "86" to "乙止", "94" to "丙止", "49" to "丙止", "72" to "丁止", "27" to "丁止",
        "14" to "甲生", "41" to "甲生", "67" to "乙生", "76" to "乙生", "93" to "丙生", "39" to "丙生", "28" to "丁生", "82" to "丁生",
        "12" to "甲杀", "21" to "甲杀", "69" to "乙杀", "96" to "乙杀", "84" to "丙杀", "48" to "丙杀", "73" to "丁杀", "37" to "丁杀",
        "19" to "甲归", "91" to "甲归", "78" to "乙归", "87" to "乙归", "43" to "丙归", "34" to "丙归", "26" to "丁归", "62" to "丁归"
    )

    private val CANG_GAN = mapOf(
        "子" to "癸", "丑" to "己癸辛", "寅" to "甲丙戊", "卯" to "乙",
        "辰" to "戊乙癸", "巳" to "丙戊庚", "午" to "丁己", "未" to "己丁乙",
        "申" to "庚壬戊", "酉" to "辛", "戌" to "戊辛丁", "亥" to "壬甲"
    )
    private val NAYIN = arrayOf(
        "海中金", "炉中火", "大林木", "路旁土", "剑锋金", "山头火",
        "涧下水", "城头土", "白蜡金", "杨柳木", "泉中水", "屋上土",
        "霹雳火", "松柏木", "长流水", "沙中金", "山下火", "平地木",
        "壁上土", "金箔金", "覆灯火", "天河水", "大驿土", "钗钏金",
        "桑柘木", "大溪水", "沙中土", "天上火", "石榴木", "大海水"
    )
    private val XUN_KONG = arrayOf("戌亥", "申酉", "午未", "辰巳", "寅卯", "子丑")

    private val CHANG_SHENG_STAGES = arrayOf("长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养")
    private val CHANG_SHENG_START = mapOf(
        "甲" to 11, "乙" to 6, "丙" to 2, "丁" to 9, "戊" to 2,
        "己" to 9, "庚" to 5, "辛" to 0, "壬" to 8, "癸" to 3
    )

    // 旺衰：月令五行 → 各五行所遇状态（原 Q.b）
    private val WANG_SHUAI = mapOf(
        "木" to mapOf("木" to "旺", "火" to "相", "水" to "休", "金" to "囚", "土" to "死"),
        "火" to mapOf("火" to "旺", "土" to "相", "木" to "休", "水" to "囚", "金" to "死"),
        "土" to mapOf("土" to "旺", "金" to "相", "火" to "休", "木" to "囚", "水" to "死"),
        "金" to mapOf("金" to "旺", "水" to "相", "土" to "休", "火" to "囚", "木" to "死"),
        "水" to mapOf("水" to "旺", "木" to "相", "金" to "休", "土" to "囚", "火" to "死")
    )

    data class Palace(
        val index: Int,
        val name: String,
        val beast: String,          // 0 六兽
        val star: String,           // 2 九星（如 冲木）
        val branch: String,         // 3 宫地支
        val mark: String,           // 4 对 / 身 / 对\n身 / 空格
        val liuQin: String,         // 5 六亲
        val shen12: String,         // 7 十二宫
        val liuShen: String,        // 8 六神
        val gua: String,            // 9 八宫卦
        val gua64: String,          // 10 六十四卦
        val beastYi: String,        // 11 六兽象意
        val starGan: String,        // 12 九星天干
        val xiu: String,            // 13 星宿
        val stem: String,           // 14 宫天干
        val liuShenYi: String,      // 15 六神象意
        val placeBranch: String,    // 16 地支组
        val relation: String,       // 17 干支关系
        val jianChu: String,        // 18 建除
        // 依四柱 / 月令补充
        val wangShuai: String = "",
        val changSheng: String = "",
        val naYin: String = "",
        val xunKong: Boolean = false,
        val cangGan: String = ""
    )

    data class Pillars(val year: String, val month: String, val day: String, val hour: String) {
        val monthZhi: String get() = month.substring(1)
        val dayStem: String get() = day.substring(0, 1)
        val dayZhi: String get() = day.substring(1)
        val hourStem: String get() = hour.substring(0, 1)
        val hourZhi: String get() = hour.substring(1)
        val text: String get() = "$year $month $day $hour"
    }

    data class Chart(
        val number: Int,
        val branch: String,
        val timeGan: String,
        val startIndex: Int,
        val bodyIndex: Int,
        val palaces: List<Palace>,
        val pillars: Pillars,
        val lunarYear: Int,
        val lunarMonth: Int,
        val lunarDay: Int,
        val lunarText: String,
        val monthZhi: String,
        val xunKongList: List<String>
    )

    // ----- 基础工具 -----
    private fun liuqin(me: String, him: String): String {
        val i = WX_ORDER.indexOf(me)
        val j = WX_ORDER.indexOf(him)
        return if (i < 0 || j < 0) "　" else LIUQIN_MATRIX[i][j]
    }

    private fun beastYi(beast: String, zhi: String): String {
        val arr = BEAST_YI[beast] ?: return "未知象意"
        val idx = DIZHI.indexOf(zhi)
        return if (idx in 0..11) arr[idx] else "未知象意"
    }

    private fun gzIndex(gan: String, zhi: String): Int {
        val gi = TIANGAN.indexOf(gan)
        val zi = DIZHI.indexOf(zhi)
        if (gi < 0 || zi < 0) return -1
        for (i in 0 until 60) {
            if (i % 10 == gi && i % 12 == zi) return i
        }
        return -1
    }

    private fun changSheng(stem: String, zhi: String): String {
        val start = CHANG_SHENG_START[stem] ?: return "未知"
        val zi = DIZHI.indexOf(zhi)
        if (zi < 0) return "未知"
        val dir = if (TIANGAN.indexOf(stem) % 2 == 0) 1 else -1
        val off = (((zi - start) * dir) % 12 + 12) % 12
        return CHANG_SHENG_STAGES[off]
    }

    private fun wangShuai(monthZhi: String, zhi: String): String {
        val m = WX_BY_ZHI[monthZhi] ?: return ""
        val w = WX_BY_ZHI[zhi] ?: return ""
        return WANG_SHUAI[m]?.get(w) ?: ""
    }

    /**
     * 与原 APK x0.r.b(n, 时支, 时干) 完全一致的六宫排盘。
     */
    fun buildPalaces(n: Int, branch: String, timeGan: String): Triple<Int, Int, List<Palace>> {
        val tb = DIZHI.indexOf(branch).let { if (it < 0) 0 else it }
        val start = ((if (n % 6 == 0) 6 else n % 6) - 1 + 6) % 6
        val body = (tb + start) % 6

        // 宫地支（3）：身宫=时支，其余依次隔位顺行
        val branchOf = Array(6) { "" }
        branchOf[body] = branch
        for (i in 1..5) {
            branchOf[(body + i) % 6] = DIZHI[(tb + 2 * i) % 12]
        }

        // 六兽（0）：从 e[时支]（子午0 丑未1 …）宫起依次青龙朱雀勾陈白虎玄武腾蛇
        val beastOf = Array(6) { "" }
        for (k in 0 until 6) beastOf[((tb % 6) + k) % 6] = BEASTS6[k]

        // 九星（2）：从起课宫起按序分配
        val starArr = if (tb % 2 == 1) STAR_O else STAR_P
        val starOf = Array(6) { "" }
        for (k in 0 until 6) {
            starOf[(start + k) % 6] = starArr[k] + STAR_WX[k]
        }

        // 六神（8）：由起课宫地支取简写定起点
        val shortName = LS_BY_ZHI[branchOf[start]] ?: "龙"
        val ls0 = LS_SHORT.indexOf(shortName).let { if (it < 0) 0 else it }
        val liuShenOf = Array(6) { "" }
        for (k in 0 until 6) {
            liuShenOf[(start + k) % 6] = LIUSHEN6[(ls0 + k) % 6]
        }

        // 六亲（5）：身宫特殊，其余按三组定位一个兄弟宫
        val wxHour = WX_BY_ZHI[branch] ?: ""
        val groupIdx = when {
            ZHI_GROUPS[0].contains(branch) -> 2
            ZHI_GROUPS[1].contains(branch) -> 1
            ZHI_GROUPS[2].contains(branch) -> 3
            else -> -1
        }
        val liuqinOf = Array(6) { "" }
        liuqinOf[body] = liuqin(wxHour, BODY_WX_FIXED[body])
        for (k in 0 until 5) {
            val pi = (body + k + 1) % 6
            liuqinOf[pi] = if (groupIdx > 0 && k == groupIdx - 1) "兄弟"
            else liuqin(wxHour, WX_BY_ZHI[branchOf[pi]] ?: "")
        }

        // 宫天干（14）
        val tgIdx = TIANGAN.indexOf(timeGan)
        val hasGan = tgIdx >= 0
        val stemOf = Array(6) { "" }
        if (hasGan) {
            stemOf[body] = timeGan
            for (i in 1..5) {
                stemOf[(body + i) % 6] = TIANGAN[(tgIdx + 2 * i) % 10]
            }
        }

        // 固定卦（9）
        val guaFixed = if (tb % 2 == 0) GUA_YANG else GUA_YIN

        val list = ArrayList<Palace>(6)
        for (i in 0 until 6) {
            val br = branchOf[i]
            val stem = stemOf[i]
            val star = starOf[i]
            val sg = STAR_GAN[star]?.get(if (tb % 2 == 0) 0 else 1) ?: ""
            val gz = if (hasGan) gzIndex(stem, br) else -1
            val rel = if (hasGan) {
                val gs = GONG_NUM[stem] ?: 0
                val bs = GONG_NUM[br] ?: 0
                REL64["$gs$bs"] ?: ""
            } else ""
            val gua = guaFixed[i]
            val actGua = GUA_BY_ZHI[br] ?: "坎"
            val fi = GUA_NAMES8.indexOf(gua).let { if (it < 0) 0 else it }
            val ai = GUA_NAMES8.indexOf(actGua).let { if (it < 0) 0 else it }
            val mark = when {
                i == start && i == body -> "对\n身"
                i == start -> "对"
                i == body -> "身"
                else -> " "
            }
            list.add(
                Palace(
                    index = i,
                    name = PALACES[i],
                    beast = beastOf[i],
                    star = star,
                    branch = br,
                    mark = mark,
                    liuQin = liuqinOf[i],
                    shen12 = SHEN12[tb % 2][i],
                    liuShen = liuShenOf[i],
                    gua = gua,
                    gua64 = GUA64[fi][ai],
                    beastYi = beastYi(beastOf[i], br),
                    starGan = sg,
                    xiu = XIU_MAP[br] ?: "",
                    stem = stem,
                    liuShenYi = beastYi(liuShenOf[i], br),
                    placeBranch = PLACE_BRANCH[tb % 2][i],
                    relation = rel,
                    jianChu = JIANCHU[DIZHI.indexOf(br).let { if (it < 0) 0 else it }][tb],
                    naYin = if (gz >= 0) NAYIN[gz / 2] else "",
                    cangGan = CANG_GAN[br] ?: ""
                )
            )
        }
        return Triple(start, body, list)
    }

    /**
     * 按公历时刻起课（四柱、农历、月支、旬空均按原 APK 的寿星历算法）。
     * @param number    起课数，<=0 时取农历日
     * @param branch    时支 / 所选地支，空则按时辰取
     * @param timeGan   时干，空则按四柱时干取
     */
    fun buildChart(year: Int, month: Int, day: Int, hour: Int, minute: Int,
                   number: Int = 0, branch: String = "", timeGan: String = ""): Chart {
        val f = m1.f(year, month, day, hour, minute)
        val cal = m1.c(f)
        val bz = m1.b()
        bz.f3730a = 1
        bz.b = cal
        val p = Pillars(bz.d(), bz.b(), bz.a(), bz.c())
        val lunarYear = cal.f3733a
        val lunarMonth = cal.b
        val lunarDay = cal.f3734c
        val lunarText = cal.toString()
        val useBranch = if (branch.isNotEmpty()) branch else p.hourZhi
        val useGan = if (timeGan.isNotEmpty()) timeGan else p.hourStem
        val n = if (number > 0) number else lunarDay
        val (start, body, palaces0) = buildPalaces(n, useBranch, useGan)
        val dayGzIdx = gzIndex(p.dayStem, p.dayZhi).let { if (it < 0) 0 else it }
        val xk = XUN_KONG[dayGzIdx / 10]
        val xkList = listOf(xk.substring(0, 1), xk.substring(1, 2))
        val palaces = palaces0.map { pal ->
            pal.copy(
                wangShuai = wangShuai(p.monthZhi, pal.branch),
                changSheng = if (pal.stem.isNotEmpty()) changSheng(pal.stem, pal.branch) else "未知",
                xunKong = xkList.contains(pal.branch)
            )
        }
        return Chart(
            number = n, branch = useBranch, timeGan = useGan,
            startIndex = start, bodyIndex = body, palaces = palaces,
            pillars = p, lunarYear = lunarYear, lunarMonth = lunarMonth, lunarDay = lunarDay,
            lunarText = lunarText, monthZhi = p.monthZhi, xunKongList = xkList
        )
    }

    /** 供界面按所选十二支（月建）重算单宫旺衰 */
    fun wangShuaiOf(monthZhi: String, zhi: String): String = wangShuai(monthZhi, zhi)

    /** 供界面按所选十二支重算单宫十二长生（宫干 × 宫支） */
    fun changShengOf(stem: String, zhi: String): String = changSheng(stem, zhi)

    /** 某干支所在旬的空亡（两字） */
    fun xunKongOf(gz: String): String {
        if (gz.length < 2) return ""
        val idx = gzIndex(gz.substring(0, 1), gz.substring(1, 2))
        return if (idx < 0) "" else XUN_KONG[idx / 10]
    }
}
