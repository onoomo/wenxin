package com.fortune.stall.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.fortune.stall.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.engine.FortuneEngine
import com.fortune.stall.ui.theme.AppColors

/** 结果卡片：印章落款 + 卦面全文折叠 + 复制 */
@Composable
fun ResultCard(output: FortuneEngine.CastOutput, onReset: () -> Unit) {
    val context = LocalContext.current
    var expanded = remember { mutableStateOf(false) }
    val firstLine = output.face.lines().firstOrNull()?.trim() ?: ""
    val warn = Regex("⚠[^\\n]*").find(output.face)?.value
    val xlrCells = remember(output) {
        if (output.method == FortuneEngine.Method.XIAOLIUREN) parseXlrCells(output.extras["xlrGongs"]) else null
    }
    var pickedCell by remember { mutableStateOf<XlrCell?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xCC1E1C1A), Color(0xDD161514))))
    ) {
        Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)) {
            Text(firstLine, color = AppColors.Lantern, fontSize = 12.5.sp, lineHeight = 20.sp)
        }
        // 小六壬：jishiyu 风格三宫格（白底黑线，点宫弹术语）
        if (xlrCells != null && xlrCells.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                XlrGrid(xlrCells) { pickedCell = it }
            }
        }
        if (warn != null) {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp)).background(Color(0x33C96442)).padding(8.dp)
            ) { Text(warn, color = AppColors.Ember, fontSize = 12.sp) }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded.value = !expanded.value }
                .animateContentSize()
        ) {
            Text("卦 面 全 文", color = AppColors.Muted, fontSize = 10.5.sp, letterSpacing = 4.sp)
            Text(
                output.face, color = AppColors.Paper, fontSize = 12.5.sp, lineHeight = 22.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = if (expanded.value) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text("点开 / 收起", color = AppColors.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ActionButton("复制卦面 · 拿去给 AI 断", gold = true, modifier = Modifier.weight(1.2f)) {
                copyText(context, output.face)
                Toast.makeText(context, "卦面已复制——拿去给你的 AI 断吧", Toast.LENGTH_SHORT).show()
            }
            ActionButton("再问一事", gold = false, modifier = Modifier.weight(0.8f), onClick = onReset)
        }
        Box(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0x66D9A441), Color(0x44C96442))))
                .clickable {
                    val cb = com.fortune.stall.util.AiBridge.askAi
                    if (cb != null) cb(output.face)
                    else Toast.makeText(context, "AI 通道未就绪", Toast.LENGTH_SHORT).show()
                }.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("✦ 问 AI 解读卦面", color = AppColors.Paper, fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
    pickedCell?.let { XlrExplainDialog(it) { pickedCell = null } }
}

/** 点宫弹出的术语解释（jishiyu 口径） */
@Composable
private fun XlrExplainDialog(cell: XlrCell, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF242019), Color(0xFF16150F))))
                .border(1.dp, AppColors.GoldLine, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text("${cell.position}宫 · ${cell.gong}", color = AppColors.Lantern, fontSize = 17.sp,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            val rows = listOf(
                "吉凶" to cell.jixiong, "五行" to cell.wuxing, "六神" to cell.shen,
                "五星" to cell.xing, "地支" to "${cell.zhi}(${cell.zhiWx})", "六亲" to cell.liuqin
            )
            rows.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(k, color = AppColors.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(v, color = AppColors.Paper, fontSize = 13.sp, modifier = Modifier.weight(2f))
                }
            }
        }
    }
}

@Composable
private fun ActionButton(text: String, gold: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(10.dp))
            .background(if (gold) Color(0x1AD9A441) else Color(0x10FFFFFF))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (gold) AppColors.Lantern else AppColors.Paper, fontSize = 11.5.sp, textAlign = TextAlign.Center)
    }
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("卦面", text))
}
