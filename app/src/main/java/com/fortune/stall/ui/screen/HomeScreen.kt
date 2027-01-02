package com.fortune.stall.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fortune.stall.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import com.fortune.stall.ui.components.Backdrop
import com.fortune.stall.ui.theme.AppColors
import com.fortune.stall.util.HomeTilesSettings

/** 问心处 · 摊面首页 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onOpenCast: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenJishiyuModule: (String) -> Unit
) {
    // 顶部安全留白：读取系统真实边衬区（状态栏高度 + 挖孔安全区，取较大值）。
    // 使用 IgnoringVisibility 变体，即使沉浸模式下状态栏被隐藏也能拿到其高度。
    // 不叠加任何额外呼吸空间，留白完全等于设备边衬区高度。
    val density = LocalDensity.current
    val topInset = with(density) {
        maxOf(
            WindowInsets.statusBarsIgnoringVisibility.getTop(this),
            WindowInsets.displayCutout.getTop(this)
        ).toDp()
    }
    // 底部安全区：导航栏高度 + 挖孔底部（沉浸隐藏也能取到）
    val bottomInset = with(density) {
        maxOf(
            WindowInsets.navigationBarsIgnoringVisibility.getBottom(this),
            WindowInsets.displayCutout.getBottom(this)
        ).toDp()
    }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        Backdrop(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp + bottomInset),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(topInset))
            Text(
                "自家夜市的算卦小摊 · 卦面即印章",
                color = AppColors.Muted, fontSize = 12.5.sp, letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(28.dp))

            // 编辑态提示条：拖动排序、点角标隐藏、完成、恢复默认
            if (HomeTilesSettings.editMode.value) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xE8262632), Color(0xF016161C))))
                        .border(BorderStroke(1.dp, AppColors.GoldLine), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("编 辑 术 法", color = AppColors.Lantern, fontSize = 13.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, letterSpacing = 2.sp)
                    Text("长按拖动可排序 · 点角标 × 隐藏 / ✓ 恢复显示", color = AppColors.Muted, fontSize = 11.sp,
                        modifier = Modifier.padding(top = 3.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(AppColors.Ember).clickable { HomeTilesSettings.reset() }
                            .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("恢复默认", color = Color.White, fontSize = 12.sp)
                        }
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(AppColors.Lantern).clickable { HomeTilesSettings.editMode.value = false }
                            .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("完 成", color = AppColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // 统一点击分流：小六壬走传承页，其余走术数模块入口
            fun openTile(key: String, label: String) {
                when {
                    key.isEmpty() -> Toast.makeText(
                        context, "「$label」排盘功能移植中，敬请期待", Toast.LENGTH_SHORT
                    ).show()
                    key == "xiaoliuren" -> onOpenCast(key)
                    else -> onOpenJishiyuModule(key)
                }
            }

            // 编辑态：由长按磁贴进入，或设置页「隐藏/排序术法」入口进入
            val editing by HomeTilesSettings.editMode
            // 编辑态显示全部术法（含隐藏项，角标点✓即可恢复显示）；非编辑态只显示可见项
            val allByKey = remember { HOME_TILES.associateBy { it.key } }
            val displayedTiles = remember(HomeTilesSettings.revision.value, HomeTilesSettings.editMode.value) {
                val keys = if (HomeTilesSettings.editMode.value) {
                    HomeTilesSettings.order.value
                } else {
                    HomeTilesSettings.visibleKeys()
                }
                keys.mapNotNull { allByKey[it] }
            }

            IconGridEditable(
                tiles = displayedTiles,
                editing = editing,
                openTile = { key, label -> openTile(key, label) }
            )
            Spacer(Modifier.height(20.dp))
        }

        // 右上角齿轮按钮：裸图标，无圆圈无底色（存档入口已移入设置页）
        // 放在 Column 之后绘制在上层，避免滚动容器拦截点击
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = topInset)
                .size(40.dp)
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center
        ) {
            Text("\u2699\uFE0E", color = AppColors.Paper, fontSize = 22.sp)
        }
    }
}

/** 图标模式条目：名称 + 目标 key（空=暂无模块）+ 图标类型 */
private data class IconTile1(val label: String, val key: String, val glyph: Glyph)

