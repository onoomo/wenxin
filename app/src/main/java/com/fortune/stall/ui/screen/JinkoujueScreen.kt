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
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.jishiyu.Jinkoujue
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.components.ResultActionBar
import com.fortune.stall.ui.theme.AppColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 金口诀专用起课页：时间/阴历 + 月将地分十二宫（与戚都翁同风格） */
@Composable
fun JinkoujueCastScreen(db: FortuneDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dtFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
    var dtText by remember { mutableStateOf(LocalDateTime.now().format(dtFmt)) }
    var showDate by remember { mutableStateOf(false) }
    var calType by remember { mutableStateOf(0) }          // 0阳历 1阴历
    var lunarLeap by remember { mutableStateOf(0) }        // 0平月 1闰月
    var lunarMonth by remember { mutableStateOf("") }
    var lunarDay by remember { mutableStateOf("") }
    var yueJiang by remember { mutableStateOf(-1) }
    var diFen by remember { mutableStateOf(-1) }
    var result by remember { mutableStateOf<Jinkoujue.Result?>(null) }
    var castDt by remember { mutableStateOf(LocalDateTime.now()) }
    var question by remember { mutableStateOf("") }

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
                    Text("金 口 诀", color = AppColors.Paper, fontSize = 19.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 3.sp)
                    Text("月将地分 · 四位一卦", color = AppColors.Muted, fontSize = 10.sp,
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
                JiRow("起课时间：") { JiDateInput(dtText, { showDate = true }, Modifier.fillMaxWidth()) }
                Spacer(Modifier.height(12.dp))
                JiChipLine("历法：", listOf("阳历", "阴历"), calType) { calType = it }
                if (calType == 1) {
                    Spacer(Modifier.height(12.dp))
                    JiChipLine("月序：", listOf("平月", "闰月"), lunarLeap) { lunarLeap = it }
                    Spacer(Modifier.height(12.dp))
                    JiRow("农历月日：") {
                        JiInput(lunarMonth, { lunarMonth = it.filter { c -> c.isDigit() }.take(2) }, "月(1-12)",
                            Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        JiInput(lunarDay, { lunarDay = it.filter { c -> c.isDigit() }.take(2) }, "日",
                            Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                JiChipLine("月将：", Jinkoujue.ZHI.toList(), yueJiang) { yueJiang = it }
                Spacer(Modifier.height(12.dp))
                JiChipLine("地分：", Jinkoujue.ZHI.toList(), diFen) { diFen = it }
                Spacer(Modifier.height(12.dp))
                JiRow("预测事项：") { JiInput(question, { question = it.take(30) }, "输入预测事项（选填）", Modifier.fillMaxWidth()) }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(24.dp))
                    .background(JiForm.RED).clickable {
                        try {
                            if (yueJiang < 0) { Toast.makeText(ctx, "还没点月将哦", Toast.LENGTH_SHORT).show(); return@clickable }
                            if (diFen < 0) { Toast.makeText(ctx, "还没点地分哦", Toast.LENGTH_SHORT).show(); return@clickable }
                            val dt = LocalDateTime.parse(dtText.trim(), dtFmt)
                            val lunarInput = if (calType == 1) {
                                val m = lunarMonth.toIntOrNull() ?: throw IllegalArgumentException("农历月不正确")
                                val d = lunarDay.toIntOrNull() ?: throw IllegalArgumentException("农历日不正确")
                                Triple(m, d, lunarLeap == 1)
                            } else null
                            castDt = dt
                            result = Jinkoujue.paipan(dt, yueJiang + 1, diFen + 1, lunarInput)
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }, contentAlignment = Alignment.Center) {
                    Text("起 课", color = Color.White, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }

            result?.let { r ->
                Spacer(Modifier.height(18.dp))
                JkResultBody(db, r, question, castDt, onReset = { result = null })
            }
            Spacer(Modifier.height(40.dp))
        }
    }
    if (showDate) JiDateTimeDialog(
        initial = try { LocalDateTime.parse(dtText.trim(), dtFmt) } catch (e: Exception) { LocalDateTime.now() },
        onDismiss = { showDate = false },
        onConfirm = { dt -> dtText = dt.format(dtFmt); showDate = false }
    )
}

private val JK_LABEL = Color(0xFF4A5A8A)
private val JK_TEXT = Color(0xFF2A2620)
private val JK_RED = Color(0xFFB0392E)

private fun jkWxColor(wx: String) = when (wx) {
    "金" -> Color(0xFFFFA500); "水" -> Color(0xFF0074E4); "木" -> Color(0xFF00A879)
    "火" -> Color(0xFFED4D49); "土" -> Color(0xFFA64B00); else -> JK_TEXT
}

@Composable
private fun JkResultBody(
    db: FortuneDb, r: Jinkoujue.Result, question: String, dt: LocalDateTime,
    onReset: () -> Unit
) {
    var selected by remember(r) { mutableStateOf(r.selectedIndex) }
    val sel = r.palaces[selected]

    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)) {
            JkInfoLine("事项", question.ifEmpty { "输入预测事项" }, valueGray = question.isEmpty())
            JkInfoLine("日期", "${r.solarDate}　${r.lunarDate}")
            JkInfoLine("四柱", r.siZhu.joinToString(" "))
            JkInfoLine("旬空", "${r.xunkong}　年空 ${r.yearXunKong}")
            JkInfoLine("日旬", "${r.riXun}　四大空亡 ${r.siDaKongWang}")
            JkInfoLine("月将", "${r.yueJiang}　地分 ${r.diFen}　${r.yongMode}")
        }
        Spacer(Modifier.height(14.dp))

        // 选中宫三位大卡
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp)).background(Color.White)
                .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp, horizontal = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("人元", color = JK_LABEL, fontSize = 13.sp, modifier = Modifier.width(44.dp))
                Text(sel.renYuan, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXG[sel.renYuan] ?: ""),
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text(" ${sel.renWs}", color = Color(0xFF999999), fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("贵神", color = JK_LABEL, fontSize = 13.sp, modifier = Modifier.width(44.dp))
                Text(sel.guiZhi, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXZ[sel.guiZhi] ?: ""),
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text(sel.guiGan, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXG[sel.guiGan] ?: ""),
                    fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
                Text(" ${sel.guiName} ${sel.guiWs}", color = Color(0xFF999999), fontSize = 13.sp)
                if (sel.isYongGui) Text(" 用", color = JK_RED, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("将神", color = JK_LABEL, fontSize = 13.sp, modifier = Modifier.width(44.dp))
                Text(sel.jiangZhi, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXZ[sel.jiangZhi] ?: ""),
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text(sel.jiangGan, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXG[sel.jiangGan] ?: ""),
                    fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
                Text(" ${sel.jiangName} ${sel.jiangWs}", color = Color(0xFF999999), fontSize = 13.sp)
                if (sel.isYongJiang) Text(" 用", color = JK_RED, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("地分", color = JK_LABEL, fontSize = 13.sp, modifier = Modifier.width(44.dp))
                Text(sel.zhi, color = jkWxColor(com.fortune.stall.engine.jishiyu.Jinkoujue.WXZ[sel.zhi] ?: ""),
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text(" ${sel.diFenWs}　月支${r.monthZhi}　${if (r.isDayGui) "昼贵" else "夜贵"}",
                    color = Color(0xFF999999), fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(14.dp))

        // 十二宫盘
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(14.dp)).padding(vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                for (h in listOf("地分", "贵神", "将神", "人元"))
                    Text(h, color = JK_LABEL, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f))
            }
            r.palaces.forEachIndexed { i, p ->
                val isSel = i == selected
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (isSel) Color(0x14B0392E) else Color.Transparent)
                        .clickable { selected = i }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            p.zhi + (if (p.isYongGui || p.isYongJiang) "·用" else ""),
                            color = if (isSel) JK_RED else JK_TEXT,
                            fontSize = 15.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Serif
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text("${p.guiName}${p.guiZhi}", color = JK_TEXT, fontSize = 14.sp)
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text("${p.jiangName}${p.jiangZhi}", color = JK_TEXT, fontSize = 14.sp)
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(p.renYuan, color = JK_TEXT, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("点击任意一行查看该地分四位详情", color = Color(0xFFBBBBBB), fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))

        ResultActionBar(
            faceText = jkFaceText(r, question),
            onSave = {
                db.insert(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    question, "jinkoujue", "金口诀", jkFaceText(r, question),
                    "${r.yueJiang}将${r.diFen}分")
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFBF8F1)).border(1.dp, Color(0x886B6258), RoundedCornerShape(10.dp))
            .clickable { onReset() }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text("重新起课", color = Color(0xFFA8843E), fontSize = 13.sp,
                fontFamily = FontFamily.Serif)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** 完整金口诀盘面文本：供存档/卦账复制/问AI 统一使用 */
private fun jkFaceText(r: Jinkoujue.Result, question: String) = buildString {
    appendLine("【金口诀 · 月将地分排盘】")
    if (question.isNotBlank()) appendLine("事项：$question")
    appendLine("日期：${r.solarDate}　农历：${r.lunarDate}")
    appendLine("四柱：${r.siZhu.joinToString(" ")}　旬空：${r.xunkong}　年空：${r.yearXunKong}")
    appendLine("日旬：${r.riXun}　四大空亡：${r.siDaKongWang}")
    appendLine("月将：${r.yueJiang}　地分：${r.diFen}　月支：${r.monthZhi}　${if (r.isDayGui) "昼贵" else "夜贵"}　${r.yongMode}")
    appendLine()
    appendLine("── 地分十二宫 ──")
    r.palaces.forEach { p ->
        val yong = if (p.isYongGui) "[贵·用]" else if (p.isYongJiang) "[将·用]" else ""
        appendLine("${p.zhi}　${p.guiName}${p.guiZhi}(${p.guiGan})${p.guiWs}　${p.jiangName}${p.jiangZhi}(${p.jiangGan})${p.jiangWs}　人元${p.renYuan}${p.renWs}$yong")
    }
}

@Composable
private fun JkInfoLine(label: String, value: String, valueGray: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 14.dp)) {
        Text(label, color = JK_LABEL, fontSize = 15.sp, modifier = Modifier.width(52.dp))
        Text(value, color = if (valueGray) Color(0xFF999999) else JK_TEXT, fontSize = 15.sp)
    }
}
