package com.fortune.stall.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.ui.components.Text
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.FortuneEngine
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.theme.AppColors

/**
 * 牌卡占卜合并页：一页内切换「塔罗牌」与「雷诺曼」两套牌系。
 * 塔罗复用 CastScreen(methodKey = "tarot")，雷诺曼复用 LenormandScreen，
 * 两者均以 embedded = true 嵌入，保留各自完整的起卦/抽牌/落账逻辑。
 */
@Composable
fun CardsScreen(
    db: FortuneDb,
    onBack: () -> Unit,
    onTarotResult: (FortuneEngine.CastOutput) -> Unit
) {
    var selected by remember { mutableStateOf("tarot") }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0E0D0B), Color(0xFF16120C)))
        )
    ) {
        Backdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(44.dp))
            // 顶部返回
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0x0AFFFFFF)).clickable { onBack() },
                    contentAlignment = Alignment.Center) {
                    Text("‹", color = AppColors.Paper, fontSize = 24.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text("牌 卡 占 卜", color = AppColors.Lantern, fontSize = 15.sp,
                    fontFamily = FontFamily.Serif, letterSpacing = 2.sp,
                    modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text("牌 卡 之 镜", color = AppColors.Paper, fontSize = 24.sp,
                fontFamily = FontFamily.Serif, letterSpacing = 4.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("塔罗照心象 · 雷诺曼看脉络", color = AppColors.Muted, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))

            // 牌系切换：塔罗牌 / 雷诺曼
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                listOf("tarot" to "塔罗牌 · 78 张", "lenormand" to "雷诺曼 · 36 张").forEach { (key, label) ->
                    val sel = key == selected
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0x17D9A441) else Color(0x0AFFFFFF))
                        .then(if (sel) Modifier.border(1.dp, AppColors.GoldLine, RoundedCornerShape(10.dp)) else Modifier)
                        .clickable { selected = key }
                        .padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (sel) AppColors.Paper else AppColors.Muted,
                            fontSize = 12.5.sp, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // 对应牌系的完整起卦流程
            Box(Modifier.weight(1f)) {
                if (selected == "tarot") {
                    CastScreen(
                        methodKey = "tarot",
                        db = db,
                        onBack = onBack,
                        onResult = onTarotResult,
                        embedded = true
                    )
                } else {
                    LenormandScreen(
                        db = db,
                        onBack = onBack,
                        embedded = true
                    )
                }
            }
        }
    }
}
