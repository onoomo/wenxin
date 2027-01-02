package com.fortune.stall.ui.screen

import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.R
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.xiaoqimen.FeiGongXiaoQiMen
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.components.ResultActionBar
import com.fortune.stall.ui.theme.AppColors
import com.fortune.stall.util.LunarCalendar
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.max

/** 飞宫小奇门起课/结果页 —— 移植自易学工具 2.0.0 的 pages_tuiYan/xqdate + pages_tuiYan/xq */
@Composable
fun XiaoQiMenScreen(db: FortuneDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    var calType by remember { mutableStateOf(0) }        // 0阳历 1阴历
    var solarDate by remember { mutableStateOf(LocalDate.now()) }
    var showDate by remember { mutableStateOf(false) }
    var lunarLeap by remember { mutableStateOf(0) }
    var lunarYear by remember { mutableStateOf(LocalDate.now().year.toString()) }
    var lunarMonth by remember { mutableStateOf("") }
    var lunarDay by remember { mutableStateOf("") }
    var hourIdx by remember { mutableStateOf(FeiGongXiaoQiMen.HOUR_NUMBERS.indexOf(LocalDateTime.now().hour).let { if (it < 0) 0 else it }) }
    var question by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<FeiGongXiaoQiMen.Result?>(null) }
    var preview by remember { mutableStateOf(false) }
    var showBaixiao by remember { mutableStateOf(false) }
    var liuYear by remember { mutableStateOf<Int?>(null) }
    var castDt by remember { mutableStateOf(LocalDateTime.now()) }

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
                    Text("飞 宫 小 奇 门", color = AppColors.Paper, fontSize = 19.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 3.sp)
                    Text("时支定盘 · 九宫飞宫", color = AppColors.Muted, fontSize = 10.sp,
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
                JiChipLine("历法：", listOf("阳历", "阴历"), calType) { calType = it }
                Spacer(Modifier.height(12.dp))
                if (calType == 0) {
                    JiRow("起课日期：") {
                        JiDateInput(solarDate.format(dateFmt), { showDate = true }, Modifier.fillMaxWidth())
                    }
                } else {
                    JiRow("农历年：") {
                        JiInput(lunarYear, { lunarYear = it.filter { c -> c.isDigit() }.take(4) }, "年(1900-2100)",
                            Modifier.fillMaxWidth(), mono = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    JiChipLine("月序：", listOf("平月", "闰月"), lunarLeap) { lunarLeap = it }
                    Spacer(Modifier.height(10.dp))
                    JiRow("农历月日：") {
                        JiInput(lunarMonth, { lunarMonth = it.filter { c -> c.isDigit() }.take(2) }, "月(1-12)",
                            Modifier.weight(1f), mono = true)
                        Spacer(Modifier.width(8.dp))
                        JiInput(lunarDay, { lunarDay = it.filter { c -> c.isDigit() }.take(2) }, "日",
                            Modifier.weight(1f), mono = true)
                    }
                }
                Spacer(Modifier.height(12.dp))
                JiChipLine(
                    "时辰（点选小时）：",
                    FeiGongXiaoQiMen.HOURS.split(","), hourIdx
                ) { hourIdx = it }
                Spacer(Modifier.height(12.dp))
                JiRow("预测事项：") { JiInput(question, { question = it.take(30) }, "输入预测事项（选填）", Modifier.fillMaxWidth()) }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(24.dp))
                    .background(JiForm.RED).clickable {
                        try {
                            val hour = FeiGongXiaoQiMen.HOUR_NUMBERS[max(0, hourIdx)]
                            val r = if (calType == 0) {
                                castDt = solarDate.atTime(hour, 18)
                                FeiGongXiaoQiMen.cast(castDt)
                            } else {
                                val y = lunarYear.toIntOrNull() ?: throw IllegalArgumentException("农历年不正确")
                                val m = lunarMonth.toIntOrNull() ?: throw IllegalArgumentException("农历月不正确")
                                val d = lunarDay.toIntOrNull() ?: throw IllegalArgumentException("农历日不正确")
                                val solar = LunarCalendar.lunarToSolar(y, m, d, lunarLeap == 1)
                                    ?: throw IllegalArgumentException("该农历日期不存在（含闰月限制）")
                                castDt = solar.atTime(hour, 18)
                                FeiGongXiaoQiMen.castLunar(y, m, d, lunarLeap == 1, hour, y)
                                    ?: throw IllegalArgumentException("农历换算失败")
                            }
                            result = r
                            liuYear = castDt.year
                            preview = false
                            showBaixiao = false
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
                XqResultBody(
                    db = db, r = r, question = question, dt = castDt,
                    liuYear = liuYear, showBaixiao = showBaixiao,
                    onToggleBaixiao = { showBaixiao = !showBaixiao },
                    onPreview = { preview = true },
                    onReset = { result = null }
                )
            }
            Spacer(Modifier.height(40.dp))
        }

        // 全屏预览盘图（对应原 APK previewVisible 遮罩）
        if (preview && result != null) {
            Box(
                Modifier.fillMaxSize().background(Color(0xF2000000))
                    .clickable { preview = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = panRes(result!!.panIndex)),
                    contentDescription = "飞宫小奇门九宫盘",
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                        .clickable { preview = false },
                    contentScale = ContentScale.Fit
                )
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = 16.dp)
                        .size(36.dp).clip(RoundedCornerShape(50))
                        .background(Color(0x55FFFFFF)).clickable { preview = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", color = Color.White, fontSize = 24.sp)
                }
            }
        }
    }
    if (showDate) JiDateTimeDialog(
        initial = solarDate.atTime(12, 0),
        onDismiss = { showDate = false },
        onConfirm = { dt -> solarDate = dt.toLocalDate(); showDate = false }
    )
}

