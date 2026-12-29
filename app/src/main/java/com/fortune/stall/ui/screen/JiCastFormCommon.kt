package com.fortune.stall.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.LocalDateTime

/** 原版弹窗表单配色（ji.js.cn） */
internal object JiForm {
    val RED = Color(0xFFC0392B)
    val RED_DARK = Color(0xFFA93226)
    val WHITE = Color(0xFFFFFFFF)
    val TEXT = Color(0xFF333333)
    val SUB = Color(0xFF888888)
    val LINE = Color(0xFFE6E6E6)
    val INPUT_BG = Color(0xFFFAFAFA)
    val SELECT_BG = Color(0xFFF5F5F5)
}

@Composable
internal fun JiSwitch(
    checked: Boolean, onChecked: (Boolean) -> Unit, label: String,
    accent: Color = JiForm.RED, trackOff: Color = JiForm.LINE, labelColor: Color = JiForm.SUB
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(38.dp).height(22.dp).clip(RoundedCornerShape(11.dp))
            .background(if (checked) accent else trackOff)
            .clickable { onChecked(!checked) }.padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(50)).background(Color.White))
        }
        Spacer(Modifier.width(5.dp))
        Text(label, color = labelColor, fontSize = 12.sp)
    }
}

@Composable
internal fun JiSeg(options: List<String>, selected: Int, onSelect: (Int) -> Unit) =
    JiSegThemed(options, selected, onSelect, JiForm.RED, JiForm.SELECT_BG, JiForm.LINE, JiForm.TEXT)

