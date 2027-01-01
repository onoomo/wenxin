package com.fortune.stall.engine.jishiyu

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 六爻排盘模块定义（供六爻专用起卦页使用）。 */
object JishiyuRegistry {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    val modules: List<ModuleDef> = listOf(liuYao())

    private fun parseDt(s: String): LocalDateTime =
        try { LocalDateTime.parse(s.trim(), fmt) } catch (e: Exception) { LocalDateTime.now() }

    // ===== 六爻 =====
    private fun liuYao() = ModuleDef(
        key = "liuyao", name = "六爻排盘", eyebrow = "纳 甲 装 卦",
        desc = "铜钱摇卦纳甲装卦：六亲、六神、世应、动变、伏神、神煞。输入六爻(初→上)，1阳0阴，o老阳x老阴。",
        fields = listOf(
            InputField("yao", "六爻", FieldType.TEXT, "111000", "如 111000；老阳1o 老阴0x"),
            InputField("dt", "起卦时间", FieldType.DATETIME, LocalDateTime.now().format(fmt))
        )
    ) { m ->
        val raw = (m["yao"] ?: "").replace(" ", "")
        // 解析: 支持 1/0 单字符, 或 1o/0x 双字符
        val yaoList = mutableListOf<String>()
        var i = 0
        while (i < raw.length) {
            if (raw[i]=='1' || raw[i]=='0') {
                if (i+1 < raw.length && (raw[i+1]=='o' || raw[i+1]=='x')) { yaoList.add(""+raw[i]+raw[i+1]); i+=2 }
                else { yaoList.add(raw[i].toString()); i++ }
            } else i++
        }
        if (yaoList.size != 6) {
            CastResult("六 爻 排 盘", subtitle = "请输入 6 个爻(初爻到上爻)", sections = emptyList())
        } else {
            val r = LiuYaoJishiyu.cast(parseDt(m["dt"] ?: ""), yaoList)
            val yaoRows = mutableListOf<Pair<String,String>>()
            val labels = listOf("上爻","五爻","四爻","三爻","二爻","初爻")
            for (k in 5 downTo 0) {
                val y = r.yaoInfo[k]
                val mark = buildString { if(y.isShi) append("世"); if(y.isYing) append("应") }
                val sym = if (y.yao==1) "———" else "- - -"
                val dong = if (y.type.contains("o")||y.type.contains("x")) " ○动" else ""
                val fu = if (y.fushen.isNotEmpty()) " 伏:${y.fushen}" else ""
                yaoRows.add("${labels[k]} ${r.liuShen[k]}" to "$sym ${y.liuQin}${y.gan}${y.zhi} $mark$dong$fu")
            }
            val secs = mutableListOf<CastSection>()
            secs.add(CastSection("卦象", rows = listOf(
                "本卦" to r.baseName + if(r.alias.isNotEmpty()) "(${r.alias})" else "",
                "变卦" to r.bianName, "卦宫" to r.baseGong, "四柱" to r.siZhu.joinToString(" ")
            ), highlighted = true))
            secs.add(CastSection("六爻", rows = yaoRows))
            val ssRows = r.shenSha.map { it.name to it.zhi }
            if (ssRows.isNotEmpty()) secs.add(CastSection("神煞", rows = ssRows))
            CastResult("六 爻 排 盘", subtitle = "${r.baseName} 之 ${r.bianName}" + if(r.hasBian) " · 有动爻" else "", sections = secs)
        }
    }
}
