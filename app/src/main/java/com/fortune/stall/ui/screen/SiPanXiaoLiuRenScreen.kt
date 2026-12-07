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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import com.fortune.stall.engine.SiPanXiaoLiuRen
import com.fortune.stall.engine.SiPanXiaoLiuRenNotes
import com.fortune.stall.ui.components.Starfield
import com.fortune.stall.ui.theme.AppColors
import com.fortune.stall.util.AiBridge
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val SP_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private val SP_BG = Color(0xFFF5F1E8)
private val SP_CARD = Color(0xFFFBF8F1)
private val SP_LINE = Color(0x33B89B6A)
private val SP_GOLD = Color(0xFFA8843E)
private val SP_RED = Color(0xFFB23A2E)
private val SP_WX_COLOR = mapOf(
    "木" to Color(0xFF3E7A4E), "火" to Color(0xFFC0392B), "土" to Color(0xFF9A6F2E),
    "金" to Color(0xFF7A7A80), "水" to Color(0xFF2E5C8A)
)
// 六亲注释模式短标签（与引擎 NOTE_MODE_LABELS 对应）
private val SP_NOTE_SHORT = listOf(
    "default" to "默认", "love_male" to "男问", "love_female" to "女问",
    "career" to "事业", "fortune" to "运势")

// 天干五行（用于宫格干支着色，对齐前端 stemClass）
private fun ganWuxing(gan: String): String = when (gan) {
    "甲", "乙" -> "木"; "丙", "丁" -> "火"; "戊", "己" -> "土"
    "庚", "辛" -> "金"; "壬", "癸" -> "水"; else -> ""
}

