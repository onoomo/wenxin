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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.WuXingZhan
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.theme.AppColors
import com.fortune.stall.util.AiBridge
import com.fortune.stall.util.LunarCalendar
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val WX_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private val WX_CARD = Color(0xFFFBF8F1)
private val WX_LINE = Color(0x33B89B6A)
private val WX_GOLD = Color(0xFFA8843E)
private val WX_RED = Color(0xFFB23A2E)
private val WX_PINK = Color(0xFFFFECEC)
private val WX_INK = Color(0xFF2E2A26)
private val WX_WX_COLOR = mapOf(
    "木" to Color(0xFF3E7A4E), "火" to Color(0xFFC0392B), "土" to Color(0xFF9A6F2E),
    "金" to Color(0xFF7A7A80), "水" to Color(0xFF2E5C8A)
)

private fun wxGanWuxing(gan: String): String = when (gan) {
    "甲", "乙" -> "木"; "丙", "丁" -> "火"; "戊", "己" -> "土"
    "庚", "辛" -> "金"; "壬", "癸" -> "水"; else -> ""
}

/** 五行占 · 数字/时间起课，四象五行排盘 */
@Composable
fun WuXingZhanScreen(db: FortuneDb, onBack: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(WuXingZhan.Mode.NUMBER) }
    var dt by remember { mutableStateOf(LocalDateTime.now()) }
    var digits by remember { mutableStateOf(listOf<Int?>(null, null, null, null)) }
    var zhu by remember { mutableStateOf<Int?>(null) }
    var result by remember { mutableStateOf<WuXingZhan.Chart?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var pickDigit by remember { mutableStateOf(-1) }

    fun setDigit(index: Int, value: Int) {
        val nd = digits.toMutableList(); nd[index] = value; digits = nd
        if (nd.all { it != null }) zhu = WuXingZhan.recommendZhu(nd.map { it!! })
    }

    fun doCast() {
        try {
            result = when (mode) {
                WuXingZhan.Mode.TIME -> WuXingZhan.cast(mode, dt)
                WuXingZhan.Mode.NUMBER -> {
                    require(digits.all { it != null }) { "请完整选择起课四数" }
                    WuXingZhan.cast(mode, dt, digits.map { it!! }, zhu ?: 0)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: "排盘失败", Toast.LENGTH_SHORT).show()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Backdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(25.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFC0532B), Color(0xFFD4703E))))
                    .clickable { onBack() }, contentAlignment = Alignment.Center) {
                    Text("‹", color = Color.White, fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("五 行 占", color = AppColors.Paper, fontSize = 19.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 3.sp)
                    Text("四数定象 · 主客介辅 · 五行生克", color = AppColors.Muted, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.width(42.dp).height(3.dp).background(WX_RED))

            Spacer(Modifier.height(18.dp))
            WXCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WuXingZhan.Mode.values().forEach { m ->
                        val sel = mode == m
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (sel) Color(0xFF2E2A26) else Color(0x12000000))
                            .clickable { mode = m; result = null }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center) {
                            Text(m.label, color = if (sel) Color.White else Color(0xFF6B6258), fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("起卦时间", color = WX_GOLD, fontSize = 12.sp)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dt.format(WX_DT_FMT), color = WX_INK, fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace, modifier = Modifier.clickable { showDate = true })
                    Spacer(Modifier.width(10.dp))
                    Text("改时", color = WX_GOLD, fontSize = 11.sp,
                        modifier = Modifier.clickable { showTime = true })
                    Spacer(Modifier.width(8.dp))
                    Text("↻", color = WX_RED, fontSize = 17.sp,
                        modifier = Modifier.clickable { dt = LocalDateTime.now() })
                }
                if (mode == WuXingZhan.Mode.NUMBER) {
                    Spacer(Modifier.height(16.dp))
                    Text("起卦四数（0-9）", color = WX_GOLD, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..3).forEach { i -> WXDigitBox(digits[i]) { pickDigit = i } }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("主位（1-4，随四数自动推荐）", color = WX_GOLD, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    WXDigitBox(zhu, wide = true) {
                        // 主位可手动改：用 1-4 弹窗
                        pickDigit = 4
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF2E2A26), Color(0xFF4A4038))))
                    .clickable { doCast() }, contentAlignment = Alignment.Center) {
                    Text("开始排盘", color = Color.White, fontSize = 15.sp)
                }
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                    .background(WX_CARD).border(1.dp, Color(0x886B6258), RoundedCornerShape(10.dp))
                    .clickable {
                        if (mode == WuXingZhan.Mode.NUMBER) {
                            val rd = (0..9).random() // 先随机四数，再按网页规则重算主位
                            val nd = listOf(rd, (0..9).random(), (0..9).random(), (0..9).random())
                            digits = nd
                            zhu = WuXingZhan.recommendZhu(nd)
                        } else dt = LocalDateTime.now()
                    }, contentAlignment = Alignment.Center) {
                    Text(if (mode == WuXingZhan.Mode.NUMBER) "随机数字" else "当前时间",
                        color = WX_INK, fontSize = 15.sp)
                }
            }

            result?.let { c ->
                Spacer(Modifier.height(18.dp))
                WXRender(c)
                Spacer(Modifier.height(12.dp))
                WXRow2("重新排盘" to { result = null }, "复制排盘" to {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("五行占", WuXingZhan.faceText(c)))
                    Toast.makeText(context, "排盘已复制", Toast.LENGTH_SHORT).show()
                })
                Spacer(Modifier.height(8.dp))
                WXRow2("存入卦账" to {
                    val createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    db.insert(createdAt, "五行占", "五行占", "四象五行", WuXingZhan.faceText(c),
                        "主位${c.zhu} · ${c.fourGreatVoid}")
                    Toast.makeText(context, "已存入卦账", Toast.LENGTH_SHORT).show()
                }, "问 AI" to {
                    AiBridge.askAi?.invoke("请用五行占解读这一盘：\n${WuXingZhan.faceText(c)}")
                })
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showDate) SPDateDialog(dt.toLocalDate(), { showDate = false }) { d -> dt = d.atTime(dt.toLocalTime()); showDate = false }
    if (showTime) SPTimeDialog(dt.toLocalTime(), { showTime = false }) { t: LocalTime -> dt = dt.toLocalDate().atTime(t); showTime = false }
    if (pickDigit in 0..3) {
        WXNumberDialog("起卦四数", (0..9).toList()) { v -> setDigit(pickDigit, v); pickDigit = -1 }
    } else if (pickDigit == 4) {
        WXNumberDialog("主位", (1..4).toList()) { v -> zhu = v; pickDigit = -1 }
    }
}