private fun panRes(index: Int): Int = when (index.coerceIn(1, 12)) {
    1 -> R.drawable.xq_1
    2 -> R.drawable.xq_2
    3 -> R.drawable.xq_3
    4 -> R.drawable.xq_4
    5 -> R.drawable.xq_5
    6 -> R.drawable.xq_6
    7 -> R.drawable.xq_7
    8 -> R.drawable.xq_8
    9 -> R.drawable.xq_9
    10 -> R.drawable.xq_10
    11 -> R.drawable.xq_11
    else -> R.drawable.xq_12
}

private val XQ_LABEL = Color(0xFF4A5A8A)
private val XQ_TEXT = Color(0xFF2A2620)
private val XQ_RED = Color(0xFFB0392E)

@Composable
private fun XqResultBody(
    db: FortuneDb, r: FeiGongXiaoQiMen.Result, question: String,
    dt: LocalDateTime, liuYear: Int?, showBaixiao: Boolean,
    onToggleBaixiao: () -> Unit, onPreview: () -> Unit, onReset: () -> Unit
) {
    val face = remember(r, question, liuYear) { FeiGongXiaoQiMen.faceText(r, question, liuYear) }
    Column(Modifier.fillMaxWidth()) {
        // 信息卡（对应原 APK xq-info-card：公历、农历、五行）
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)) {
            XqInfoLine("公历", "${r.solarDate}　${r.week}")
            XqInfoLine("农历", r.lunarDate)
            XqInfoLine("五行", r.wuxing)
        }
        Spacer(Modifier.height(14.dp))

        // 九宫盘卡（对应原 APK xq-board-card：四柱旬空头 + 时支选图）
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                XqPillar(r.year, r.xunkongYear)
                Text(" ", fontSize = 12.sp)
                XqPillar(r.month, "")
                Text(" ", fontSize = 12.sp)
                XqPillar(r.day, r.xunkongDay)
                Text(" ", fontSize = 12.sp)
                XqPillar(r.hour, "")
            }
            Spacer(Modifier.height(10.dp))
            Image(
                painter = painterResource(id = panRes(r.panIndex)),
                contentDescription = "飞宫小奇门九宫盘（${r.hourZhi}时）",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onPreview),
                contentScale = ContentScale.FillWidth
            )
            Spacer(Modifier.height(6.dp))
            Text("点击盘图可全屏预览 · ${r.hourZhi}时 → 第${r.panIndex}盘",
                color = Color(0xFFBBBBBB), fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(14.dp))

        // 数字起宫（原 APK df6b 保留算法，展开可查）
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFBF8F1)).border(1.dp, Color(0x886B6258), RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleBaixiao).padding(vertical = 11.dp),
            contentAlignment = Alignment.Center) {
            Text(if (showBaixiao) "收起数字起宫（乾·白·时·灵）" else "展开数字起宫（乾·白·时·灵）",
                color = Color(0xFFA8843E), fontSize = 12.5.sp, fontFamily = FontFamily.Serif)
        }
        if (showBaixiao) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White)
                .padding(horizontal = 14.dp, vertical = 12.dp)) {
                XqInfoLine("起数", r.baixiao.mgNum)
                r.baixiao.palaces.forEach { (name, p, ws) ->
                    XqInfoLine(name + "宫", "${p.text}(${p.num}) ${p.model} · ${ws} · ${p.position}")
                }
                if (liuYear != null) {
                    FeiGongXiaoQiMen.liuNian(r.baixiao, liuYear)?.let { ln ->
                        Spacer(Modifier.height(4.dp))
                        XqInfoLine("流年${ln.ganZhi}", "${ln.mgNum}　${ln.palaces.joinToString(" ") { it.label }}")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        ResultActionBar(
            faceText = face,
            onSave = {
                db.insert(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    question, "xiaoqimen", "飞宫小奇门", face,
                    "${r.hourZhi}时 · 第${r.panIndex}盘")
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

@Composable
private fun XqPillar(gz: String, xunkong: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(gz, color = XQ_TEXT, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Text(xunkong, color = XQ_RED, fontSize = 10.sp)
    }
}

@Composable
private fun XqInfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 14.dp)) {
        Text(label, color = XQ_LABEL, fontSize = 15.sp, modifier = Modifier.width(52.dp))
        Text(value, color = XQ_TEXT, fontSize = 15.sp)
    }
}