@Composable
internal fun JiSegThemed(
    options: List<String>, selected: Int, onSelect: (Int) -> Unit,
    accent: Color, unselectedBg: Color, border: Color, textColor: Color
) {
    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(unselectedBg).border(1.dp, border, RoundedCornerShape(16.dp))) {
        options.forEachIndexed { i, t ->
            val sel = i == selected
            Box(Modifier.clip(RoundedCornerShape(16.dp))
                .background(if (sel) accent else Color.Transparent)
                .clickable { onSelect(i) }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(t, color = if (sel) Color.White else textColor, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun JiRadioLine(
    label: String, selected: Int, options: List<String>, onSelect: (Int) -> Unit
) = JiRadioLineThemed(label, selected, options, onSelect, JiForm.RED, JiForm.TEXT)

@Composable
internal fun JiRadioLineThemed(
    label: String, selected: Int, options: List<String>, onSelect: (Int) -> Unit,
    accent: Color, textColor: Color
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = textColor, fontSize = 14.sp, modifier = Modifier.width(72.dp))
        options.forEachIndexed { i, t ->
            val sel = i == selected
            Row(Modifier.clickable { onSelect(i) }.padding(end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                JiRadioDot(sel, accent = accent, border = JiForm.LINE)
                Spacer(Modifier.width(5.dp))
                Text(t, color = if (sel) accent else textColor, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun JiRadioDot(selected: Boolean, accent: Color = JiForm.RED, border: Color = JiForm.LINE) {
    Box(Modifier.size(16.dp).clip(RoundedCornerShape(50))
        .border(1.dp, if (selected) accent else border, RoundedCornerShape(50))
        .padding(3.dp), contentAlignment = Alignment.Center) {
        if (selected) Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(accent))
    }
}

/** 白底弹窗骨架（供非命盘类模块复用）：红色顶栏标题 + 白底内容 + 红色按钮 */
@Composable
fun JiDialogShell(
    title: String,
    onBack: () -> Unit,
    onCast: () -> Unit,
    buttonText: String = "排 盘",
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        // 弹窗上方黑色区域改为透明背景，点击即退出
        Box(Modifier.fillMaxSize().background(Color.Transparent).clickable { onBack() })
        // 起卦页居中显示（不再贴底）：卡片上下左右留白，四角圆角
        Box(Modifier.align(Alignment.Center).fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(JiForm.WHITE)
            .padding(horizontal = 18.dp, vertical = 14.dp)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = JiForm.TEXT, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Box(Modifier.size(30.dp).clickable { onBack() }, contentAlignment = Alignment.Center) {
                        Text("×", color = JiForm.SUB, fontSize = 24.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                content()
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(24.dp))
                    .background(JiForm.RED).clickable(onClick = onCast), contentAlignment = Alignment.Center) {
                    Text(buttonText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ============ 白底表单通用辅助组件（供各术数模块复用） ============

@Composable
internal fun JiRow(label: String, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JiForm.TEXT, fontSize = 13.sp, modifier = Modifier.width(76.dp))
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
internal fun JiInput(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false
) {
    Box(modifier.clip(RoundedCornerShape(6.dp)).background(JiForm.INPUT_BG)
        .border(1.dp, JiForm.LINE, RoundedCornerShape(6.dp))
        .padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.CenterStart) {
        BasicTextField(value = value, onValueChange = onValue, singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = JiForm.TEXT,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner -> if (value.isEmpty()) Text(placeholder, color = JiForm.SUB, fontSize = 12.sp) else inner() })
    }
}

@Composable
internal fun JiDateInput(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(6.dp)).background(JiForm.INPUT_BG)
        .border(1.dp, JiForm.LINE, RoundedCornerShape(6.dp))
        .padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = JiForm.TEXT, fontSize = 13.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f).clickable(onClick = onClick))
        Text("▼", color = JiForm.SUB, fontSize = 11.sp, modifier = Modifier.clickable(onClick = onClick))
    }
}

@Composable
internal fun JiChipLine(label: String, items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = JiForm.TEXT, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { i, t ->
                val sel = i == selected
                Box(Modifier.clip(RoundedCornerShape(6.dp))
                    .background(if (sel) JiForm.RED else JiForm.SELECT_BG)
                    .border(1.dp, if (sel) JiForm.RED else JiForm.LINE, RoundedCornerShape(6.dp))
                    .clickable { onSelect(i) }.padding(horizontal = 11.dp, vertical = 7.dp)) {
                    Text(t, color = if (sel) Color.White else JiForm.TEXT, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * 白底原版风格「选择日期时间」弹窗：年/月/日/时/分 五行。
 * 每行两侧 −/+ 步进，点击中间数字可键盘直接输入。
 */
@Composable
internal fun JiDateTimeDialog(
    initial: LocalDateTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalDateTime) -> Unit
) {
    var y by remember { mutableStateOf(initial.year) }
    var m by remember { mutableStateOf(initial.monthValue) }
    var d by remember { mutableStateOf(initial.dayOfMonth) }
    var h by remember { mutableStateOf(initial.hour) }
    var mi by remember { mutableStateOf(initial.minute) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(14.dp))
                .background(JiForm.WHITE)
                .border(1.dp, JiForm.LINE, RoundedCornerShape(14.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("选择日期时间", color = JiForm.RED, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("点击数字直接选择，或用 − / + 调整", color = JiForm.SUB, fontSize = 10.sp)
            Spacer(Modifier.height(10.dp))
            JiStepper("年", y, 1800, 2199) { y = it }
            JiStepper("月", m, 1, 12) { m = it }
            JiStepper("日", d, 1, 31) { d = it }
            JiStepper("时", h, 0, 23) { h = it }
            JiStepper("分", mi, 0, 59) { mi = it }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(JiForm.SELECT_BG)
                    .clickable(onClick = onDismiss).padding(horizontal = 26.dp, vertical = 10.dp)) {
                    Text("取消", color = JiForm.SUB, fontSize = 14.sp)
                }
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(JiForm.RED).clickable {
                    val dim = java.time.YearMonth.of(y, m).lengthOfMonth()
                    onConfirm(LocalDateTime.of(y, m, kotlin.math.min(d, dim), h, mi))
                }.padding(horizontal = 26.dp, vertical = 10.dp)) {
                    Text("确定", color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

/** 白底单行步进器：− [数字] +，点击中间数字弹出滚轮选择（单击即生效，无需键盘）。 */
@Composable
private fun JiStepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JiForm.TEXT, fontSize = 15.sp, modifier = Modifier.width(38.dp))
        Box(Modifier.clip(RoundedCornerShape(50)).background(JiForm.SELECT_BG)
            .clickable { onChange(maxOf(min, value - 1)) }.padding(12.dp)) {
            Text("−", color = JiForm.RED, fontSize = 18.sp)
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.width(72.dp).height(38.dp).clip(RoundedCornerShape(8.dp))
            .background(JiForm.INPUT_BG).border(1.dp, JiForm.LINE, RoundedCornerShape(8.dp))
            .clickable { showPicker = true }, contentAlignment = Alignment.Center) {
            Text("%02d".format(value), color = JiForm.TEXT, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.clip(RoundedCornerShape(50)).background(JiForm.SELECT_BG)
            .clickable { onChange(minOf(max, value + 1)) }.padding(12.dp)) {
            Text("＋", color = JiForm.RED, fontSize = 18.sp)
        }
    }
    if (showPicker) {
        JiWheelPicker(label, value, min, max, onPick = { onChange(it) }, onDismiss = { showPicker = false })
    }
}

/** 白底数字网格选择器：一次铺开全部取值（时 00–23 / 分 00–59），点数字即选中。 */
@Composable
private fun JiWheelPicker(
    label: String, value: Int, min: Int, max: Int,
    onPick: (Int) -> Unit, onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(14.dp)).background(JiForm.WHITE)
                .border(1.dp, JiForm.LINE, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("选择$label（${"%02d".format(min)}–${"%02d".format(max)}）",
                color = JiForm.RED, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            FlowRow(maxItemsInEachRow = 6,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (n in min..max) {
                    val sel = n == value
                    Box(Modifier.width(44.dp).height(36.dp).clip(RoundedCornerShape(6.dp))
                        .background(if (sel) JiForm.RED else JiForm.INPUT_BG)
                        .border(1.dp, if (sel) JiForm.RED else JiForm.LINE, RoundedCornerShape(6.dp))
                        .clickable { onPick(n); onDismiss() }, contentAlignment = Alignment.Center) {
                        Text("%02d".format(n),
                            color = if (sel) Color.White else JiForm.TEXT,
                            fontSize = 14.sp, fontFamily = FontFamily.Monospace,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(JiForm.SELECT_BG)
                .clickable(onClick = onDismiss).padding(horizontal = 30.dp, vertical = 8.dp)) {
                Text("取消", color = JiForm.SUB, fontSize = 14.sp)
            }
        }
    }
}
