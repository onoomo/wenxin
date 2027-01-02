package com.fortune.stall.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fortune.stall.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.guizangyi.GuiZangYi
import com.fortune.stall.engine.guizangyi.GzyGong
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.components.ResultActionBar
import com.fortune.stall.ui.theme.AppColors
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/**
 * 归藏易（九宫归藏易）离线起课/结果页。
 * 九宫 90 宫字诀与断语全部内置，无需网络；公历/农历四柱复用本地万年历。
 * 依据易学工具 2.0.1 服务端 /guizangyi/index 全量响应还原。
 */
@Composable
fun GuiZangYiScreen(db: FortuneDb, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var num9 by remember { mutableStateOf("387834025") }
    var solarDate by remember { mutableStateOf(LocalDate.now()) }
    var hourIdx by remember { mutableStateOf(19) }
    var showDate by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GuiZangYi.Result?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var pageDown by remember { mutableStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        Backdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(25.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF9B4230), Color(0xFFC46A42))))
                    .clickable { onBack() }, contentAlignment = Alignment.Center) {
                    Text("‹", color = Color.White, fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("归 藏 易", color = AppColors.Paper, fontSize = 19.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 3.sp)
                    Text("九宫归藏 · 全离线 90 宫断语", color = AppColors.Muted, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.width(42.dp).height(3.dp).background(Color(0xFFB0392E)))

            Spacer(Modifier.height(18.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(JiForm.WHITE).padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                JiRow("九位数字：") {
                    JiInput(num9, { num9 = it.filter { c -> c.isDigit() }.take(9) }, "9 位数字",
                        Modifier.weight(1f), mono = true)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3ECE0))
                        .clickable {
                            num9 = (1..9).map { Random.nextInt(10) }.joinToString("")
                        }.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text("随机", color = Color(0xFF8C5B35), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                JiRow("起课日期：") {
                    JiDateInput(solarDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                        { showDate = true }, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(12.dp))
                JiChipLine("时辰：", GZY_HOURS, hourIdx) { hourIdx = it }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(24.dp))
                    .background(JiForm.RED).clickable {
                        try {
                            val dt = solarDate.atTime(GZY_HOURS_NUM[hourIdx.coerceIn(0, 11)], 18)
                            pageDown = 0
                            result = GuiZangYi.cast(num9, dt, 0)
                            selected = null
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }, contentAlignment = Alignment.Center) {
                    Text("推 演", color = Color.White, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }

            result?.let { r ->
                Spacer(Modifier.height(18.dp))
                GzyResultBody(
                    db = db, r = r, selected = selected,
                    onSelect = { selected = if (selected == it) null else it },
                    onPage = { pageDown += it; result = GuiZangYi.cast(r.num9, parseDt(r.solarDate), pageDown) },
                    onReset = { result = null; selected = null; pageDown = 0 }
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }
    if (showDate) JiDateTimeDialog(
        initial = solarDate.atTime(12, 0),
        onDismiss = { showDate = false },
        onConfirm = { dt -> solarDate = dt.toLocalDate(); showDate = false }
    )
}

private val GZY_HOURS = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
private val GZY_HOURS_NUM = intArrayOf(23, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21)
private fun parseDt(s: String): LocalDateTime = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

/** 洛书九宫排布：巽四 离九 坤二 / 震三 中五 兑七 / 艮八 坎一 乾六（索引 = 宫序 - 1） */
private val LUOSHU_ORDER = intArrayOf(4, 9, 2, 3, 5, 7, 8, 1, 6)
/** 外圈十二地支按原版环位排布：顶行 巳 午 未 / 左列 辰 卯 寅 / 右列 申 酉 戌 / 底行 丑 子 亥 */
private val GZY_RING_TOP = listOf("巳", "午", "未")
private val GZY_RING_LEFT = listOf("辰", "卯", "寅")
private val GZY_RING_RIGHT = listOf("申", "酉", "戌")
private val GZY_RING_BOTTOM = listOf("丑", "子", "亥")
private val GZY_LABEL = Color(0xFF4A5A8A)
private val GZY_TEXT = Color(0xFF2A2620)
private val GZY_RED = Color(0xFFB34034)
private val GZY_BROWN = Color(0xFF8C5B35)

private fun gzyGanColor(gz: String): Color = when (gz.firstOrNull()) {
    '甲', '乙' -> Color(0xFF3B7350)
    '丙', '丁' -> Color(0xFFB54034)
    '戊', '己' -> Color(0xFF825833)
    '庚', '辛' -> Color(0xFFA67824)
    '壬', '癸' -> Color(0xFF315E8C)
    else -> GZY_TEXT
}

@Composable
private fun GzyResultBody(
    db: FortuneDb, r: GuiZangYi.Result, selected: Int?,
    onSelect: (Int) -> Unit, onPage: (Int) -> Unit, onReset: () -> Unit
) {
    val chosen: GzyGong? = selected?.let { r.gongs.getOrNull(it) }
    val face = "归藏易 ${r.num9}｜" + r.gongs.joinToString("") { it.text } +
        (chosen?.let { "｜${it.num}${it.text}：${it.details.firstOrNull() ?: ""}" } ?: "")
    val byZhi = r.yearWindow.associateBy { it.zhi }.mapValues { it.value.num }

    Column(Modifier.fillMaxWidth()) {
        // 公历 / 农历 / 报数 + 四柱横排（与原版一致）
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp)) {
            GzyLine("公历", r.solarDate)
            GzyLine("农历", r.lunarDate)
            GzyLine("报数", r.num9)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEFE8DD)))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                r.pillars.forEach { p ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(p.gz, color = gzyGanColor(p.gz), fontSize = 21.sp,
                            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text("${p.xunkong}空", color = GZY_RED, fontSize = 11.sp)
                        Text(p.naYin, color = Color(0xFF8C8479), fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // 盘面：前后 12 年切换 + 洛书九宫与外圈十二地支合成一张盘
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(1.dp, Color(0xFFE8E0D4), RoundedCornerShape(14.dp)).padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFF7F3EB))
                    .border(1.dp, Color(0xFFE5DDD0), RoundedCornerShape(8.dp))
                    .clickable { onPage(-1) }.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("‹ 向前12年", color = GZY_LABEL, fontSize = 11.sp)
                }
                Text(" ${r.yearWindow.first().num}—${r.yearWindow.last().num} ",
                    color = GZY_TEXT, fontSize = 12.sp, modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center, fontFamily = FontFamily.Serif)
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFF7F3EB))
                    .border(1.dp, Color(0xFFE5DDD0), RoundedCornerShape(8.dp))
                    .clickable { onPage(1) }.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("向后12年 ›", color = GZY_LABEL, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            val ringW = 0.34f
            // 顶行：空 | 巳 | 午 | 未 | 空
            Row(Modifier.fillMaxWidth().height(38.dp)) {
                Spacer(Modifier.weight(ringW))
                for (z in GZY_RING_TOP) GzyRingCell(z, byZhi, Modifier.weight(1f))
                Spacer(Modifier.weight(ringW))
            }
            for (row in 0..2) {
                Row(Modifier.fillMaxWidth().height(90.dp)) {
                    GzyRingCell(GZY_RING_LEFT[row], byZhi, Modifier.weight(ringW))
                    for (col in 0..2) {
                        val idx = LUOSHU_ORDER[row * 3 + col] - 1
                        GzyPalaceCell(r.gongs[idx], selected == idx,
                            Modifier.weight(1f)) { onSelect(idx) }
                    }
                    GzyRingCell(GZY_RING_RIGHT[row], byZhi, Modifier.weight(ringW))
                }
            }
            // 底行：空 | 丑 | 子 | 亥 | 空
            Row(Modifier.fillMaxWidth().height(38.dp)) {
                Spacer(Modifier.weight(ringW))
                for (z in GZY_RING_BOTTOM) GzyRingCell(z, byZhi, Modifier.weight(1f))
                Spacer(Modifier.weight(ringW))
            }
        }
        Spacer(Modifier.height(14.dp))

        // 宫位解释（点宫查看）
        if (chosen != null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE8E0D4), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("宫位解释", color = Color(0xFF8C5B35), fontSize = 14.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Text("${chosen.palace.trim().ifEmpty { "中" }}宫", color = GZY_RED,
                        fontSize = 13.sp, fontFamily = FontFamily.Serif)
                }
                Spacer(Modifier.height(8.dp))
                Text(buildList {
                    add("宫位 ${chosen.palace.trim().ifEmpty { "中" }}")
                    if (chosen.zhi.isNotEmpty()) add("地支 ${chosen.zhi.joinToString("")}")
                    add("吉凶 ${chosen.luck.ifEmpty { "—" }}")
                    add("气 ${chosen.orgName.trim().ifEmpty { "—" }}")
                }.joinToString("　"), color = Color(0xFF7A7066), fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEFE8DD)))
                Spacer(Modifier.height(8.dp))
                chosen.details.forEach {
                    Text(it, color = GZY_TEXT, fontSize = 13.sp, lineHeight = 20.sp,
                        modifier = Modifier.padding(bottom = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        ResultActionBar(
            faceText = face,
            onSave = {
                db.insert(
                    r.solarDate + ":00", "归藏易 ${r.num9}", "guizangyi", "归藏易", face,
                    r.gongs.joinToString("") { it.text }
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFBF8F1)).border(1.dp, Color(0x886B6258), RoundedCornerShape(10.dp))
            .clickable { onReset() }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text("重新起课", color = Color(0xFFA8843E), fontSize = 13.sp, fontFamily = FontFamily.Serif)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GzyRingCell(zhi: String, years: Map<String, Int>, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text(zhi, color = GZY_TEXT, fontSize = 13.sp, fontFamily = FontFamily.Serif)
        years[zhi]?.let { Text("$it", color = Color(0xFF9A9083), fontSize = 10.sp) }
    }
}

@Composable
private fun GzyPalaceCell(g: GzyGong, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = when (g.luck) {
        "吉" -> GZY_RED
        "凶" -> GZY_TEXT
        else -> Color(0xFF7A736B)
    }
    Column(
        modifier.clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFFFDF4E8) else Color(0xFFFAF8F4))
            .border(1.5.dp, if (active) GZY_RED else Color(0xFFE6DED2), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("${g.num}", color = Color(0xFF9A9083), fontSize = 10.sp)
        Text(g.text, color = accent, fontSize = 20.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(g.wangShuai.ifEmpty { "—" }, color = GZY_BROWN, fontSize = 10.sp)
        if (g.symbol.isNotEmpty()) Text(g.symbol, color = accent, fontSize = 10.sp)
    }
}

@Composable
private fun GzyLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = GZY_LABEL, fontSize = 14.sp, modifier = Modifier.width(52.dp))
        Text(value, color = GZY_TEXT, fontSize = 14.sp)
    }
}
