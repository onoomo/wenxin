package com.fortune.stall.ui.screen

import android.content.Intent
import android.net.Uri as AndroidUri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fortune.stall.ui.components.OutlinedTextField
import com.fortune.stall.ui.components.OutlinedTextFieldDefaults
import com.fortune.stall.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.FortuneEngine
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.theme.AppColors
import com.fortune.stall.util.LunarCalendar
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

data class Mode(val id: String, val label: String, val rec: Boolean = false, val tip: String = "", val ritual: String? = null, val btn: String? = null)
data class MethodDef(val key: String, val title: String, val note: String, val modes: List<Mode>, val gender: Boolean = false)

private val METHODS = listOf(
    MethodDef("xiaoliuren", "小六壬 · 快卦", "三宫掐指，急事小事立断", listOf(
        Mode("time", "按时起卦", true, "以此刻时辰掐算——问事当下，卦在当下。"),
        Mode("lunar", "农历起卦", false, "按农历月日加时辰掐宫。"),
        Mode("numbers", "报数起卦", false, "你随口报三个数。数由你出，卦由摊上落印。"),
        Mode("dice", "掷骰起卦", false, "三枚骰子在摊上摇——落地即锁，一事一卦。", ritual = "dice", btn = "掷 骰 子")
    ), gender = true)
)

@Composable
fun FieldLabel(text: String) {
    Text(text, color = AppColors.Muted, fontSize = 11.5.sp, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 6.dp))
}