/** 单个图标磁贴：全透明底 + 白色线性图标 + 浅色名称（融入深空背景） */
@Composable
private fun IconTileNew(item: IconTile1, onClick: () -> Unit) {
    // 名称单行显示：按字数自适应字号，避免窄格把名字折成两行
    val labelSize = when {
        item.label.length >= 5 -> 10.sp
        item.label.length == 4 -> 11.sp
        else -> 12.sp
    }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                .background(Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            val glyphChar = when (item.glyph) {
                Glyph.WUXING -> "行"
                Glyph.XIAOLIUREN -> "六"
                Glyph.QIDU -> "戚"
                Glyph.JINKOU -> "金"
                Glyph.XIAOQIMEN -> "奇"
                Glyph.GUIZANGYI -> "归"
                else -> null
            }
            if (glyphChar != null) {
                val charSize = (maxWidth.value * 0.50f).sp
                Text(
                    glyphChar,
                    color = Color.White,
                    fontSize = charSize,
                    fontWeight = FontWeight.Bold,
                    lineHeight = charSize
                )
            } else {
                Image(
                    painter = painterResource(id = glyphRes(item.glyph)),
                    contentDescription = item.label,
                    modifier = Modifier.fillMaxSize(0.66f),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Text(item.label, color = AppColors.Paper, fontSize = labelSize,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            maxLines = 1, softWrap = false,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }
}

/**
 * 4 列可编辑术法网格。
 * 常态：点击打开术法；长按进入编辑态。
 * 编辑态：拖动磁贴到目标位置松手即重排；点右上角 × 隐藏该术法。
 */
@Composable
private fun IconGridEditable(
    tiles: List<HomeTile>,
    editing: Boolean,
    openTile: (String, String) -> Unit
) {
    // 每个格子在父容器内的边界（按当前显示顺序索引 -> Rect），用于拖拽落点命中
    val rects = remember { mutableMapOf<Int, Rect>() }
    // 当前正在拖动的显示索引与位移
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    // 落点高亮
    var hoverIndex by remember { mutableStateOf<Int?>(null) }

    // 编辑态开关变化时清理拖拽态
    LaunchedEffect(editing) {
        if (!editing) { draggingIndex = null; dragOffset = Offset.Zero; hoverIndex = null }
    }

    var idx = 0
    while (idx < tiles.size) {
        val row = mutableListOf<Pair<Int, HomeTile>>()
        repeat(4) { if (idx < tiles.size) { row.add(idx to tiles[idx]); idx++ } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { slot ->
                Box(Modifier.weight(1f)) {
                    if (slot < row.size) {
                        val (displayIndex, item) = row[slot]
                        val isDragging = draggingIndex == displayIndex
                        val isHover = hoverIndex == displayIndex && !isDragging
                        val hidden = HomeTilesSettings.isHidden(item.key)
                        val tileModifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { c ->
                                val p = c.positionInRoot()
                                rects[displayIndex] = Rect(
                                    p.x, p.y,
                                    p.x + c.size.width, p.y + c.size.height
                                )
                            }
                            .graphicsLayer {
                                if (isDragging) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    scaleX = 1.06f
                                    scaleY = 1.06f
                                    shadowElevation = 12f
                                }
                            }
                        Box(
                            modifier = tileModifier
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = if (isDragging || isHover) 2.dp else 0.dp,
                                    color = if (isDragging || isHover) AppColors.Lantern else Color.Transparent,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .graphicsLayer { alpha = if (hidden && editing) 0.45f else 1f }
                                .combinedClickable(
                                    onClick = { if (!editing) openTile(item.key, item.label) },
                                    onLongClick = {
                                        if (!editing) HomeTilesSettings.editMode.value = true
                                    }
                                )
                                .then(
                                    if (editing) Modifier.pointerInput(displayIndex) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingIndex = displayIndex
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                                // 命中检测：拖动方块中心落在哪个显示索引
                                                val center = Offset(
                                                    rects[displayIndex]?.center?.x?.plus(dragOffset.x) ?: 0f,
                                                    rects[displayIndex]?.center?.y?.plus(dragOffset.y) ?: 0f
                                                )
                                                hoverIndex = rects.entries.firstOrNull { (i, r) ->
                                                    i != displayIndex && r.contains(center)
                                                }?.key
                                            },
                                            onDragEnd = {
                                                val target = hoverIndex
                                                if (target != null && draggingIndex != null) {
                                                    val fromKey = tiles[draggingIndex!!].key
                                                    val toKey = tiles[target].key
                                                    val from = HomeTilesSettings.order.value.indexOf(fromKey)
                                                    val to = HomeTilesSettings.order.value.indexOf(toKey)
                                                    HomeTilesSettings.move(from, to)
                                                }
                                                draggingIndex = null
                                                dragOffset = Offset.Zero
                                                hoverIndex = null
                                            },
                                            onDragCancel = {
                                                draggingIndex = null
                                                dragOffset = Offset.Zero
                                                hoverIndex = null
                                            }
                                        )
                                    } else Modifier
                                )
                        ) {
                            IconTileNew(IconTile1(item.label, item.key, item.glyph)) {
                                if (!editing) openTile(item.key, item.label)
                            }
                            if (editing) {
                                // 隐藏角标：点一下隐藏/恢复
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (hidden) AppColors.Lantern else AppColors.Ember)
                                        .clickable { HomeTilesSettings.toggleHidden(item.key) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (hidden) "✓" else "×",
                                        color = if (hidden) AppColors.Ink else Color.White,
                                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