@Composable
private fun WXCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(WX_CARD).border(1.dp, WX_LINE, RoundedCornerShape(14.dp)).padding(16.dp)) { content() }
}

@Composable
private fun WXDigitBox(value: Int?, wide: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.then(if (wide) Modifier.fillMaxWidth() else Modifier.width(70.dp))) {
        Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(8.dp))
            .background(Color.White).border(1.dp, WX_LINE, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value?.toString() ?: "", color = WX_INK, fontSize = 22.sp,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("▾", color = Color(0xFF8A8478), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun WXNumberDialog(title: String, options: List<Int>, onPick: (Int) -> Unit) {
    Dialog(onDismissRequest = { }) {
        Column(Modifier.clip(RoundedCornerShape(14.dp)).background(WX_CARD).padding(18.dp)) {
            Text(title, color = WX_GOLD, fontSize = 15.sp, fontFamily = FontFamily.Serif)
            Spacer(Modifier.height(12.dp))
            val rows = options.chunked(if (options.size > 5) 5 else options.size)
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { v ->
                        Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(9.dp))
                            .background(Color.White).border(1.dp, WX_LINE, RoundedCornerShape(9.dp))
                            .clickable { onPick(v) }, contentAlignment = Alignment.Center) {
                            Text(v.toString(), color = WX_INK, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun WXRender(c: WuXingZhan.Chart) {
    // 四柱卡片：干支 + 空亡 + 纳音（与网页 renderFourPillars 一致）
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (p in c.pillars) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFFFF)).border(1.dp, WX_LINE, RoundedCornerShape(10.dp))
                .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    Text(p.gz[0].toString(), color = WX_WX_COLOR[wxGanWuxing(p.gz[0].toString())] ?: WX_GOLD,
                        fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text(p.gz[1].toString(), color = WX_WX_COLOR[LunarCalendar.ZHI_WUXING[p.gz[1].toString()] ?: ""] ?: WX_GOLD,
                        fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(p.xk, color = Color(0xFF8A8478), fontSize = 11.sp)
                Spacer(Modifier.height(3.dp))
                Text(p.ny, color = Color(0xFF8A8478), fontSize = 11.sp)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    if (c.fourGreatVoid != "无") {
        Text(c.fourGreatVoid, color = WX_INK, fontSize = 22.sp, fontFamily = FontFamily.Serif,
            modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(12.dp))
    }
    // 四象：每柱六行竖排（数 / 主客介辅 / 五行 / 旺衰 / 长生首字 / 六亲）
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        c.yaos.forEach { y ->
            Column(Modifier.weight(1f).height(284.dp).clip(RoundedCornerShape(12.dp))
                .background(if (y.type == "主") Color(0xFFFFFAF2) else Color(0xFFF7F3EB))
                .border(1.dp, WX_LINE, RoundedCornerShape(12.dp))
                .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                listOf(
                    if (y.num == 10) "十" else LunarCalendar.cnNumber(y.num),
                    y.type, y.wuxing, y.status, y.changshengShort, y.liuqin
                ).forEach { line ->
                    Text(line, color = WX_INK, fontSize = 23.sp, fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold, lineHeight = 30.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    WXCard {
        Text("基本关系：", color = WX_INK, fontSize = 15.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        c.relations.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.title, color = Color(0xFF6B6258), fontSize = 12.sp, modifier = Modifier.width(78.dp))
                Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(WX_PINK).border(1.dp, Color(0xFFF0C8C8), RoundedCornerShape(10.dp))
                    .padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text("主（${r.rel}）${r.target}", color = WX_RED, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("起课：${c.solarText} · ${c.lunarText} · 四数 ${c.digits.joinToString("/")} · 主位 ${c.zhu}",
            color = Color(0xFF9A8E7A), fontSize = 10.5.sp)
    }
}

@Composable
private fun WXRow2(a: Pair<String, () -> Unit>, b: Pair<String, () -> Unit>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WXButton(a.first, Modifier.weight(1f), a.second)
        WXButton(b.first, Modifier.weight(1f), b.second)
    }
}

@Composable
private fun WXButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(WX_CARD)
        .border(1.dp, WX_LINE, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = WX_GOLD, fontSize = 13.sp, fontFamily = FontFamily.Serif)
    }
}
