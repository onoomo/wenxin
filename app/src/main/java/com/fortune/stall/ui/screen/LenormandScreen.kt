package com.fortune.stall.ui.screen

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.FortuneEngine
import com.fortune.stall.engine.Lenormand
import com.fortune.stall.ui.components.Text
import com.fortune.stall.util.AiBridge
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

private val LNM_BG = Color(0xFFF7F2E9)
private val LNM_INK = Color(0xFF1F1D1A)
private val LNM_MUTED = Color(0xFF8B867E)
private val LNM_LINE = Color(0xFFE3DDD3)
private val LNM_RED = Color(0xFFC83838)
private val LNM_CARD_BORDER = Color(0xFF4A3A26)
private const val SHUFFLE_MS = 1800L

/**
 * 雷诺曼 —— 按易测盘 yicepan.com/leinuoman 复刻：
 * 选牌阵（2/3/5/9/大圆桌）→ 扇形洗牌 → 逐张点抽或自动抽牌 → 翻牌与 48 条牌面组合。
 * 牌背与 36 张牌面为原版压缩图，牌义与组合表内置离线，运行不联网。
 */
@Composable
fun LenormandScreen(
    db: FortuneDb,
    onBack: () -> Unit,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    var phase by remember { mutableStateOf("setup") } // setup / drawing / loading / result
    var spread by remember { mutableStateOf(Lenormand.Spread.THREE) }
    var deck by remember { mutableStateOf(Lenormand.CARDS) }
    var selected by remember { mutableStateOf<List<Lenormand.Card>>(emptyList()) }
    var shuffling by remember { mutableStateOf(false) }
    var shuffleTick by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var modeMenu by remember { mutableStateOf(false) }
    var dialogCard by remember { mutableStateOf<Lenormand.Card?>(null) }
    var faceText by remember { mutableStateOf("") }

    val combos = if (phase == "result") Lenormand.combinationsOf(selected) else emptyList()

    fun start() {
        phase = "drawing"
        selected = emptyList()
        deck = Lenormand.CARDS
        shuffleTick += 1
    }

    fun reset(keepSpread: Boolean) {
        phase = "setup"
        selected = emptyList()
        message = ""
        shuffling = false
        if (!keepSpread) modeMenu = false
    }

    fun pick(card: Lenormand.Card) {
        if (shuffling || phase != "drawing" || selected.size >= spread.count) return
        if (selected.any { it.id == card.id }) return
        selected = selected + card
        deck = deck.filterNot { it.id == card.id }
        if (selected.size >= spread.count) {
            phase = "loading"
            message = "正在翻牌"
        }
    }

    fun drawAll() {
        if (shuffling || phase != "drawing") return
        val need = spread.count - selected.size
        if (need <= 0) return
        selected = selected + deck.take(need)
        deck = deck.drop(need)
        phase = "loading"
        message = "正在翻牌"
    }

    // 洗牌状态机唯一权威：倒计时结束必定解除 shuffling，不依赖动画回调，避免卡在「正在洗牌…」
    LaunchedEffect(shuffleTick) {
        if (shuffleTick == 0) return@LaunchedEffect
        shuffling = true
        message = "正在洗牌…"
        deck = deck.shuffled()
        delay(SHUFFLE_MS)
        shuffling = false
        message = ""
    }

    LaunchedEffect(phase) {
        if (phase == "loading") {
            delay(260)
            faceText = Lenormand.renderFace(spread, selected, Lenormand.combinationsOf(selected))
            message = ""
            phase = "result"
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(LNM_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(if (embedded) 16.dp else 44.dp))
        Spacer(Modifier.height(20.dp))
        Text("雷 诺 曼", color = LNM_INK, fontSize = 30.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(width = 32.dp, height = 4.dp).clip(RoundedCornerShape(2.dp))
            .background(LNM_RED))

        when (phase) {
            "setup" -> {
                Spacer(Modifier.height(40.dp))
                Text("选择牌阵", color = LNM_INK, fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 6.dp))
                Box(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .border(1.dp, LNM_LINE, RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .clickable { modeMenu = !modeMenu }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(spread.title, color = LNM_INK, fontSize = 15.sp,
                                modifier = Modifier.weight(1f))
                            Text(if (modeMenu) "⌃" else "⌄", color = LNM_MUTED, fontSize = 16.sp)
                        }
                    }
                    if (modeMenu) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, LNM_LINE, RoundedCornerShape(8.dp))
                        ) {
                            Lenormand.Spread.entries.forEach { sp ->
                                Box(Modifier.fillMaxWidth()
                                    .clickable { spread = sp; modeMenu = false }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)) {
                                    Text(sp.title, color = if (sp == spread) LNM_RED else LNM_INK,
                                        fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1F1D1A)).clickable {
                            modeMenu = false
                            start()
                        }, contentAlignment = Alignment.Center
                ) {
                    Text("开始洗牌", color = Color.White, fontSize = 16.sp)
                }
                Spacer(Modifier.height(60.dp))
            }

            "drawing", "loading" -> {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom) {
                    Text(spread.title, color = LNM_INK, fontSize = 15.sp,
                        modifier = Modifier.weight(1f))
                    Text("更换牌阵", color = LNM_MUTED, fontSize = 14.sp,
                        modifier = Modifier.clickable { reset(false) })
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(LNM_LINE))
                Spacer(Modifier.height(6.dp))

                LnmFanDeck(
                    deck = deck,
                    shuffling = shuffling,
                    shuffleTick = shuffleTick,
                    onPick = { pick(it) }
                )

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    val auto = spread == Lenormand.Spread.FIVE ||
                        spread == Lenormand.Spread.NINE ||
                        spread == Lenormand.Spread.GRAND
                    if (auto && selected.size < spread.count) {
                        Box(
                            Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1F1D1A))
                                .clickable(enabled = !shuffling) { drawAll() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("自动抽牌", color = Color.White, fontSize = 17.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                    }
                    if (selected.isEmpty() && !shuffling) {
                        Box(
                            Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(4.dp))
                                .background(LNM_BG)
                                .border(1.5.dp, LNM_INK, RoundedCornerShape(4.dp))
                                .clickable { shuffleTick += 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("重新洗牌", color = LNM_INK, fontSize = 17.sp)
                        }
                    }
                }
                Text(message, color = LNM_MUTED, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                LnmBoard(selected, spread, revealed = false, compact = true, onClick = {})
                Spacer(Modifier.height(30.dp))
            }

            "result" -> {
                Spacer(Modifier.height(26.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LNM_LINE))
                Spacer(Modifier.height(14.dp))
                Text(spread.title, color = LNM_INK, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                LnmBoard(selected, spread, revealed = true, compact = false,
                    onClick = { dialogCard = it })

                if (combos.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LNM_LINE))
                    Spacer(Modifier.height(16.dp))
                    Text("牌面组合", color = LNM_INK, fontSize = 18.sp,
                        fontFamily = FontFamily.Serif, letterSpacing = 2.sp)
                    combos.forEach { c ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text("${c.first}＋${c.second}", color = LNM_RED,
                                fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(c.meaning, color = LNM_INK, fontSize = 14.sp,
                                modifier = Modifier.padding(top = 2.dp))
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LNM_LINE))
                    }
                }

                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF1F1D1A)).clickable {
                            reset(true)
                            start()
                        }, contentAlignment = Alignment.Center
                ) {
                    Text("重新起盘", color = Color.White, fontSize = 16.sp)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("复制牌面", "存入卦账", "问 AI").forEach { label ->
                        Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(6.dp))
                            .background(Color(0x09000000))
                            .border(1.dp, LNM_LINE, RoundedCornerShape(6.dp))
                            .clickable {
                                when (label) {
                                    "复制牌面" -> {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                            as android.content.ClipboardManager
                                        cm.setPrimaryClip(android.content.ClipData.newPlainText("雷诺曼牌面", faceText))
                                        Toast.makeText(context, "牌面已复制", Toast.LENGTH_SHORT).show()
                                    }
                                    "存入卦账" -> {
                                        val now = LocalDateTime.now()
                                        db.insert(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                                            "", "lenormand", spread.key, faceText,
                                            FortuneEngine.sealLine(now))
                                        Toast.makeText(context, "已存入卦账", Toast.LENGTH_SHORT).show()
                                    }
                                    else -> {
                                        val cb = AiBridge.askAi
                                        if (cb != null) cb(faceText)
                                        else Toast.makeText(context, "AI 通道未就绪", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }, contentAlignment = Alignment.Center) {
                            Text(label, color = LNM_INK, fontSize = 11.5.sp)
                        }
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    dialogCard?.let { card ->
        Box(Modifier.fillMaxSize().background(Color(0x88000000))
            .clickable { dialogCard = null }) {
            Column(
                Modifier.fillMaxWidth(0.9f).align(Alignment.Center)
                    .clip(RoundedCornerShape(10.dp)).background(LNM_BG)
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${card.number} ${card.name}", color = LNM_INK, fontSize = 18.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Text("×", color = LNM_MUTED, fontSize = 22.sp,
                        modifier = Modifier.clickable { dialogCard = null })
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, LNM_CARD_BORDER, RoundedCornerShape(6.dp))) {
                    LnmCardImage(card.id, Modifier.width(120.dp).height(170.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(card.polarity.ifEmpty { "中性" }, color = LNM_INK, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(card.text, color = LNM_INK, fontSize = 13.5.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun rememberLnmBitmap(id: String): androidx.compose.ui.graphics.ImageBitmap? {
    val ctx = LocalContext.current
    return remember(id, ctx) {
        try {
            BitmapFactory.decodeStream(ctx.assets.open("lnm/$id.webp"))?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
private fun LnmCardImage(id: String, modifier: Modifier) {
    val bmp = rememberLnmBitmap(id)
    if (bmp != null) {
        Image(bmp, null, modifier, contentScale = ContentScale.FillBounds)
    } else {
        Box(modifier.background(Color(0xFFEDE5D8)))
    }
}

/** 扇形牌堆：按原版 card-deck-ui.js 的扇形几何与洗牌关键帧绘制 */
@Composable
private fun LnmFanDeck(
    deck: List<Lenormand.Card>,
    shuffling: Boolean,
    shuffleTick: Int,
    onPick: (Lenormand.Card) -> Unit
) {
    val count = deck.size
    if (count <= 0) return
    val density = LocalDensity.current
    val anim = remember { Animatable(1f) }
    LaunchedEffect(shuffleTick) {
        if (shuffleTick == 0) return@LaunchedEffect
        anim.snapTo(0f)
        anim.animateTo(1f, tween(SHUFFLE_MS.toInt()))
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(196.dp)) {
        val cardW = 44.dp
        val cardH = 63.dp
        val fanW = minOf(maxWidth - 4.dp, 420.dp)
        val maxAngleDeg = 38f
        val maxAngle = Math.toRadians(maxAngleDeg.toDouble())
        val radius = (fanW - cardW) / (2 * sin(maxAngle).toFloat())
        val p = anim.value
        val (txFactor, rotFactor, dy) = when {
            p < 0.13f -> Triple(p / 0.13f, 1f - p / 0.13f, 0f)
            p < 0.27f -> Triple(1f - (p - 0.13f) / 0.14f, 0f, 0f)
            p < 0.43f -> Triple(0.5f + (p - 0.27f) / 0.16f * 0.5f, 0f, -2f)
            p < 0.60f -> Triple(1f - (p - 0.43f) / 0.17f * 0.5f, 0f, -1f)
            p < 0.76f -> Triple(1f, 0f, 0f)
            else -> Triple(1f - (p - 0.76f) / 0.24f, (p - 0.76f) / 0.24f, 0f)
        }
        val total = (count - 1).coerceAtLeast(1)
        val centerX = (fanW - cardW) / 2
        val back = rememberLnmBitmap("card-back")
        for (i in 0 until count) {
            val angle = (i.toFloat() / total - 0.5f) * 2 * maxAngleDeg
            val rad = Math.toRadians(angle.toDouble())
            val x = cardW / 2 + radius * (sin(rad).toFloat() + sin(maxAngle).toFloat())
            val y = 8.dp + radius * (1 - cos(rad).toFloat())
            val stackY = 12.dp - y
            val dx = (centerX - (x - cardW / 2)) * txFactor
            val dyCard = stackY * txFactor + dy.dp
            val rot = angle * rotFactor
            val hitW = if (i == count - 1) cardW else 28.dp
            val hitX = x - cardW / 2 + (cardW - hitW) / 2
            Box(
                Modifier.offset(x = x - cardW / 2, y = y)
                    .graphicsLayer(
                        rotationZ = rot,
                        transformOrigin = TransformOrigin(0.5f, 1f),
                        translationX = with(density) { dx.toPx() },
                        translationY = with(density) { dyCard.toPx() }
                    )
                    .size(cardW, cardH)
                    .border(0.5.dp, Color(0x334A3A26))
            ) {
                if (back != null) {
                    Image(back, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                }
            }
            if (!shuffling) {
                val card = deck[i]
                Box(
                    Modifier.offset(x = hitX, y = y)
                        .graphicsLayer(
                            rotationZ = angle,
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        )
                        .size(hitW, cardH)
                        .clickable { onPick(card) }
                )
            }
        }
    }
}

/** 按牌阵布局展示牌面：2 列 / 3 列 / 5 列 / 3×3 / 8 列（末行 4 张居中） */
@Composable
private fun LnmBoard(
    cards: List<Lenormand.Card>,
    spread: Lenormand.Spread,
    revealed: Boolean,
    compact: Boolean,
    onClick: (Lenormand.Card) -> Unit
) {
    val cardW: Dp = when {
        compact -> when (spread) {
            Lenormand.Spread.TWO -> 92.dp
            Lenormand.Spread.THREE -> 84.dp
            Lenormand.Spread.FIVE -> 44.dp
            Lenormand.Spread.NINE -> 48.dp
            Lenormand.Spread.GRAND -> 42.dp
        }
        else -> when (spread) {
            Lenormand.Spread.TWO -> 120.dp
            Lenormand.Spread.THREE -> 100.dp
            Lenormand.Spread.FIVE -> 64.dp
            Lenormand.Spread.NINE -> 94.dp
            Lenormand.Spread.GRAND -> 48.dp
        }
    }
    val cardH = cardW * 1612f / 1122f
    val cols = when (spread) {
        Lenormand.Spread.TWO -> 2
        Lenormand.Spread.THREE, Lenormand.Spread.NINE -> 3
        Lenormand.Spread.FIVE -> 5
        Lenormand.Spread.GRAND -> 8
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        cards.chunked(cols).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                row.forEach { card ->
                    Box(
                        Modifier.padding(horizontal = if (compact) 3.dp else 4.dp,
                            vertical = if (compact) 2.dp else 4.dp)
                            .width(cardW).height(cardH)
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onClick(card) }
                    ) {
                        LnmCardImage(if (revealed) card.id else "card-back", Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