/** 四盘小六壬 · 六宫全排页（小六壬传承分支之一） */
@Composable
fun SiPanXiaoLiuRenScreen(db: FortuneDb, onBack: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(SiPanXiaoLiuRen.Mode.TIME) }
    var dt by remember { mutableStateOf(LocalDateTime.now()) }
    var numA by remember { mutableStateOf("") }
    var numB by remember { mutableStateOf("") }
    var numC by remember { mutableStateOf("") }
    var single by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var noteMode by remember { mutableStateOf("default") }
    var result by remember { mutableStateOf<SiPanXiaoLiuRen.Chart?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var detailCell by remember { mutableStateOf<SiPanXiaoLiuRen.Cell?>(null) }

    fun doCast() {
        try {
            result = when (mode) {
                SiPanXiaoLiuRen.Mode.TIME -> SiPanXiaoLiuRen.cast(mode, dt, noteMode = noteMode)
                SiPanXiaoLiuRen.Mode.THREE -> {
                    val a = numA.toIntOrNull(); val b = numB.toIntOrNull(); val c = numC.toIntOrNull()
                    require(a != null && b != null && c != null && a in 1..99 && b in 1..99 && c in 1..99) { "请填入三个 1–99 的数" }
                    SiPanXiaoLiuRen.cast(mode, dt, numbers = listOf(a, b, c), noteMode = noteMode)
                }
                SiPanXiaoLiuRen.Mode.SINGLE -> {
                    val n = single.toIntOrNull()
                    require(n != null && n in 1..99) { "请填入一个 1–99 的数" }
                    SiPanXiaoLiuRen.cast(mode, dt, single = n, noteMode = noteMode)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: "排盘失败", Toast.LENGTH_SHORT).show()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize())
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
                    Text("四 盘 小 六 壬", color = AppColors.Paper, fontSize = 19.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 2.sp)
                    Text("三传落宫 · 六宫全排 · 独立体系", color = AppColors.Muted, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp))
                }
            }
            Spacer(Modifier.height(18.dp))

            if (result == null) {
                SPCard {
                    Text("预测事项", color = SP_GOLD, fontSize = 13.sp, fontFamily = FontFamily.Serif)
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = question, onValueChange = { question = it.take(120) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("输入你所问之事…", color = Color(0xFFAAA39A), fontSize = 13.sp) },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                            focusedTextColor = Color(0xFF3A3226), unfocusedTextColor = Color(0xFF3A3226),
                            cursorColor = SP_GOLD, focusedBorderColor = SP_GOLD, unfocusedBorderColor = SP_LINE
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                SPCard {
                    Text("起课方式", color = SP_GOLD, fontSize = 13.sp, fontFamily = FontFamily.Serif)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SiPanXiaoLiuRen.Mode.values().forEach { m ->
                            val sel = mode == m
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (sel) SP_GOLD else Color(0x12000000))
                                .clickable { mode = m }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center) {
                                Text(m.label, color = if (sel) Color.White else Color(0xFF6B6258), fontSize = 11.5.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    when (mode) {
                        SiPanXiaoLiuRen.Mode.TIME -> {
                            Text("公历时间", color = SP_GOLD, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(dt.format(SP_DT_FMT), color = Color(0xFF3A3226), fontSize = 15.sp,
                                    fontFamily = FontFamily.Monospace, modifier = Modifier.clickable { showDate = true })
                                Spacer(Modifier.width(8.dp))
                                Text("↻", color = SP_RED, fontSize = 18.sp,
                                    modifier = Modifier.clickable { dt = LocalDateTime.now() })
                                Spacer(Modifier.width(8.dp))
                                Text("选时", color = SP_GOLD, fontSize = 11.sp,
                                    modifier = Modifier.clickable { showTime = true })
                            }
                        }
                        SiPanXiaoLiuRen.Mode.THREE -> {
                            Text("三个数（各 1–99）", color = SP_GOLD, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SPNumBox("第一数", numA) { numA = it }
                                SPNumBox("第二数", numB) { numB = it }
                                SPNumBox("第三数", numC) { numC = it }
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(SP_GOLD)
                                .clickable {
                                    numA = (1..99).random().toString()
                                    numB = (1..99).random().toString()
                                    numC = (1..99).random().toString()
                                }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text("随机三数", color = Color.White, fontSize = 11.sp)
                            }
                        }
                        SiPanXiaoLiuRen.Mode.SINGLE -> {
                            Text("一个数（1–99）", color = SP_GOLD, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SPNumBox("单数", single) { single = it }
                                Spacer(Modifier.width(10.dp))
                                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(SP_GOLD)
                                    .clickable { single = (1..99).random().toString() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text("随机", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SPCard {
                    Text("六亲注释", color = SP_GOLD, fontSize = 13.sp, fontFamily = FontFamily.Serif)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        SP_NOTE_SHORT.forEach { (key, label) ->
                            val sel = noteMode == key
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if (sel) SP_GOLD else Color(0x12000000))
                                .clickable { noteMode = key }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center) {
                                Text(label, color = if (sel) Color.White else Color(0xFF6B6258), fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("按注释切换六亲象意（不影响排盘落宫）", color = Color(0xFF9A8E7A), fontSize = 10.sp)
                }
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFC0532B), Color(0xFFD4703E))))
                    .clickable { doCast() }, contentAlignment = Alignment.Center) {
                    Text("起 卦 排 盘", color = Color.White, fontSize = 17.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 4.sp)
                }
            } else {
                SPRender(result!!, question, detailCell) { detailCell = it }
                Spacer(Modifier.height(14.dp))
                SPRow2(
                    "重新起卦" to { result = null },
                    "复制排盘" to {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("四盘小六壬", SiPanXiaoLiuRen.faceText(result!!)))
                        Toast.makeText(context, "排盘已复制", Toast.LENGTH_SHORT).show()
                    }
                )
                Spacer(Modifier.height(8.dp))
                SPRow2(
                    "存入卦账" to {
                        val createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                        db.insert(createdAt, question.ifBlank { "四盘小六壬" }, "四盘小六壬", "六宫全排",
                            SiPanXiaoLiuRen.faceText(result!!), "自身落${SiPanXiaoLiuRen.GONGS[result!!.selfPalace]}")
                        Toast.makeText(context, "已存入卦账", Toast.LENGTH_SHORT).show()
                    },
                    "问 AI" to {
                        AiBridge.askAi?.invoke("请用四盘小六壬解读这一卦：\n${SiPanXiaoLiuRen.faceText(result!!)}" +
                            if (question.isBlank()) "" else "\n\n我所问之事：$question")
                    }
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showDate) SPDateDialog(dt.toLocalDate(), { showDate = false }) { d -> dt = d.atTime(dt.toLocalTime()); showDate = false }
    if (showTime) SPTimeDialog(dt.toLocalTime(), { showTime = false }) { t -> dt = dt.toLocalDate().atTime(t); showTime = false }
    detailCell?.let { SPDetailDialog(it) { detailCell = null } }
}

@Composable
private fun SPCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(SP_CARD).border(1.dp, SP_LINE, RoundedCornerShape(14.dp)).padding(16.dp)) { content() }
}

@Composable
private fun SPNumBox(label: String, value: String, onChange: (String) -> Unit) {
    Column(Modifier.width(88.dp)) {
        Text(label, color = SP_GOLD, fontSize = 10.5.sp)
        Spacer(Modifier.height(5.dp))
        androidx.compose.material3.OutlinedTextField(
            value = value, onValueChange = { if (it.isEmpty() || (it.all { c -> c.isDigit() } && it.length <= 2)) onChange(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("1-99", color = Color(0xFFAAA39A), fontSize = 12.sp) },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                focusedTextColor = Color(0xFF3A3226), unfocusedTextColor = Color(0xFF3A3226),
                cursorColor = SP_GOLD, focusedBorderColor = SP_GOLD, unfocusedBorderColor = SP_LINE
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
        )
    }
}

@Composable
private fun SPRender(c: SiPanXiaoLiuRen.Chart, question: String, detail: SiPanXiaoLiuRen.Cell?, onDetail: (SiPanXiaoLiuRen.Cell?) -> Unit) {
    SPCard {
        Text("起 课 信 息", color = SP_GOLD, fontSize = 12.sp, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(10.dp))
        SPInfo("事项", if (question.isNotBlank()) question else "未填")
        SPInfo("起课", "${c.mode.label} · ${c.solarText}")
        SPInfo("注释", SiPanXiaoLiuRen.NOTE_MODE_LABELS[c.noteMode] ?: "默认")
        SPInfo("农历", c.lunarText)
        SPInfo("三传", c.inputs.joinToString(" / ") +
            (c.monthPalace?.let { "　月→${SiPanXiaoLiuRen.GONGS[it]}" } ?: "　无月传") +
            "　日→${SiPanXiaoLiuRen.GONGS[c.dayPalace]}" +
            "　时→${SiPanXiaoLiuRen.GONGS[c.selfPalace]}(自身)")
    }
    Spacer(Modifier.height(10.dp))
    // 四柱卡片（对齐网页前端 renderFourPillars：干支 + 空亡 + 纳音）
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (p in c.pillars) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFFFF)).border(1.dp, SP_LINE, RoundedCornerShape(10.dp))
                .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // 干支（按天干/地支五行分别着色）
                Row {
                    Text(p.gz[0].toString(), color = SP_WX_COLOR[ganWuxing(p.gz[0].toString())] ?: SP_GOLD,
                        fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text(p.gz[1].toString(), color = SP_WX_COLOR[com.fortune.stall.util.LunarCalendar.ZHI_WUXING[p.gz[1].toString()] ?: ""] ?: SP_GOLD,
                        fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(p.xk, color = Color(0xFF8A8478), fontSize = 11.sp)
                Spacer(Modifier.height(3.dp))
                Text(p.ny, color = Color(0xFF8A8478), fontSize = 11.sp)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    SPCard {
        Text("六 宫 盘 面 · 点宫看断语", color = SP_GOLD, fontSize = 12.sp, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(12.dp))
        // 两行六宫，按 index 0-2 / 3-5
        for (row in 0 until 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for (col in 0 until 3) {
                    val cell = c.cells[row * 3 + col]
                    val wx = com.fortune.stall.util.LunarCalendar.ZHI_WUXING[cell.branch] ?: ""
                    val tint = SP_WX_COLOR[wx] ?: SP_GOLD
                    Box(Modifier.weight(1f).height(152.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (cell.isSelf) Color(0xFFFFF3E0) else Color(0xFFF4EEE1))
                        .border(1.dp, if (cell.isSelf) SP_RED else SP_LINE, RoundedCornerShape(10.dp))
                        .clickable { onDetail(cell) }.padding(horizontal = 7.dp, vertical = 8.dp)) {
                        // 对齐前端 grid-template-areas：左上六神 / 右上五星+气 / 左中干支 / 正中宫名 / 右下六亲 / 左下标记
                        // 六神 + 神注（左上）
                        Column(Modifier.align(Alignment.TopStart)) {
                            Text(cell.deadGod, color = Color(0xFF8A6E4A), fontSize = 13.sp,
                                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            if (cell.deadGodNote.isNotEmpty())
                                Text(cell.deadGodNote, color = Color(0xFF8A8478), fontSize = 9.sp)
                        }
                        // 五星 + 气盛气弱（右上）
                        Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
                            Text(cell.star, color = Color(0xFF7A6C58), fontSize = 12.sp)
                            if (cell.starStatus.isNotEmpty())
                                Text(cell.starStatus, color = Color(0xFF9A6F2E), fontSize = 9.sp)
                        }
                        // 天干 + 地支（左中，各按五行着色）
                        Column(Modifier.align(Alignment.CenterStart)) {
                            Text(cell.stem, color = SP_WX_COLOR[ganWuxing(cell.stem)] ?: SP_GOLD,
                                fontSize = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            Text(cell.branch, color = tint,
                                fontSize = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                        }
                        // 宫名 + 宫注（正中）
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(cell.gong, color = tint, fontSize = 20.sp,
                                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            if (cell.gongNote.isNotEmpty())
                                Text(cell.gongNote, color = Color(0xFF9A8E7A), fontSize = 9.sp)
                        }
                        // 六亲 + 亲注（右下）
                        Column(Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
                            Text(cell.relative, color = SP_RED, fontSize = 13.sp,
                                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            if (cell.relativeNote.isNotEmpty())
                                Text(cell.relativeNote, color = Color(0xFF8A8478), fontSize = 9.sp)
                        }
                        // 月/日/时标记（左下）
                        if (cell.mark.isNotEmpty())
                            Text(cell.mark, color = SP_RED, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart))
                    }
                }
            }
            if (row == 0) Spacer(Modifier.height(7.dp))
        }
    }
    if (detail != null) {
        Spacer(Modifier.height(12.dp))
        SPCard {
            Text("${detail.gong} · ${detail.relative}临${detail.deadGod}", color = SP_GOLD,
                fontSize = 14.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            SPDetailLine("宫位", detail.gongNote)
            SPDetailLine("干支", "${detail.stem}${detail.branch} · ${detail.star}${detail.starStatus}")
            Spacer(Modifier.height(8.dp))
            val note = SiPanXiaoLiuRenNotes.SYMBOLS[detail.relative]
            if (note != null) {
                SPDetailLine("用神总论", note.intro)
                val gongTxt = note.gongs[detail.gong]
                if (gongTxt != null && gongTxt.size >= 2) {
                    Spacer(Modifier.height(6.dp))
                    SPDetailLine("临宫断语", gongTxt[0])
                    SPDetailLine("字义拆解", gongTxt[1])
                }
                val godTxt = note.gods[detail.deadGod]
                if (godTxt != null && godTxt.size >= 2) {
                    Spacer(Modifier.height(6.dp))
                    SPDetailLine("临神断语", godTxt[0])
                    SPDetailLine("字义拆解", godTxt[1])
                }
            }
        }
    }
}

@Composable
private fun SPInfo(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = SP_GOLD, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
        Text(value, color = Color(0xFF5A5044), fontSize = 11.5.sp, modifier = Modifier.weight(1f), lineHeight = 17.sp)
    }
}

@Composable
private fun SPDetailLine(label: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text("$label：", color = SP_GOLD, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text, color = Color(0xFF5A5044), fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SPRow2(a: Pair<String, () -> Unit>, b: Pair<String, () -> Unit>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SPButton(a.first, Modifier.weight(1f), a.second)
        SPButton(b.first, Modifier.weight(1f), b.second)
    }
}

@Composable
private fun SPButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(SP_CARD)
        .border(1.dp, SP_LINE, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = SP_GOLD, fontSize = 13.sp, fontFamily = FontFamily.Serif)
    }
}

@Composable
private fun SPDetailDialog(cell: SiPanXiaoLiuRen.Cell, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(SP_CARD)
            .padding(18.dp).verticalScroll(rememberScrollState())) {
            Text("${cell.gong} · ${cell.relative}临${cell.deadGod}", color = SP_RED,
                fontSize = 16.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("${cell.stem}${cell.branch}　${cell.star}${cell.starStatus}",
                color = Color(0xFF6B5F4E), fontSize = 12.sp)
            Text("${cell.relative}（${cell.relativeNote}）　${cell.deadGod}（${cell.deadGodNote}）　${cell.gongNote}",
                color = Color(0xFF6B5F4E), fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            val note = SiPanXiaoLiuRenNotes.SYMBOLS[cell.relative]
            if (note != null) {
                SPDetailLine("用神总论", note.intro)
                note.gongs[cell.gong]?.let { t ->
                    Spacer(Modifier.height(8.dp)); SPDetailLine("临宫断语", t[0]); SPDetailLine("字义拆解", t[1])
                }
                note.gods[cell.deadGod]?.let { t ->
                    Spacer(Modifier.height(8.dp)); SPDetailLine("临神断语", t[0]); SPDetailLine("字义拆解", t[1])
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SP_GOLD)
                .clickable(onClick = onClose).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text("关闭", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SPDateDialog(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    var y by remember { mutableStateOf(initial.year) }
    var m by remember { mutableStateOf(initial.monthValue) }
    var d by remember { mutableStateOf(initial.dayOfMonth) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(SP_CARD).padding(20.dp)) {
            Text("选择日期", color = SP_GOLD, fontSize = 16.sp, fontFamily = FontFamily.Serif)
            Spacer(Modifier.height(14.dp))
            SPStepper("年", y, 1900, 2100) { y = it }
            SPStepper("月", m, 1, 12) { m = it }
            SPStepper("日", d, 1, 31) { d = it }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x12000000))
                    .clickable(onClick = onDismiss).padding(horizontal = 22.dp, vertical = 10.dp)) { Text("取消", color = Color(0xFF6B6258), fontSize = 13.sp) }
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(SP_GOLD)
                    .clickable {
                        val safe = d.coerceAtMost(java.time.YearMonth.of(y, m).lengthOfMonth())
                        onConfirm(LocalDate.of(y, m, safe))
                    }.padding(horizontal = 22.dp, vertical = 10.dp)) { Text("确定", color = Color.White, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun SPTimeDialog(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    var h by remember { mutableStateOf(initial.hour) }
    var mi by remember { mutableStateOf(initial.minute) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(SP_CARD).padding(20.dp)) {
            Text("选择时间", color = SP_GOLD, fontSize = 16.sp, fontFamily = FontFamily.Serif)
            Spacer(Modifier.height(14.dp))
            SPStepper("时", h, 0, 23) { h = it }
            SPStepper("分", mi, 0, 59) { mi = it }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x12000000))
                    .clickable(onClick = onDismiss).padding(horizontal = 22.dp, vertical = 10.dp)) { Text("取消", color = Color(0xFF6B6258), fontSize = 13.sp) }
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(SP_GOLD)
                    .clickable { onConfirm(LocalTime.of(h, mi)) }.padding(horizontal = 22.dp, vertical = 10.dp)) { Text("确定", color = Color.White, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun SPStepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SP_GOLD, fontSize = 12.sp, modifier = Modifier.width(30.dp))
        Text("−", color = SP_RED, fontSize = 20.sp, modifier = Modifier.clickable { onChange((value - 1).coerceAtLeast(min)) }.padding(horizontal = 12.dp))
        Text(value.toString(), color = Color(0xFF3A3226), fontSize = 15.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
        Text("＋", color = SP_RED, fontSize = 20.sp, modifier = Modifier.clickable { onChange((value + 1).coerceAtMost(max)) }.padding(horizontal = 12.dp))
    }
}
