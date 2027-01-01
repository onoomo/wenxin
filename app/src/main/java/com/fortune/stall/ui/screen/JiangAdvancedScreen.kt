package com.fortune.stall.ui.screen

import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.text.TextWatcher
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.fortune.stall.data.FortuneDb
import com.fortune.stall.engine.xinliuren.XinLiuRen
import com.fortune.stall.util.SolarTerm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 新小六壬（原「江氏小六壬(高级)」）—— 两段式：
 *  1）起课界面（按图1）：输入心念之数（1-999，留空用当前日期）、十二时辰地支方位盘、高级模式开关、开始起课；
 *  2）结果界面（按原版视频 1:1 复刻）：描边头部卡（阳历/节气/阴历/报数 + 四柱/旬空/藏干）+ 圆角描边六宫表格
 *     + 八色块与红心 + 四柱摘要/时间/十二支滚轮 + 紫色胶囊按钮（保存到存档 / 重新起课）。
 *     - 顶栏「切换」在普通盘 / 高级盘之间切换；
 *     - 初始未选中宫位，仅固定显示红「对」（对宫）/ 红「身」（身宫）；点击宫位后该宫浅绿高亮并显示红「自身」，
 *       其余宫位红字六亲按选中宫地支五行重算；
 *     - 底部十二支滚轮默认取日支六冲（日破），拨动时作为月令重算六宫旺衰（十二长生为盘面固定值）。
 *
 * 排盘引擎沿用移植的 XinLiuRen（新小六壬 8.1.6.5 复刻），界面为原生 View 实现。
 */
@Composable
fun JiangAdvancedScreen(db: FortuneDb, onBack: () -> Unit) {
    var cast by remember { mutableStateOf<JiangAdvCast?>(null) }
    var nonce by remember { mutableStateOf(0) }
    var savedBranch by remember { mutableStateOf("") }
    var savedNumber by remember { mutableStateOf("") }
    var savedAdvanced by remember { mutableStateOf(true) }

    BackHandler(enabled = cast != null) { cast = null }

    Box(Modifier.fillMaxSize().background(ComposeColor(0xFFF7F4FB))) {
        val c = cast
        if (c == null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    JiangAdvCastView(
                        context = ctx,
                        initialBranch = savedBranch,
                        initialNumber = savedNumber,
                        initialAdvanced = savedAdvanced,
                        onExit = onBack
                    ) { r ->
                        savedBranch = r.branch
                        savedNumber = r.inputNumber
                        savedAdvanced = r.advanced
                        nonce += 1
                        cast = r
                    }
                }
            )
        } else {
            key(c, nonce) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx -> JiangAdvResultView(ctx, db, c) { cast = null } }
                )
            }
        }
    }
}

/** 一次起课的完整快照 */
private data class JiangAdvCast(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val branch: String,
    val inputNumber: String,
    val advanced: Boolean,
    val chart: XinLiuRen.Chart
)

// ------------------------------ 通用工具 ------------------------------

private val C_BG = 0xFFF7F4FB.toInt()
private val C_TEXT = 0xFF1D1B20.toInt()
private val C_SUB = 0xFF5F5B66.toInt()
private val C_HINT = 0xFF8F8A96.toInt()
private val C_PURPLE = 0xFF5B2CC6.toInt()
private val C_GREEN = 0xFF43A047.toInt()
private val C_RED = 0xFFD32F2F.toInt()

private const val ICON_MENU = 0
private const val ICON_BACK = 1
private const val ICON_CLOCK = 2
private const val ICON_GEAR = 3
private const val ICON_PENCIL = 4
private const val ICON_GRID = 5
private const val ICON_REFRESH = 6

private fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
private fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

private fun roundedBg(color: Int, radiusDp: Int, strokeColor: Int? = null, strokePx: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusDp * 1f
        setColor(color)
        if (strokeColor != null && strokePx > 0) setStroke(strokePx, strokeColor)
    }

private fun Context.newText(text: CharSequence, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
    TextView(this).apply {
        this.text = text
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        includeFontPadding = false
    }

private fun LinearLayout.lp(
    w: Int = LinearLayout.LayoutParams.WRAP_CONTENT,
    h: Int = LinearLayout.LayoutParams.WRAP_CONTENT,
    weight: Float = 0f,
    start: Int = 0,
    top: Int = 0,
    bottom: Int = 0
): LinearLayout.LayoutParams = LinearLayout.LayoutParams(w, h).apply {
    this.weight = weight
    marginStart = start
    topMargin = top
    bottomMargin = bottom
}

/** 自绘小图标，避免依赖系统图标字体 */
private class GlyphView(context: Context, private val kind: Int, tint: Int, sizeDp: Int = 44) : View(context) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeWidth = 2f * d
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        layoutParams = LinearLayout.LayoutParams((sizeDp * d).toInt(), (sizeDp * d).toInt())
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        when (kind) {
            ICON_MENU -> {
                val half = 9f * d
                for (i in -1..1) {
                    val y = cy + i * 6f * d
                    canvas.drawLine(cx - half, y, cx + half, y, paint)
                }
            }
            ICON_BACK -> {
                val left = cx - 8f * d
                val right = cx + 8f * d
                canvas.drawLine(right, cy, left, cy, paint)
                canvas.drawLine(left, cy, left + 6f * d, cy - 6f * d, paint)
                canvas.drawLine(left, cy, left + 6f * d, cy + 6f * d, paint)
            }
            ICON_CLOCK -> {
                canvas.drawCircle(cx, cy, 9f * d, paint)
                canvas.drawLine(cx, cy, cx, cy - 5f * d, paint)
                canvas.drawLine(cx, cy, cx + 4f * d, cy + 3f * d, paint)
            }
            ICON_GEAR -> {
                canvas.drawCircle(cx, cy, 6.5f * d, paint)
                canvas.drawCircle(cx, cy, 2.2f * d, paint)
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4.0
                    val sx = cx + (7.5f * d * cos(a)).toFloat()
                    val sy = cy + (7.5f * d * sin(a)).toFloat()
                    val ex = cx + (10.5f * d * cos(a)).toFloat()
                    val ey = cy + (10.5f * d * sin(a)).toFloat()
                    canvas.drawLine(sx, sy, ex, ey, paint)
                }
            }
            ICON_GRID -> {
                paint.style = Paint.Style.FILL
                val s2 = 6.5f * d
                val gap = 2.6f * d
                for (i in 0..1) for (j in 0..1) {
                    val x0 = cx - s2 - gap / 2 + i * (s2 + gap)
                    val y0 = cy - s2 - gap / 2 + j * (s2 + gap)
                    canvas.drawRect(x0, y0, x0 + s2, y0 + s2, paint)
                }
                paint.style = Paint.Style.STROKE
            }
            ICON_REFRESH -> {
                val r = 8f * d
                canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -120f, 285f, false, paint)
                val ang = Math.toRadians(172.0)
                val ax = cx + (r * Math.cos(ang)).toFloat()
                val ay = cy + (r * Math.sin(ang)).toFloat()
                canvas.drawLine(ax, ay, ax - 5f * d, ay - 2f * d, paint)
                canvas.drawLine(ax, ay, ax - 4.5f * d, ay + 4f * d, paint)
            }
            ICON_PENCIL -> {
                canvas.save()
                canvas.rotate(-45f, cx, cy)
                val hl = 8f * d
                val hw = 2.6f * d
                canvas.drawLine(cx - hl, cy - hw, cx + 4f * d, cy - hw, paint)
                canvas.drawLine(cx - hl, cy + hw, cx + 4f * d, cy + hw, paint)
                canvas.drawLine(cx - hl, cy - hw, cx - hl - 3.2f * d, cy, paint)
                canvas.drawLine(cx - hl, cy + hw, cx - hl - 3.2f * d, cy, paint)
                canvas.drawLine(cx + 4f * d, cy - hw, cx + 4f * d, cy + hw, paint)
                canvas.restore()
            }
        }
    }
}

private fun makeSwitch(ctx: Context): Switch = Switch(ctx).apply {
    showText = false
    thumbTintList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(0xFF6750A4.toInt(), 0xFF8F8A96.toInt())
    )
    trackTintList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(0xFFE8DEF8.toInt(), 0xFFE0DDE4.toInt())
    )
}

private fun Calendar.branchOfHour(): String =
    XinLiuRen.DIZHI[((get(Calendar.HOUR_OF_DAY) + 1) / 2) % 12]

/** 一次性把系统栏 / 输入法内边距应用到原生视图：attach 时立即取根窗口 insets，避免顶栏首帧后跳动 */
private fun View.applyInsetsOnce(applier: (WindowInsetsCompat) -> Unit) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
        applier(insets)
        insets
    }
    val cached = ViewCompat.getRootWindowInsets(this)
    if (cached != null) applier(cached)
    ViewCompat.requestApplyInsets(this)
}

private fun View.reapplyInsetsOnAttach(applier: (WindowInsetsCompat) -> Unit) {
    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            ViewCompat.getRootWindowInsets(v)?.let(applier)
            ViewCompat.requestApplyInsets(v)
        }

        override fun onViewDetachedFromWindow(v: View) {}
    })
}

// ------------------------------ 起课界面（图1） ------------------------------

private class JiangAdvCastView(
    context: Context,
    initialBranch: String,
    private val initialNumber: String,
    private val initialAdvanced: Boolean,
    private val onExit: () -> Unit,
    private val onCast: (JiangAdvCast) -> Unit
) : FrameLayout(context) {

    private var selectedBranch: String = initialBranch.ifEmpty { Calendar.getInstance().branchOfHour() }
    private fun dp(v: Int): Int = context.dp(v)
    private fun newText(text: CharSequence, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
        context.newText(text, sizeSp, color, bold)
    private val cellViews = HashMap<String, FrameLayout>()
    private lateinit var etNumber: EditText
    private lateinit var swAdvanced: Switch
    private lateinit var content: LinearLayout
    private var insetApplier: ((WindowInsetsCompat) -> Unit)? = null

    // ---------- 日历选择模式（原版：点时钟符号切换为日历） ----------
    private lateinit var normalBox: LinearLayout
    private lateinit var calBox: LinearLayout
    private lateinit var btnClockView: View
    private lateinit var btnGridView: View
    private lateinit var etCalNumber: EditText
    private lateinit var tvMonthTitle: TextView
    private lateinit var calGridHost: LinearLayout
    private lateinit var tvPreview: TextView
    private lateinit var wheelYear: NumberWheelView
    private lateinit var wheelMonth: NumberWheelView
    private lateinit var wheelDay: NumberWheelView
    private lateinit var wheelHour: NumberWheelView
    private lateinit var wheelMin: NumberWheelView
    private var calendarMode = false
    private var calYear = 0
    private var calMonth = 0
    private var calDay = 0
    private var calHour = 0
    private var calMinute = 0

    init {
        setBackgroundColor(C_BG)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(C_BG)
        }
        addView(root, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        // 顶栏：返回三横 + 标题 + 设置（固定不随内容滚动）
        val appbar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        val btnMenu = GlyphView(context, ICON_MENU, C_TEXT)
        btnMenu.setOnClickListener { onExit() }
        appbar.addView(btnMenu)
        appbar.addView(
            newText("江氏小六壬起课", 22f, C_TEXT).apply { gravity = Gravity.CENTER_VERTICAL },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
        )
        val btnGear = GlyphView(context, ICON_GEAR, C_TEXT)
        btnGear.setOnClickListener { showInfo() }
        appbar.addView(btnGear)
        root.addView(appbar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(C_BG)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(28))
        }
        scroll.addView(content, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        buildContent()
        val baseBottom = content.paddingBottom
        val applier: (WindowInsetsCompat) -> Unit = { insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val top = dp(6) + bars.top
            if (appbar.paddingTop != top) {
                appbar.setPadding(appbar.paddingLeft, top, appbar.paddingRight, dp(6))
            }
            val bottom = baseBottom + maxOf(bars.bottom, ime.bottom)
            if (content.paddingBottom != bottom) {
                content.setPadding(content.paddingLeft, content.paddingTop, content.paddingRight, bottom)
            }
        }
        insetApplier = applier
        applyInsetsOnce(applier)
        reapplyInsetsOnAttach(applier)
    }

    private fun buildContent() {
        normalBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        calBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        content.addView(normalBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        content.addView(calBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        buildCalendarContent()
        initCalFromNow()

        // 小节标题 + 时钟/日历切换
        val headRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headRow.addView(
            newText("江氏小六壬起课", 18f, C_TEXT),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        btnGridView = GlyphView(context, ICON_GRID, 0xFF6F6B76.toInt(), 38).apply {
            visibility = View.GONE
            setOnClickListener { setCalMode(false) }
        }
        btnClockView = GlyphView(context, ICON_CLOCK, 0xFF6F6B76.toInt(), 38).apply {
            setOnClickListener { setCalMode(true) }
        }
        headRow.addView(btnGridView)
        headRow.addView(btnClockView)
        normalBox.addView(headRow, normalBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, top = dp(4)))

        // 输入数字
        normalBox.addView(
            newText("输入数字（心念之数）", 17f, C_TEXT),
            normalBox.lp(top = dp(16))
        )
        etNumber = EditText(context).apply {
            background = roundedBg(Color.WHITE, 8, 0xFFC9C5D0.toInt(), dp(1))
            hint = "1-999（留空使用当前日期）"
            setHintTextColor(C_HINT)
            setTextColor(C_TEXT)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(3))
            maxLines = 1
            setSingleLine(true)
            includeFontPadding = false
            setPadding(dp(14), dp(2), dp(14), dp(2))
            setText(initialNumber)
        }
        normalBox.addView(
            etNumber,
            normalBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(52), top = dp(8))
        )

        // 时辰地支盘（4×4 环形排布，中间 2×2 留空）
        normalBox.addView(newText("选择时辰（地支）", 17f, C_TEXT), normalBox.lp(top = dp(18)))
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val rows = arrayOf(
            arrayOf("巳", "午", "未", "申"),
            arrayOf("辰", "", "", "酉"),
            arrayOf("卯", "", "", "戌"),
            arrayOf("寅", "丑", "子", "亥")
        )
        for (row in rows) {
            val rowView = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (zhi in row) {
                if (zhi.isEmpty()) {
                    rowView.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
                } else {
                    val cell = FrameLayout(context).apply {
                        setOnClickListener { selectBranch(zhi) }
                    }
                    val inner = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    inner.addView(
                        newText(zhi, 22f, C_TEXT).apply { gravity = Gravity.CENTER },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    )
                    inner.addView(
                        newText(BRANCH_RANGE[zhi] ?: "", 13f, C_TEXT, bold = true).apply { gravity = Gravity.CENTER },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(2) }
                    )
                    cell.addView(inner)
                    cellViews[zhi] = cell
                    rowView.addView(cell, LinearLayout.LayoutParams(0, dp(92), 1f))
                }
            }
            grid.addView(rowView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        normalBox.addView(
            grid,
            normalBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, top = dp(8))
        )
        refreshCells()

        // 高级模式
        val swRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        swRow.addView(newText("高级模式", 16f, C_TEXT))
        swAdvanced = makeSwitch(context).apply {
            isChecked = initialAdvanced
        }
        swRow.addView(
            swAdvanced,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(10) }
        )
        normalBox.addView(
            swRow,
            normalBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, top = dp(20))
        )

        // 开始起课
        val btnCast = newText("开始起课", 17f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = roundedBg(C_GREEN, 28)
            isClickable = true
            setOnClickListener { doCast() }
        }
        normalBox.addView(btnCast, normalBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(56), top = dp(22)))
    }

    // ---------- 日历选择模式（点时钟符号进入，▦ 返回） ----------

    private fun initCalFromNow() {
        if (calYear != 0) return
        val now = Calendar.getInstance()
        calYear = now.get(Calendar.YEAR)
        calMonth = now.get(Calendar.MONTH) + 1
        calDay = now.get(Calendar.DAY_OF_MONTH)
        calHour = now.get(Calendar.HOUR_OF_DAY)
        calMinute = now.get(Calendar.MINUTE)
        buildWheels()
        refreshCalendar()
        refreshPreview()
    }

    private fun setCalMode(on: Boolean) {
        initCalFromNow()
        calendarMode = on
        calBox.visibility = if (on) View.VISIBLE else View.GONE
        normalBox.visibility = if (on) View.GONE else View.VISIBLE
        btnGridView.visibility = if (on) View.VISIBLE else View.GONE
        btnClockView.visibility = if (on) View.GONE else View.VISIBLE
        if (on) {
            refreshCalendar()
            refreshPreview()
        }
    }

    private fun daysInMonth(): Int = YearMonth.of(calYear, calMonth).lengthOfMonth()

    private fun buildCalendarContent() {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundedBg(Color.WHITE, 12)
        }
        // 月份导航
        val nav = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val btnPrev = newText("＜", 18f, C_TEXT, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(6), dp(14), dp(6))
            isClickable = true
            setOnClickListener { shiftMonth(-1) }
        }
        val btnNext = newText("＞", 18f, C_TEXT, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(6), dp(14), dp(6))
            isClickable = true
            setOnClickListener { shiftMonth(1) }
        }
        tvMonthTitle = newText("", 17f, C_TEXT, bold = true).apply { gravity = Gravity.CENTER }
        nav.addView(btnPrev)
        nav.addView(tvMonthTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        nav.addView(btnNext)
        card.addView(nav)
        // 星期表头（日 一 二 三 四 五 六）
        val week = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        for (w in arrayOf("日", "一", "二", "三", "四", "五", "六")) {
            week.addView(
                newText(w, 13f, C_SUB).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        card.addView(
            week,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        calGridHost = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        card.addView(
            calGridHost,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        )
        calBox.addView(card, calBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, top = dp(6)))

        // 数字输入（留空使用农历日）
        etCalNumber = EditText(context).apply {
            background = roundedBg(Color.WHITE, 8, 0xFFC9C5D0.toInt(), dp(1))
            hint = "请输入数字，留空则使用农历日"
            setHintTextColor(C_HINT)
            setTextColor(C_TEXT)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(3))
            maxLines = 1
            setSingleLine(true)
            includeFontPadding = false
            setPadding(dp(14), dp(2), dp(14), dp(2))
        }
        calBox.addView(
            etCalNumber,
            calBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(52), top = dp(12))
        )

        // 四柱 + 农历预览
        tvPreview = newText("", 15f, C_TEXT, bold = true)
        calBox.addView(
            tvPreview,
            calBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, top = dp(14))
        )

        // 年 月 日 时 分 滚轮
        val wrow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val fade = 0xFFB9B4C0.toInt()
        val line = 0xFFC9C5D0.toInt()
        lateinit var wheelBox: LinearLayout
        fun addWheel(w: NumberWheelView) {
            wheelBox = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = roundedBg(Color.WHITE, 6, line, dp(1))
                addView(w, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(84)
                ))
            }
            wrow.addView(wheelBox, LinearLayout.LayoutParams(0, dp(92), 1f).apply { marginStart = dp(4) })
        }
        wheelYear = NumberWheelView(context, (1900..2100).map { it.toString() }, 0, C_TEXT, fade, line) {
            calYear = 1900 + it
            syncDayWheel()
            refreshCalendar()
            refreshPreview()
        }
        wheelMonth = NumberWheelView(context, (1..12).map { it.toString() }, 0, C_TEXT, fade, line) {
            calMonth = it + 1
            syncDayWheel()
            refreshCalendar()
            refreshPreview()
        }
        wheelDay = NumberWheelView(context, (1..31).map { it.toString() }, 0, C_TEXT, fade, line) {
            calDay = it + 1
            refreshCalendar()
            refreshPreview()
        }
        wheelHour = NumberWheelView(context, (0..23).map { it.toString() }, 0, C_TEXT, fade, line) {
            calHour = it
            refreshPreview()
        }
        wheelMin = NumberWheelView(context, (0..59).map { it.toString() }, 0, C_TEXT, fade, line) {
            calMinute = it
            refreshPreview()
        }
        addWheel(wheelYear); addWheel(wheelMonth); addWheel(wheelDay); addWheel(wheelHour); addWheel(wheelMin)
        calBox.addView(
            wrow,
            calBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(92), top = dp(10))
        )

        // 底部：重置时刻 + 开始起课
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val btnReset = GlyphView(context, ICON_REFRESH, Color.WHITE, 52).apply {
            background = roundedBg(C_GREEN, 8)
            setOnClickListener {
                initCalFromNow()
                setNowToWheels()
                refreshCalendar()
                refreshPreview()
                toast("已重置为当前时刻")
            }
        }
        val btnCast = newText("开始起课", 17f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = roundedBg(C_GREEN, 28)
            isClickable = true
            setOnClickListener { doCast() }
        }
        btnRow.addView(btnReset, LinearLayout.LayoutParams(dp(56), dp(52)))
        btnRow.addView(btnCast, LinearLayout.LayoutParams(0, dp(56), 1f).apply { marginStart = dp(10) })
        calBox.addView(
            btnRow,
            calBox.lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(56), top = dp(20))
        )
    }

    private fun buildWheels() {
        wheelYear.setIndex(calYear - 1900)
        wheelMonth.setIndex(calMonth - 1)
        syncDayWheel()
        wheelHour.setIndex(calHour)
        wheelMin.setIndex(calMinute)
    }

    private fun setNowToWheels() {
        buildWheels()
    }

    private fun syncDayWheel() {
        wheelDay.setValues((1..daysInMonth()).map { it.toString() })
        calDay = calDay.coerceIn(1, daysInMonth())
        wheelDay.setIndex(calDay - 1)
    }

    private fun shiftMonth(delta: Int) {
        var y = calYear
        var m = calMonth + delta
        if (m < 1) { m = 12; y -= 1 }
        if (m > 12) { m = 1; y += 1 }
        if (y < 1900 || y > 2100) return
        calYear = y
        calMonth = m
        wheelYear.setIndex(calYear - 1900)
        wheelMonth.setIndex(calMonth - 1)
        syncDayWheel()
        refreshCalendar()
        refreshPreview()
    }

    /** 某公历日的农历日名与日干支 */
    private fun lunarInfoOf(y: Int, m: Int, d: Int): Pair<String, String> {
        val cal = m1.c(m1.f(y, m, d, 12, 0))
        val bz = m1.b()
        bz.f3730a = 1
        bz.b = cal
        val dayName = LUNAR_DAYS.getOrElse(cal.f3734c - 1) { "" }
        return dayName to bz.a()
    }

    /** 某公历日是否为节气交接日（原版日历以红字标注） */
    private fun termDaysOf(y: Int, m: Int): Set<Int> {
        val out = HashSet<Int>()
        for (yy in (y - 1)..(y + 1)) {
            for (i in 0..23) {
                val t = SolarTerm.termTime(yy, i) ?: continue
                if (t.year == y && t.monthValue == m) out.add(t.dayOfMonth)
            }
        }
        return out
    }

    private fun refreshCalendar() {
        tvMonthTitle.text = "${calYear}年${calMonth}月"
        calGridHost.removeAllViews()
        val terms = termDaysOf(calYear, calMonth)
        val offset = LocalDate.of(calYear, calMonth, 1).dayOfWeek.value % 7 // 周日为 0
        val dim = daysInMonth()
        val totalRows = ((offset + dim) + 6) / 7
        var d = 1 - offset
        for (r in 0 until totalRows) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until 7) {
                val cell = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                }
                if (d in 1..dim) {
                    if (d == calDay) cell.background = roundedBg(0xFFD7E3EE.toInt(), 4)
                    val (dayName, dayGz) = lunarInfoOf(calYear, calMonth, d)
                    val solarColor = if (terms.contains(d)) C_RED else C_TEXT
                    cell.addView(
                        newText(d.toString(), 15f, solarColor, bold = true).apply { gravity = Gravity.CENTER },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    )
                    cell.addView(
                        newText(dayName, 9f, C_SUB).apply { gravity = Gravity.CENTER },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(1) }
                    )
                    cell.addView(
                        newText(dayGz, 9f, C_SUB).apply { gravity = Gravity.CENTER },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(1) }
                    )
                    val day = d
                    cell.isClickable = true
                    cell.setOnClickListener {
                        calDay = day
                        wheelDay.setIndex(day - 1)
                        refreshCalendar()
                        refreshPreview()
                    }
                }
                row.addView(cell, LinearLayout.LayoutParams(0, dp(46), 1f))
                d++
            }
            calGridHost.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
    }

    private fun refreshPreview() {
        val cal = m1.c(m1.f(calYear, calMonth, calDay, calHour, calMinute))
        val bz = m1.b()
        bz.f3730a = 1
        bz.b = cal
        val p = XinLiuRen.Pillars(bz.d(), bz.b(), bz.a(), bz.c())
        tvPreview.text = "${p.year} ${p.month} ${p.day} ${p.hour} 农历${cal.toString().substringAfter("年")}"
    }

    private fun refreshCells() {
        cellViews.forEach { (zhi, cell) ->
            if (zhi == selectedBranch) {
                cell.background = roundedBg(0xFFE8DDF8.toInt(), 4)
            } else {
                cell.background = null
            }
        }
    }

    private fun selectBranch(zhi: String) {
        selectedBranch = zhi
        refreshCells()
    }

    private fun resetToNow() {
        selectedBranch = Calendar.getInstance().branchOfHour()
        refreshCells()
        toast("已按当前时刻选择${selectedBranch}时")
    }

    private fun doCast() {
        val c = Calendar.getInstance()
        if (calendarMode) {
            val raw = etCalNumber.text.toString().trim()
            val num = if (raw.isEmpty()) 0 else (raw.toIntOrNull() ?: -1)
            if (raw.isNotEmpty() && (num < 1 || num > 999)) {
                toast("请输入 1-999 之间的数字")
                return
            }
            hideKeyboard()
            val branch = XinLiuRen.DIZHI[((calHour + 1) / 2) % 12]
            selectedBranch = branch
            val chart = XinLiuRen.buildChart(calYear, calMonth, calDay, calHour, calMinute, num, branch, "")
            onCast(
                JiangAdvCast(
                    year = calYear, month = calMonth, day = calDay, hour = calHour, minute = calMinute,
                    branch = branch, inputNumber = raw,
                    advanced = swAdvanced.isChecked, chart = chart
                )
            )
            return
        }
        val raw = etNumber.text.toString().trim()
        val num = if (raw.isEmpty()) 0 else (raw.toIntOrNull() ?: -1)
        if (raw.isNotEmpty() && (num < 1 || num > 999)) {
            toast("请输入 1-999 之间的数字")
            return
        }
        hideKeyboard()
        val y = c.get(Calendar.YEAR)
        val mo = c.get(Calendar.MONTH) + 1
        val da = c.get(Calendar.DAY_OF_MONTH)
        val h = c.get(Calendar.HOUR_OF_DAY)
        val mi = c.get(Calendar.MINUTE)
        val chart = XinLiuRen.buildChart(y, mo, da, h, mi, num, selectedBranch, "")
        onCast(
            JiangAdvCast(
                year = y, month = mo, day = da, hour = h, minute = mi,
                branch = selectedBranch, inputNumber = raw,
                advanced = swAdvanced.isChecked, chart = chart
            )
        )
    }

    private fun showInfo() {
        AlertDialog.Builder(context)
            .setTitle("江氏小六壬 · 高级")
            .setMessage(
                "起课：输入 1-999 心念之数，留空按当前农历日取数（报数显示为「-」）；点击十二地支选择时辰。\n\n" +
                    "高级模式：开启后结果页展示完整六宫盘面；顶栏「切换」可在普通盘 / 高级盘之间切换。\n\n" +
                    "盘面底部十二支滚轮默认取日支六冲，可上下拨动，联动重算六宫旺衰。\n\n" +
                    "算法：新小六壬 8.1.6.5 复刻引擎。"
            )
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun hideKeyboard() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etNumber.windowToken, 0)
    }

    private fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

private val LUNAR_DAYS = arrayOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
)

/** 数字滚轮（年/月/日/时/分），交互同十二支滚轮：拖动步进、点击上下格切换 */
private class NumberWheelView(
    context: Context,
    values: List<String>,
    initialIndex: Int,
    curColor: Int,
    fadeColor: Int,
    lineColor: Int,
    private val onChange: (Int) -> Unit
) : View(context) {

    private val d = resources.displayMetrics.density
    private var values: List<String> = values
    private var index: Int = initialIndex.coerceIn(0, values.size - 1)
    private val curPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = curColor
    }
    private val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = fadeColor
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
        color = lineColor
    }
    private var lastY = 0f
    private var acc = 0f
    private var dragged = false

    init {
        isClickable = true
    }

    val currentIndex: Int get() = index

    fun setIndex(i: Int) {
        index = i.coerceIn(0, values.size - 1)
        invalidate()
    }

    fun setValues(v: List<String>) {
        values = v
        index = index.coerceIn(0, v.size - 1)
        invalidate()
    }

    private fun step(delta: Int) {
        val next = (index + delta).coerceIn(0, values.size - 1)
        if (next == index) return
        index = next
        invalidate()
        onChange(index)
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val half = 14f * d
        val lineHalf = 19f * d
        canvas.drawLine(cx - lineHalf, cy - half, cx + lineHalf, cy - half, linePaint)
        canvas.drawLine(cx - lineHalf, cy + half, cx + lineHalf, cy + half, linePaint)
        val sx = resources.displayMetrics.scaledDensity
        if (index > 0) {
            fadePaint.textSize = 13f * sx
            canvas.drawText(values[index - 1], cx, cy - half - 4f * d, fadePaint)
        }
        if (index < values.size - 1) {
            fadePaint.textSize = 13f * sx
            canvas.drawText(values[index + 1], cx, cy + half + 14f * d, fadePaint)
        }
        curPaint.textSize = 22f * sx
        canvas.drawText(values[index], cx, cy - (curPaint.ascent() + curPaint.descent()) / 2f, curPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastY = event.y
                acc = 0f
                dragged = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.y - lastY
                lastY = event.y
                acc += dy
                val stepPx = 16f * d
                while (abs(acc) >= stepPx) {
                    if (acc < 0f) {
                        step(1)
                        acc += stepPx
                    } else {
                        step(-1)
                        acc -= stepPx
                    }
                    dragged = true
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!dragged) {
                    if (event.y < height * 0.42f) step(-1)
                    else if (event.y > height * 0.58f) step(1)
                }
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

private val BRANCH_RANGE = mapOf(
    "子" to "23-1", "丑" to "1-3", "寅" to "3-5", "卯" to "5-7",
    "辰" to "7-9", "巳" to "9-11", "午" to "11-13", "未" to "13-15",
    "申" to "15-17", "酉" to "17-19", "戌" to "19-21", "亥" to "21-23"
)

// ------------------------------ 结果界面（图2） ------------------------------

private data class BoardPalette(val bg: Int, val dark: Boolean) {
    val text: Int get() = if (dark) 0xFFF2F0F5.toInt() else 0xFF1B1B1F.toInt()
    val sub: Int get() = if (dark) 0xFFC2BDCB.toInt() else 0xFF5F5B66.toInt()
    val line: Int get() = if (dark) 0xFF9A95A3.toInt() else 0xFF514E59.toInt()
}

private val WHITE_PALETTE = BoardPalette(0xFFFFFFFF.toInt(), false)

private val PALETTES = listOf(
    BoardPalette(0xFFE9B4BC.toInt(), false), // 粉
    BoardPalette(0xFFECCAA4.toInt(), false), // 杏
    BoardPalette(0xFFF3E8CC.toInt(), false), // 米
    BoardPalette(0xFFC6D8CC.toInt(), false), // 绿
    BoardPalette(0xFFA3C7D3.toInt(), false), // 蓝
    BoardPalette(0xFF9C9FC0.toInt(), false), // 灰蓝
    BoardPalette(0xFFD5BADB.toInt(), false), // 紫
    BoardPalette(0xFF0A0A0A.toInt(), true)   // 黑
)

private val DISPLAY_ORDER = intArrayOf(1, 2, 3, 0, 5, 4)

private val CANG_GAN_UI = mapOf(
    "子" to "癸", "丑" to "己癸辛", "寅" to "甲丙戊", "卯" to "乙",
    "辰" to "戊乙癸", "巳" to "丙戊庚", "午" to "丁己", "未" to "己丁乙",
    "申" to "庚壬戊", "酉" to "辛", "戌" to "戊辛丁", "亥" to "壬甲"
)

private fun ganColor(g: Char, dark: Boolean): Int = when (g) {
    '甲', '乙' -> if (dark) 0xFF81C784.toInt() else 0xFF2E7D32.toInt()
    '丙', '丁' -> if (dark) 0xFFE57373.toInt() else 0xFFD32F2F.toInt()
    '戊', '己' -> if (dark) 0xFFBCAAA4.toInt() else 0xFF8D6E63.toInt()
    '庚', '辛' -> if (dark) 0xFFE6C15A.toInt() else 0xFFC9971C.toInt()
    '壬', '癸' -> if (dark) 0xFF64B5F6.toInt() else 0xFF1E88E5.toInt()
    else -> if (dark) 0xFFE0E0E0.toInt() else 0xFF333333.toInt()
}

private fun zhiColor(z: Char, dark: Boolean): Int = when (z) {
    '寅', '卯' -> if (dark) 0xFF81C784.toInt() else 0xFF2E7D32.toInt()
    '巳', '午' -> if (dark) 0xFFE57373.toInt() else 0xFFD32F2F.toInt()
    '申', '酉' -> if (dark) 0xFFE6C15A.toInt() else 0xFFC9971C.toInt()
    '亥', '子' -> if (dark) 0xFF64B5F6.toInt() else 0xFF1E88E5.toInt()
    '辰', '戌', '丑', '未' -> if (dark) 0xFFBCAAA4.toInt() else 0xFF8D6E63.toInt()
    else -> if (dark) 0xFFE0E0E0.toInt() else 0xFF333333.toInt()
}

private fun naYinColor(naYin: String, dark: Boolean): Int = when (naYin.lastOrNull()) {
    '金' -> if (dark) 0xFFE6C15A.toInt() else 0xFFC9971C.toInt()
    '木' -> if (dark) 0xFF81C784.toInt() else 0xFF2E7D32.toInt()
    '水' -> if (dark) 0xFF64B5F6.toInt() else 0xFF1E88E5.toInt()
    '火' -> if (dark) 0xFFE57373.toInt() else 0xFFD32F2F.toInt()
    '土' -> if (dark) 0xFFBCAAA4.toInt() else 0xFF8D6E63.toInt()
    else -> if (dark) 0xFFE0E0E0.toInt() else 0xFF333333.toInt()
}

private fun wangShuaiColor(ws: String, dark: Boolean): Int = when (ws) {
    "旺" -> if (dark) 0xFFEF5350.toInt() else 0xFFD32F2F.toInt()
    "相" -> if (dark) 0xFFE6C15A.toInt() else 0xFFE08A00.toInt()
    "休" -> if (dark) 0xFF64B5F6.toInt() else 0xFF1E88E5.toInt()
    "囚" -> if (dark) 0xFFBCAAA4.toInt() else 0xFF6D4C41.toInt()
    "死" -> if (dark) 0xFFB0B0B0.toInt() else 0xFF616161.toInt()
    else -> if (dark) 0xFFE0E0E0.toInt() else 0xFF333333.toInt()
}

private fun palaceNameColor(name: String, dark: Boolean): Int = when (name) {
    "大安" -> if (dark) 0xFF66BB6A.toInt() else 0xFF2E7D32.toInt()
    "留连" -> if (dark) 0xFF64B5F6.toInt() else 0xFF1E88E5.toInt()
    "速喜" -> if (dark) 0xFFEF5350.toInt() else 0xFFD32F2F.toInt()
    "赤口" -> if (dark) 0xFFE6C15A.toInt() else 0xFFC9971C.toInt()
    "小吉" -> if (dark) 0xFF66BB6A.toInt() else 0xFF2E7D32.toInt()
    "空亡" -> if (dark) 0xFFBCAAA4.toInt() else 0xFF8D6E63.toInt()
    else -> if (dark) 0xFFE0E0E0.toInt() else 0xFF333333.toInt()
}

private fun redOn(dark: Boolean): Int = if (dark) 0xFFEF5350.toInt() else C_RED

private fun coloredGz(gz: String, dark: Boolean): CharSequence {
    val sb = SpannableStringBuilder(gz)
    if (gz.length >= 2) {
        sb.setSpan(ForegroundColorSpan(ganColor(gz[0], dark)), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(ForegroundColorSpan(zhiColor(gz[1], dark)), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return sb
}

private fun coloredGanList(text: String, dark: Boolean): CharSequence {
    val sb = SpannableStringBuilder(text)
    text.forEachIndexed { i, ch ->
        sb.setSpan(ForegroundColorSpan(ganColor(ch, dark)), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return sb
}


// ------------------------------ 结果界面（原版 1:1 复刻） ------------------------------

private val C_BG_RESULT = 0xFFF1EFF2.toInt()
private val C_INK = 0xFF111111.toInt()
private val C_GRAY = 0xFF6B6B6B.toInt()
private val C_LINE = 0xFF3A3A3A.toInt()
private val C_CARD_DIV = 0xFFDCDCDC.toInt()
private val C_QIJIE = 0xFF1F2A7A.toInt()
private val C_SEL_BG = 0xFFDDFADC.toInt()
private val C_ACCENT_RED = 0xFFE53935.toInt()
private val C_BTN = 0xFF6000F0.toInt()

private fun coloredKong(kong: String, dark: Boolean): CharSequence {
    val sb = SpannableStringBuilder()
    if (kong.length >= 2) {
        sb.append(kong[0])
        sb.setSpan(ForegroundColorSpan(zhiColor(kong[0], dark)), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append(kong[1])
        sb.setSpan(ForegroundColorSpan(zhiColor(kong[1], dark)), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("空")
        sb.setSpan(ForegroundColorSpan(zhiColor(kong[1], dark)), 2, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    } else {
        sb.append(kong)
    }
    return sb
}

/**
 * 底部十二支滚轮：上下拨动或点击上下格切换地支，
 * 当前地支居中于两条横线之间，上下相邻地支淡显。
 */
private class BranchWheelView(
    context: Context,
    initial: String,
    curColor: Int,
    fadeColor: Int,
    lineColor: Int,
    private val onChange: (String) -> Unit
) : View(context) {

    private val d = resources.displayMetrics.density
    private var index: Int = XinLiuRen.DIZHI.indexOf(initial).let { if (it < 0) 0 else it }
    private val curPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = curColor
    }
    private val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = fadeColor
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
        color = lineColor
    }
    private var downY = 0f
    private var lastY = 0f
    private var acc = 0f
    private var dragged = false

    init {
        isClickable = true
        contentDescription = "十二支滚轮"
    }

    val branch: String get() = XinLiuRen.DIZHI[index]

    private fun step(delta: Int) {
        val next = ((index + delta) % 12 + 12) % 12
        if (next == index) return
        index = next
        invalidate()
        onChange(XinLiuRen.DIZHI[index])
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val half = 14f * d
        val lineHalf = 19f * d
        canvas.drawLine(cx - lineHalf, cy - half, cx + lineHalf, cy - half, linePaint)
        canvas.drawLine(cx - lineHalf, cy + half, cx + lineHalf, cy + half, linePaint)

        val sx = resources.displayMetrics.scaledDensity
        val prev = XinLiuRen.DIZHI[((index - 1) % 12 + 12) % 12]
        val next = XinLiuRen.DIZHI[(index + 1) % 12]
        fadePaint.textSize = 13f * sx
        canvas.drawText(prev, cx, cy - half - 4f * d, fadePaint)
        canvas.drawText(next, cx, cy + half + 14f * d, fadePaint)

        curPaint.textSize = 25f * sx
        canvas.drawText(XinLiuRen.DIZHI[index], cx, cy - (curPaint.ascent() + curPaint.descent()) / 2f, curPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                lastY = event.y
                acc = 0f
                dragged = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.y - lastY
                lastY = event.y
                acc += dy
                val stepPx = 16f * d
                while (abs(acc) >= stepPx) {
                    if (acc < 0f) {
                        step(1)
                        acc += stepPx
                    } else {
                        step(-1)
                        acc -= stepPx
                    }
                    dragged = true
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!dragged) {
                    if (event.y < height * 0.42f) step(-1)
                    else if (event.y > height * 0.58f) step(1)
                }
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

/** 收藏红心：红填充 + 深色描边，可切换实心 / 空心 */
private class HeartView(context: Context, sizeDp: Int) : View(context) {
    var filled = true
        set(v) {
            field = v
            invalidate()
        }

    private val d = resources.displayMetrics.density
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = C_ACCENT_RED
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1A1A1A.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * d
        strokeJoin = Paint.Join.ROUND
    }
    private val heartPath = Path()

    init {
        layoutParams = LinearLayout.LayoutParams((sizeDp * d).toInt(), (sizeDp * d).toInt())
        isClickable = true
        contentDescription = "收藏"
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        heartPath.reset()
        heartPath.moveTo(w * 0.50f, h * 0.93f)
        heartPath.cubicTo(w * 0.08f, h * 0.62f, w * 0.04f, h * 0.18f, w * 0.29f, h * 0.14f)
        heartPath.cubicTo(w * 0.41f, h * 0.12f, w * 0.49f, h * 0.20f, w * 0.50f, h * 0.30f)
        heartPath.cubicTo(w * 0.51f, h * 0.20f, w * 0.59f, h * 0.12f, w * 0.71f, h * 0.14f)
        heartPath.cubicTo(w * 0.96f, h * 0.18f, w * 0.92f, h * 0.62f, w * 0.50f, h * 0.93f)
        heartPath.close()
        if (filled) canvas.drawPath(heartPath, fillPaint)
        canvas.drawPath(heartPath, strokePaint)
    }
}

/** 原版单宫卡片的全部文字与状态 */
private data class CellArt(
    val beast: String, val beastYi: String, val naYin: String, val star: String,
    val starGan: String, val stem: String, val relation: String,
    val wangShuai: String, val changSheng: String, val branch: String,
    val jianChu: String, val xiu: String, val gua: String, val gua64: String,
    val placeBranch: String, val shen12: String, val name: String,
    val liuShenYi: String, val liuShen: String, val liuQin: String,
    val mark: String, val redLabel: String
)

/** 原版宫格字体：思源宋体（Noto Serif CJK SC）常规 + 粗体，随包内置，保证各机型一致 */
private object JxaSerif {
    @Volatile
    private var cached: Pair<Typeface, Typeface>? = null

    fun of(context: Context): Pair<Typeface, Typeface> {
        cached?.let { return it }
        val pair = try {
            val a = Typeface.createFromAsset(context.applicationContext.assets, "fonts/jxa_serif_regular.otf")
            val b = Typeface.createFromAsset(context.applicationContext.assets, "fonts/jxa_serif_bold.otf")
            a to b
        } catch (e: Exception) {
            Typeface.create("serif", Typeface.NORMAL) to Typeface.create("serif", Typeface.BOLD)
        }
        cached = pair
        return pair
    }
}

private val C_CELL_INK = 0xFF202020.toInt()
private val C_CELL_GRAY = 0xFF7E7E7E.toInt()
private val C_CELL_MID = 0xFF4E4E4E.toInt()
private val C_CELL_RED = 0xFFBF4E36.toInt()
private val C_CELL_BLUE = 0xFF70B3BF.toInt()
private val C_GRID_BORDER = 0xFF4A4A4A.toInt()
private val C_GRID_DIV = 0xFFC8C8C8.toInt()

private fun cellNameColor(name: String, dark: Boolean): Int = when (name) {
    "大安" -> if (dark) 0xFF6FD08F.toInt() else 0xFF3FA66B.toInt()
    "留连" -> if (dark) 0xFF8CCBD6.toInt() else C_CELL_BLUE
    "速喜" -> if (dark) 0xFFE8705C.toInt() else C_CELL_RED
    "赤口" -> if (dark) 0xFFE0B54A.toInt() else 0xFFCFA02F.toInt()
    "小吉" -> if (dark) 0xFF6FD08F.toInt() else 0xFF3FA66B.toInt()
    "空亡" -> if (dark) 0xFFC2A98A.toInt() else 0xFFA07850.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else C_CELL_INK
}

private fun cellNaYinColor(naYin: String, dark: Boolean): Int = when (naYin.lastOrNull()) {
    '金' -> if (dark) 0xFFE0B54A.toInt() else 0xFFC9A227.toInt()
    '木' -> if (dark) 0xFF6FD08F.toInt() else 0xFF2F9E57.toInt()
    '水' -> if (dark) 0xFF6FB7E0.toInt() else 0xFF3E8FBF.toInt()
    '火' -> if (dark) 0xFFE8705C.toInt() else C_CELL_RED
    '土' -> if (dark) 0xFFC2A98A.toInt() else 0xFFA9784C.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else C_CELL_INK
}

private fun cellWsColor(ws: String, dark: Boolean): Int = when (ws) {
    "旺" -> if (dark) 0xFFE8705C.toInt() else C_CELL_RED
    "相" -> if (dark) 0xFFE0B54A.toInt() else 0xFFC99A2E.toInt()
    "休" -> if (dark) 0xFF6FB7E0.toInt() else 0xFF3E8FBF.toInt()
    "囚" -> if (dark) 0xFFC2A98A.toInt() else 0xFF8E7B62.toInt()
    "死" -> if (dark) 0xFFB0AEB5.toInt() else 0xFF7E7E7E.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else C_CELL_INK
}

// ---------- 普通排盘（原版普通盘截图复刻）配色 ----------

private val P_INK = 0xFF0A0A0A.toInt()
private val P_GRAY = 0xFF666666.toInt()
private val P_LABEL = 0xFF606060.toInt()
private val P_VALUE = 0xFF303030.toInt()
private val P_QIJIE = 0xFF1E2454.toInt()
private val P_RED_MARK = 0xFFD61110.toInt()

private fun plainWxColor(wx: String, dark: Boolean): Int = when (wx) {
    "木" -> if (dark) 0xFF6FD08F.toInt() else 0xFF7CD49C.toInt()
    "火" -> if (dark) 0xFFE8908A.toInt() else 0xFFEE7474.toInt()
    "土" -> if (dark) 0xFFC2A98A.toInt() else 0xFF8A421E.toInt()
    "金" -> if (dark) 0xFFE8D25A.toInt() else 0xFFF6D800.toInt()
    "水" -> if (dark) 0xFF8CC0F0.toInt() else 0xFF60A2FC.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else P_INK
}

/** 十二长生小字颜色：原版中 墓/胎 为近黑，其余为灰 */
private fun changShengColor(stage: String, dim: Boolean): Int = when (stage) {
    "墓", "胎" -> if (dim) 0xFFC9C5CE.toInt() else 0xFF101010.toInt()
    else -> if (dim) 0xFFA9A6AC.toInt() else 0xFF8B8B8B.toInt()
}

private fun plainWsColor(ws: String, dark: Boolean): Int = when (ws) {
    "旺" -> if (dark) 0xFFE88A8A.toInt() else 0xFFA14547.toInt()
    "相" -> if (dark) 0xFFE0B54A.toInt() else 0xFFF4A70E.toInt()
    "休" -> if (dark) 0xFF8CA0E8.toInt() else 0xFF251C73.toInt()
    "囚" -> if (dark) 0xFFA9A6AC.toInt() else 0xFF8F8F8F.toInt()
    "死" -> if (dark) 0xFF8A8A90.toInt() else 0xFF4C4C4C.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else P_INK
}

private fun plainNameColor(name: String, dark: Boolean): Int = when (name) {
    "大安", "小吉" -> if (dark) 0xFF6FD08F.toInt() else 0xFF58E08E.toInt()
    "留连" -> if (dark) 0xFF8CCBD6.toInt() else 0xFF6CA2F0.toInt()
    "速喜" -> if (dark) 0xFFE8908A.toInt() else 0xFFE87A88.toInt()
    "赤口" -> if (dark) 0xFFE8D25A.toInt() else 0xFFF0D206.toInt()
    "空亡" -> if (dark) 0xFFC2A98A.toInt() else 0xFF966030.toInt()
    else -> if (dark) 0xFFF0EEF2.toInt() else P_INK
}

/** 宫位视图通用接口：滚轮拨动时原地刷新旺衰 */
private interface WsCell {
    fun setWangShuai(ws: String)
}

/**
 * 普通排盘单宫：按原版普通盘截图比例自绘（黑体、简洁字段，画布 272 × 411 等比缩放）。
 * 行1 六兽(左)/九星(右)；中列 旺衰/宫支/长生(左) + 红“对/身”(中) + 六亲(右)；底行 宫名(中)/六神(右)。
 */
private class PlainCellView(
    context: Context,
    private val beast: String,
    private val star: String,
    ws: String,
    private val branch: String,
    private val changSheng: String,
    private val liuQin: String,
    private val mark: String,
    private val name: String,
    private val liuShen: String,
    private val redLabel: String,
    private val dark: Boolean,
    private val selected: Boolean,
    private val anySelected: Boolean
) : View(context), WsCell {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true }
    private val bounds = android.graphics.Rect()
    private var wsText: String = ws
    private var wsColor: Int = plainWsColor(ws, dark && !selected)

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "${name}宫"
    }

    override fun setWangShuai(ws: String) {
        if (ws == wsText) return
        wsText = ws
        wsColor = plainWsColor(ws, dark && !selected)
        invalidate()
    }

    /** anchor：L=左对齐 / R=右对齐 / C=居中；y 为纵向中心比例 */
    private fun drawLabel(canvas: Canvas, s: String, x: Float, y: Float, inkDp: Float, bold: Boolean, color: Int, anchor: Char) {
        if (s.isEmpty()) return
        val d = resources.displayMetrics.density
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.color = color
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 100f
        paint.getTextBounds(s, 0, s.length, bounds)
        val bh = (bounds.bottom - bounds.top).coerceAtLeast(1)
        paint.textSize = 100f * (inkDp * d) / bh
        paint.getTextBounds(s, 0, s.length, bounds)
        val px = when (anchor) {
            'L' -> x * width - bounds.left
            'R' -> x * width - bounds.right
            else -> x * width - (bounds.left + bounds.right) / 2f
        }
        val py = y * height - (bounds.top + bounds.bottom) / 2f
        canvas.drawText(s, px, py, paint)
    }

    /** 量取字符串墨迹宽度（px） */
    private fun measureInk(s: String, inkDp: Float, bold: Boolean): Float {
        val d = resources.displayMetrics.density
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.textSize = 100f
        paint.getTextBounds(s, 0, s.length, bounds)
        val bh = (bounds.bottom - bounds.top).coerceAtLeast(1)
        paint.textSize = 100f * (inkDp * d) / bh
        paint.getTextBounds(s, 0, s.length, bounds)
        return bounds.right.toFloat()
    }

    /** 右对齐成组绘制：红「对/身」（大字）+ 六亲（小字）同行，原版排布 */
    private fun drawPair(canvas: Canvas, mark: String, markDp: Float, markColor: Int, tail: String, tailDp: Float, tailColor: Int, rightX: Float, cy: Float) {
        val tailW = measureInk(tail, tailDp, true)
        val markW = measureInk(mark, markDp, true)
        val gap = 5f * resources.displayMetrics.density
        val tailX = rightX * width
        drawLabel(canvas, tail, tailX / width, cy, tailDp, true, tailColor, 'R')
        drawLabel(canvas, mark, (tailX - gap - tailW) / width, cy, markDp, true, markColor, 'R')
    }

    override fun onDraw(canvas: Canvas) {
        if (selected) canvas.drawColor(C_SEL_BG)
        val dim = dark && !selected
        val ink = if (dim) 0xFFF0EEF2.toInt() else P_INK
        val gray = if (dim) 0xFFA9A6AC.toInt() else P_GRAY
        val red = if (dim) 0xFFE8705C.toInt() else P_RED_MARK
        // 行1：六兽（左）/ 九星（右）
        drawLabel(canvas, beast, 0.080f, 0.118f, 12.6f, true, ink, 'L')
        drawLabel(canvas, star, 0.920f, 0.118f, 12.6f, true, ink, 'R')
        // 中列：旺衰 / 宫支 / 十二长生
        drawLabel(canvas, wsText, 0.080f, 0.405f, 7.2f, false, wsColor, 'L')
        drawLabel(canvas, branch, 0.078f, 0.505f, 12.4f, true, ink, 'L')
        drawLabel(canvas, changSheng, 0.080f, 0.578f, 7.2f, false, changShengColor(changSheng, dim), 'L')
        // 六亲与红字标记
        if (anySelected) {
            drawLabel(canvas, liuQin, 0.780f, 0.440f, 12.6f, true, ink, 'C')
            drawLabel(canvas, redLabel, 0.780f, 0.565f, 12.6f, true, red, 'C')
        } else if (mark.isNotEmpty()) {
            drawPair(canvas, mark.replace("\n".toRegex(), ""), 15.9f, red, liuQin, 12.4f, ink, 0.905f, 0.497f)
        } else {
            drawLabel(canvas, liuQin, 0.905f, 0.497f, 12.4f, true, ink, 'R')
        }
        // 底行：宫名（中偏左）/ 六神（右）
        drawLabel(canvas, name, 0.470f, 0.895f, 13.2f, true, plainNameColor(name, dim), 'C')
        drawLabel(canvas, liuShen, 0.920f, 0.900f, 9.4f, false, gray, 'R')
    }
}

/**
 * 单宫卡片：完全按原版截图比例自绘（设计画布 285 × 423，按视图宽高等比缩放），
 * 文字使用内置思源宋体，字号以“字形墨迹高度”为准，逐字定位到原版坐标。
 */
private class PalaceCellView(
    context: Context,
    private val art: CellArt,
    private val dark: Boolean,
    private val selected: Boolean,
    private val anySelected: Boolean
) : View(context), WsCell {

    private val fonts = JxaSerif.of(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isSubpixelText = true
    }
    private val bounds = android.graphics.Rect()
    private var wsText: String = art.wangShuai
    private var wsColor: Int = cellWsColor(art.wangShuai, dark && !selected)

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "${art.name}宫"
    }

    /** 滚轮联动时只刷新旺衰文字与颜色 */
    override fun setWangShuai(ws: String) {
        if (ws == wsText) return
        wsText = ws
        wsColor = cellWsColor(ws, dark && !selected)
        invalidate()
    }

    private fun drawLabel(canvas: Canvas, s: String, cx: Float, cy: Float, gh: Float, bold: Boolean, color: Int) {
        if (s.isEmpty()) return
        val sx = width / 285f
        paint.typeface = if (bold) fonts.second else fonts.first
        paint.color = color
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 100f
        paint.getTextBounds(s, 0, s.length, bounds)
        val bh = (bounds.bottom - bounds.top).coerceAtLeast(1)
        paint.textSize = 100f * (gh * sx) / bh
        paint.getTextBounds(s, 0, s.length, bounds)
        val baseline = cy * height - (bounds.top + bounds.bottom) / 2f
        canvas.drawText(s, cx * width, baseline, paint)
    }

    override fun onDraw(canvas: Canvas) {
        if (selected) canvas.drawColor(C_SEL_BG)
        val dim = dark && !selected
        val ink = if (dim) 0xFFF0EEF2.toInt() else C_CELL_INK
        val gray = if (dim) 0xFFA9A6AC.toInt() else C_CELL_GRAY
        val mid = if (dim) 0xFFC9C5CE.toInt() else C_CELL_MID
        val red = if (dim) 0xFFE8705C.toInt() else C_CELL_RED

        // 行1：六兽（左上） / 纳音（中上） / 九星（右上）
        drawLabel(canvas, art.beast, 0.221f, 0.1206f, 33f, false, gray)
        drawLabel(canvas, art.naYin, 0.4947f, 0.1525f, 29f, true, cellNaYinColor(art.naYin, dim))
        drawLabel(canvas, art.star, 0.7772f, 0.1206f, 33f, true, ink)
        // 行2：六兽象意 / 干支关系 / 星干·宫干竖排
        drawLabel(canvas, art.beastYi, 0.1737f, 0.2175f, 22f, false, gray)
        drawLabel(canvas, art.relation, 0.4982f, 0.2494f, 33f, true, mid)
        if (art.starGan.isNotEmpty()) drawLabel(canvas, art.starGan.substring(0, 1), 0.8491f, 0.2246f, 28f, true, ink)
        if (art.stem.isNotEmpty()) drawLabel(canvas, art.stem.substring(0, 1), 0.8491f, 0.2931f, 28f, true, ink)
        // 行3：旺衰/宫支/十二长生 + 建除/星宿竖排
        drawLabel(canvas, wsText, 0.1439f, 0.4090f, 22f, true, wsColor)
        drawLabel(canvas, art.branch, 0.1632f, 0.4965f, 38f, true, ink)
        drawLabel(canvas, art.changSheng, 0.1421f, 0.5780f, 23f, false, gray)
        if (art.jianChu.isNotEmpty()) drawLabel(canvas, art.jianChu.substring(0, 1), 0.3105f, 0.4539f, 29f, false, gray)
        if (art.xiu.isNotEmpty()) drawLabel(canvas, art.xiu.substring(0, 1), 0.3105f, 0.5307f, 29f, false, gray)
        // 六亲列：已选中某宫时，六亲在上、红字（自身/红色六亲）在下；未选中时六亲居中并与对/身并排
        if (anySelected) {
            drawLabel(canvas, art.liuQin, 0.7684f, 0.4397f, 38f, true, ink)
            drawLabel(canvas, art.redLabel, 0.7719f, 0.5626f, 38f, true, red)
        } else {
            drawLabel(canvas, art.liuQin, 0.7684f, 0.5200f, 38f, true, ink)
            val m = art.mark
            if (m.isNotEmpty()) {
                val parts = m.split("\n")
                if (parts.size >= 2) {
                    drawLabel(canvas, parts[0], 0.5200f, 0.4728f, 38f, true, red)
                    drawLabel(canvas, parts[1], 0.5200f, 0.5674f, 38f, true, red)
                } else {
                    drawLabel(canvas, parts[0], 0.5200f, 0.5200f, 38f, true, red)
                }
            }
        }
        // 卦象
        drawLabel(canvas, "${art.gua}→${art.gua64}", 0.4965f, 0.7281f, 28f, true, mid)
        // 底部：地支组/十二宫 + 宫名 + 六神象意/六神
        drawLabel(canvas, art.placeBranch, 0.1316f, 0.8191f, 23f, false, gray)
        drawLabel(canvas, art.shen12, 0.1965f, 0.8913f, 28f, false, gray)
        drawLabel(canvas, art.name, 0.5018f, 0.8771f, 41f, true, cellNameColor(art.name, dim))
        drawLabel(canvas, art.liuShenYi, 0.8404f, 0.8274f, 18f, false, gray)
        drawLabel(canvas, art.liuShen, 0.8000f, 0.8913f, 28f, false, gray)
    }
}

private class JiangAdvResultView(
    context: Context,
    private val db: FortuneDb,
    private val cast: JiangAdvCast,
    private val onRecast: () -> Unit
) : FrameLayout(context) {

    private var chart = cast.chart
    /** 当前时支（自选地支后随之变化） */
    private var curBranch = cast.branch
    /** 占问内容 */
    private var question = ""
    private var paletteIndex = 0
    /** 初始为白盘（参照原版首屏），点击色块后才应用所选底色 */
    private var paletteApplied = false
    private var favorite = true
    private var advanced = cast.advanced
    /** 当前点击选中的宫位，-1 表示未选中（初始态仅显示固定的红「对」/ 红「身」） */
    private var selectedIndex = -1
    /** 底部十二支滚轮当前地支：默认取日支六冲（日破），拨动时作月令重算旺衰 */
    private var wheelBranch = run {
        val dz = chart.pillars.day.lastOrNull()?.toString() ?: "子"
        val i = XinLiuRen.DIZHI.indexOf(dz)
        XinLiuRen.DIZHI[((if (i < 0) 0 else i) + 6) % 12]
    }

    private fun dp(v: Int): Int = context.dp(v)
    private fun newText(text: CharSequence, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
        context.newText(text, sizeSp, color, bold)

    private var titleView: TextView? = null
    private var panelHost: LinearLayout? = null
    private var branchValueView: TextView? = null
    private var modeValueView: TextView? = null
    private var questionView: TextView? = null
    private var questionRow: LinearLayout? = null
    private var questionEditing = false
    /** 自选地支是否已被用户改过（未改时显示「-」） */
    private var branchPicked = false
    /** 用户真实输入的报数（-1 = 未填；未填时起课内部回退农历日，但显示仍为「无」） */
    private var userNumber: Int =
        cast.inputNumber.trim().toIntOrNull()?.takeIf { it in 1..999 } ?: -1
    private var numValueView: TextView? = null
    private val swatchMarkers = ArrayList<TextView>()
    private var heartView: HeartView? = null
    /** 每宫旺衰文本视图，用于滚轮拨动时原地刷新 */
    private val liveCells = HashMap<Int, WsCell>()

    init {
        setBackgroundColor(C_BG_RESULT)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(C_BG_RESULT)
        }
        addView(root, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        // 固定顶栏：返回箭头 + 标题 + 切换
        val appbar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(4), dp(6), dp(2), dp(6))
        }
        val btnBack = GlyphView(context, ICON_BACK, 0xFF4A4A4A.toInt())
        btnBack.setOnClickListener { onRecast() }
        appbar.addView(btnBack)
        titleView = newText(if (advanced) "高级排盘" else "起课结果", 21f, C_INK, bold = true).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        appbar.addView(
            titleView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) }
        )
        val btnSwitch = newText("切换", 15f, 0xFF333333.toInt()).apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
            setOnClickListener {
                advanced = !advanced
                titleView?.text = if (advanced) "高级排盘" else "起课结果"
                rebuildPanel()
            }
        }
        appbar.addView(btnSwitch)
        root.addView(appbar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(C_BG_RESULT)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(24))
        }
        scroll.addView(content, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        panelHost = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        content.addView(panelHost, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        // 底部紫色胶囊按钮（保存到存档 / 重新起课）
        val btnRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val btnSave = newText("保存到存档", 16f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = roundedBg(C_BTN, 24)
            isClickable = true
            setOnClickListener { saveToArchive() }
        }
        val btnAgain = newText("重新起课", 16f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = roundedBg(C_BTN, 24)
            isClickable = true
            setOnClickListener { onRecast() }
        }
        btnRow.addView(btnSave, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) })
        btnRow.addView(btnAgain, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) })
        content.addView(btnRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) })

        rebuildPanel()

        val baseBottom = content.paddingBottom
        val applier: (WindowInsetsCompat) -> Unit = { insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val top = dp(6) + bars.top
            if (appbar.paddingTop != top) {
                appbar.setPadding(appbar.paddingLeft, top, appbar.paddingRight, dp(6))
            }
            val bottom = baseBottom + maxOf(bars.bottom, ime.bottom)
            if (content.paddingBottom != bottom) {
                content.setPadding(content.paddingLeft, content.paddingTop, content.paddingRight, bottom)
            }
        }
        applyInsetsOnce(applier)
        reapplyInsetsOnAttach(applier)
    }

    private fun currentPalette(): BoardPalette = if (paletteApplied) PALETTES[paletteIndex] else WHITE_PALETTE

    private fun refreshPalette() {
        rebuildPanel()
    }

    // ---------- 十二支滚轮联动：仅旺衰随月令变化，十二长生为盘面固定值 ----------

    private fun wsAt(c: XinLiuRen.Palace): String = XinLiuRen.wangShuaiOf(wheelBranch, c.branch)

    private fun onWheelChanged(branch: String) {
        if (branch == wheelBranch) return
        wheelBranch = branch
        liveCells.forEach { (idx, cell) -> cell.setWangShuai(wsAt(chart.palaces[idx])) }
    }

    /** 以选中宫地支五行为「我」，推算其余宫的红字六亲 */
    private fun redLiuQinOf(otherBranch: String): String {
        val me = branchWuXing(chart.palaces[selectedIndex].branch)
        val other = branchWuXing(otherBranch)
        return when {
            me == other -> "兄弟"
            (me == "木" && other == "火") || (me == "火" && other == "土") ||
                (me == "土" && other == "金") || (me == "金" && other == "水") ||
                (me == "水" && other == "木") -> "子孙"
            (me == "木" && other == "土") || (me == "土" && other == "水") ||
                (me == "水" && other == "火") || (me == "火" && other == "金") ||
                (me == "金" && other == "木") -> "妻财"
            (other == "木" && me == "火") || (other == "火" && me == "土") ||
                (other == "土" && me == "金") || (other == "金" && me == "水") ||
                (other == "水" && me == "木") -> "父母"
            else -> "官鬼"
        }
    }

    private fun branchWuXing(zhi: String): String = when (zhi) {
        "寅", "卯" -> "木"
        "巳", "午" -> "火"
        "申", "酉" -> "金"
        "亥", "子" -> "水"
        else -> "土"
    }

    private fun selectPalace(idx: Int) {
        selectedIndex = if (selectedIndex == idx) -1 else idx
        rebuildPanel()
    }

    private fun rebuildPanel() {
        val host = panelHost ?: return
        host.removeAllViews()
        liveCells.clear()
        val panel = buildPanel(currentPalette())
        host.addView(panel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    // ---------- 盘面构建（原版布局 1:1） ----------

    private fun buildPanel(p: BoardPalette): LinearLayout {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = roundedBg(p.bg, 10)
        }
        panel.addView(if (advanced) buildHeader(p) else buildPlainHeader(p))
        panel.addView(
            buildGrid(p),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
        )
        panel.addView(
            buildSwatchRow(),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )
        if (advanced) {
            panel.addView(
                buildCapRow(p),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(6) }
            )
        }
        return panel
    }

    private fun buildHeader(p: BoardPalette): LinearLayout {
        val ink = if (p.dark) 0xFFF2F0F5.toInt() else C_INK
        val gray = if (p.dark) 0xFFC2BDCB.toInt() else C_GRAY
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = roundedBg(p.bg, 10, if (p.dark) 0xFFA5A0B0.toInt() else C_LINE, dp(2))
        }

        // 第一行：阳历 + 节气
        val line1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        line1.addView(newText("阳历: ", 13f, gray))
        line1.addView(
            newText(
                String.format(Locale.CHINA, "%04d/%02d/%02d %02d:%02d", cast.year, cast.month, cast.day, cast.hour, cast.minute),
                14f, ink
            )
        )
        line1.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        val qiText = SolarTerm.rangeAt(
            LocalDateTime.of(cast.year, cast.month, cast.day, cast.hour, cast.minute)
        )?.let { "${it.from.name} ~ ${it.to.name}" } ?: "—"
        line1.addView(newText("节气: ", 13f, gray))
        line1.addView(newText(qiText, 14f, if (p.dark) 0xFFB8C4FF.toInt() else C_QIJIE))
        card.addView(line1)

        // 第二行：阴历 + 报数
        val line2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        line2.addView(newText("阴历: ", 13f, gray))
        line2.addView(newText(chart.lunarText, 14f, ink))
        line2.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        line2.addView(newText("报数: ", 13f, gray))
        numValueView = newText(if (userNumber > 0) userNumber.toString() else "-", 14f, ink).apply {
            isClickable = true
            setOnClickListener { showNumberEdit() }
        }
        line2.addView(numValueView)
        card.addView(line2, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(5) })

        // 分隔线
        card.addView(
            View(context).apply { setBackgroundColor(if (p.dark) 0xFF55505E.toInt() else C_CARD_DIV) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply { topMargin = dp(8) }
        )

        // 四柱 + 旬空 + 藏干
        val pillarList = arrayOf(chart.pillars.year, chart.pillars.month, chart.pillars.day, chart.pillars.hour)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        pillarList.forEach { gz ->
            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            val pv = newText(coloredGz(gz, p.dark), 24f, ink, bold = true).apply { gravity = Gravity.CENTER }
            col.addView(pv)
            if (gz.length >= 2) {
                val kv = newText(coloredKong(XinLiuRen.xunKongOf(gz), p.dark), 11.5f, ink, bold = true).apply {
                    gravity = Gravity.CENTER
                }
                col.addView(kv, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(1) })
            }
            if (advanced && gz.length >= 2) {
                val cg = CANG_GAN_UI[gz.substring(1, 2)] ?: ""
                val cv = newText(coloredGanList(cg, p.dark), 12f, ink).apply { gravity = Gravity.CENTER }
                col.addView(cv, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(1) })
            }
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        return card
    }

    private fun buildGrid(p: BoardPalette): FrameLayout {
        val box = FrameLayout(context).apply {
            background = roundedBg(p.bg, 4)
            clipToOutline = true
        }
        val inner = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val rowH = dp(if (advanced) 138 else 140)
        val divColor = when {
            p.dark -> 0xFF55505E.toInt()
            advanced -> C_GRID_DIV
            else -> 0xFFCCCCCC.toInt()
        }
        val rows = listOf(
            DISPLAY_ORDER.copyOfRange(0, 3).toList(),
            DISPLAY_ORDER.copyOfRange(3, 6).toList()
        )
        rows.forEachIndexed { ri, idxs ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            idxs.forEachIndexed { ci, idx ->
                if (ci > 0) {
                    row.addView(
                        View(context).apply { setBackgroundColor(divColor) },
                        LinearLayout.LayoutParams(dp(1), LinearLayout.LayoutParams.MATCH_PARENT)
                    )
                }
                val cell = if (advanced) buildCell(idx, p) else buildPlainCell(idx, p)
                row.addView(
                    cell,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                )
            }
            inner.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, rowH
            ))
            if (ri == 0) {
                inner.addView(
                    View(context).apply { setBackgroundColor(divColor) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                )
            }
        }
        box.addView(inner, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        // 外框描边用 foreground 画在最上层；不能用 MATCH_PARENT 子 View（会把 wrap_content 容器撑满整屏）
        box.foreground = roundedBg(
            Color.TRANSPARENT, 4,
            if (p.dark) 0xFFA5A0B0.toInt() else C_GRID_BORDER,
            context.dpf(1.2f).toInt().coerceAtLeast(1)
        )
        return box
    }

    /** 普通盘头部：阳历/节气、阴历/起课模式、自选地支/报数、占问 + 四柱/旬空/藏干（按原版普通排盘图2） */
    private fun buildPlainHeader(p: BoardPalette): LinearLayout {
        val labelC = if (p.dark) 0xFFC2BDCB.toInt() else P_LABEL
        val valueC = if (p.dark) 0xFFF2F0F5.toInt() else P_VALUE
        val qiC = if (p.dark) 0xFFB8C4FF.toInt() else P_QIJIE
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = roundedBg(p.bg, 10, if (p.dark) 0xFFA5A0B0.toInt() else C_LINE, dp(2))
        }
        fun labelRow(
            left: String, lValue: CharSequence,
            right: String? = null, rValue: CharSequence? = null, rColor: Int? = null
        ): LinearLayout {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(newText(left, 13.5f, labelC))
            row.addView(newText(lValue, 14f, valueC, bold = true))
            row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            if (right != null) {
                row.addView(newText(right, 13.5f, labelC))
                row.addView(newText(rValue ?: "", 14f, rColor ?: valueC, bold = true))
            }
            return row
        }
        card.addView(labelRow(
            "阳历: ",
            String.format(Locale.CHINA, "%04d/%02d/%02d %02d:%02d", cast.year, cast.month, cast.day, cast.hour, cast.minute),
            "节气: ",
            SolarTerm.rangeAt(
                LocalDateTime.of(cast.year, cast.month, cast.day, cast.hour, cast.minute)
            )?.let { "${it.from.name} ~ ${it.to.name}" } ?: "—",
            qiC
        ))
        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row2.addView(newText("阴历: ", 13.5f, labelC))
        row2.addView(newText(chart.lunarText, 14f, valueC, bold = true))
        row2.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        row2.addView(newText("起课模式: ", 13.5f, labelC))
        modeValueView = newText(modeLabel(), 14f, valueC, bold = true)
        row2.addView(modeValueView)
        card.addView(row2, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(5) })
        // 自选地支 + ▼（点击弹出选择）/ 报数
        val row3 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row3.addView(newText("自选地支: ", 13.5f, labelC))
        val branchPick = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(dp(2), dp(8), dp(8), dp(8))
            setOnClickListener { showBranchPicker() }
        }
        branchValueView = newText(if (branchPicked) curBranch else "-", 14f, valueC, bold = true)
        branchPick.addView(branchValueView)
        branchPick.addView(newText(" ▼", 11f, labelC))
        row3.addView(branchPick)
        row3.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        row3.addView(newText("报数: ", 13.5f, labelC))
        numValueView = newText(if (userNumber > 0) userNumber.toString() else "无", 14f, valueC, bold = true).apply {
            isClickable = true
            setOnClickListener { showNumberEdit() }
        }
        row3.addView(numValueView)
        card.addView(row3, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        // 占问 + 铅笔 + 下划线（点击原位展开输入框，原版交互）
        val row4 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
        }
        questionRow = row4
        row4.addView(newText("占问: ", 13.5f, labelC))
        row4.addView(GlyphView(context, ICON_PENCIL, valueC, 20))
        questionView = newText(question, 13.5f, valueC, bold = true)
        row4.addView(questionView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(6) })
        row4.addView(
            View(context).apply { setBackgroundColor(if (p.dark) 0xFF55505E.toInt() else 0xFF9A96A0.toInt()) },
            LinearLayout.LayoutParams(0, dp(1), 1f).apply { marginStart = dp(4) }
        )
        row4.setOnClickListener {
            if (!questionEditing) {
                questionEditing = true
                showQuestionInline(row4, labelC, valueC, p.bg)
            }
        }
        card.addView(row4, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        // 分隔线
        card.addView(
            View(context).apply { setBackgroundColor(if (p.dark) 0xFF55505E.toInt() else C_CARD_DIV) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply { topMargin = dp(8) }
        )
        // 四柱（逐字五行色） + 旬空 + 藏干
        val pillarList = arrayOf(chart.pillars.year, chart.pillars.month, chart.pillars.day, chart.pillars.hour)
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        pillarList.forEach { gz ->
            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            col.addView(newText("", 20f, valueC, bold = true).apply { text = wxSpan(gz, p.dark) })
            val kong = XinLiuRen.xunKongOf(gz)
            if (kong.isNotEmpty()) {
                val kv = newText("", 13f, valueC, bold = true).apply {
                    val ssb = wxSpan(kong, p.dark)
                    ssb.append("空")
                    val st = ssb.length - 1
                    ssb.setSpan(
                        ForegroundColorSpan(if (p.dark) 0xFFA9A6AC.toInt() else P_LABEL),
                        st, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    ssb.setSpan(AbsoluteSizeSpan(10, true), st, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    text = ssb
                }
                col.addView(kv, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(1) })
            }
            val cg = CANG_GAN_UI[gz.substring(1, 2)] ?: ""
            if (cg.isNotEmpty()) {
                col.addView(
                    newText("", 12.5f, valueC).apply { text = wxSpan(cg, p.dark) },
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(1) }
                )
            }
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        return card
    }

    /** 起课模式文案：时支与按时刻推导的一致 → 日时起课，否则为自选地支 */
    private fun modeLabel(): String =
        if (curBranch == XinLiuRen.DIZHI[((cast.hour + 1) / 2) % 12]) "日时起课" else "自选起课"

    /** 自选地支：重建排盘并刷新盘面 */
    private fun rebranch(b: String) {
        if (b == curBranch) return
        curBranch = b
        branchPicked = true
        chart = XinLiuRen.buildChart(cast.year, cast.month, cast.day, cast.hour, cast.minute, if (userNumber > 0) userNumber else 0, b, "")
        selectedIndex = -1
        branchValueView?.text = b
        modeValueView?.text = modeLabel()
        rebuildPanel()
    }

    private fun showBranchPicker() {
        val items = XinLiuRen.DIZHI
        AlertDialog.Builder(context)
            .setTitle("自选地支")
            .setItems(items) { _, w -> rebranch(items[w]) }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 占问原位输入框（原版：点铅笔后变为圆角输入框） */
    private fun showQuestionInline(row: LinearLayout, labelC: Int, valueC: Int, bg: Int) {
        row.removeAllViews()
        row.isClickable = false
        row.setOnClickListener(null)
        row.addView(newText("占问: ", 13.5f, labelC))
        val input = EditText(context).apply {
            setText(question)
            hint = "输入占问事项"
            setHintTextColor(0xFFA9A6AC.toInt())
            setTextColor(valueC)
            textSize = 13.5f
            setSingleLine(true)
            includeFontPadding = false
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = roundedBg(bg, 8, C_LINE, dp(1))
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(sq: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(sq: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(sq: android.text.Editable?) {
                question = sq?.toString()?.trim() ?: ""
            }
        })
        row.addView(input, LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginStart = dp(4) })
        input.post {
            input.requestFocus()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.showSoftInput(input, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
    }

    /** 点击报数：弹窗修改起课数字并重排 */
    private fun showNumberEdit() {
        val input = EditText(context).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(3))
            hint = "请输入 1-999，留空则使用农历日"
            setHintTextColor(0xFFA9A6AC.toInt())
            setSingleLine(true)
            setText(if (userNumber > 0) userNumber.toString() else "")
            setTextColor(P_VALUE)
        }
        val box = FrameLayout(context).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        box.addView(
            input,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        AlertDialog.Builder(context)
            .setTitle("报数")
            .setView(box)
            .setPositiveButton("确定") { _, _ ->
                val raw = input.text.toString().trim()
                val num = if (raw.isEmpty()) 0 else (raw.toIntOrNull() ?: -1)
                if (raw.isNotEmpty() && (num < 1 || num > 999)) {
                    Toast.makeText(context, "请输入 1-999 之间的数字", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                userNumber = if (raw.isEmpty()) -1 else num
                chart = XinLiuRen.buildChart(cast.year, cast.month, cast.day, cast.hour, cast.minute, if (userNumber > 0) userNumber else 0, curBranch, "")
                selectedIndex = -1
                rebuildPanel()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 按五行给每个字着色（普通盘配色） */
    private fun wxSpan(s: String, dark: Boolean): SpannableStringBuilder {
        val ssb = SpannableStringBuilder(s)
        s.forEachIndexed { i, ch ->
            val wx = charWuXing(ch)
            if (wx.isNotEmpty()) {
                ssb.setSpan(ForegroundColorSpan(plainWxColor(wx, dark)), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return ssb
    }

    private fun charWuXing(ch: Char): String = when (ch) {
        '甲', '乙' -> "木"
        '丙', '丁' -> "火"
        '戊', '己' -> "土"
        '庚', '辛' -> "金"
        '壬', '癸' -> "水"
        else -> branchWuXing(ch.toString())
    }

    /** 普通盘九星显示：芮土→土星 / 心金→金星 … 天空不变 */
    private fun plainStar(star: String): String = when (star.lastOrNull()) {
        '木' -> "木星"; '火' -> "火星"; '土' -> "土星"; '金' -> "金星"; '水' -> "水星"
        else -> "天空"
    }

    private fun buildPlainCell(idx: Int, p: BoardPalette): PlainCellView {
        val c = chart.palaces[idx]
        val isSel = idx == selectedIndex
        val isDui = idx == chart.startIndex
        val isShen = idx == chart.bodyIndex
        val anySel = selectedIndex >= 0
        val marker = when {
            isDui && isShen -> "对身"
            isDui -> "对"
            isShen -> "身"
            else -> ""
        }
        val redLabel = when {
            !anySel -> ""
            isSel -> "自身"
            else -> redLiuQinOf(c.branch)
        }
        val cell = PlainCellView(
            context,
            beast = c.beast,
            star = plainStar(c.star),
            ws = wsAt(c),
            branch = c.branch,
            changSheng = c.changSheng,
            liuQin = c.liuQin,
            mark = marker,
            name = c.name,
            liuShen = c.liuShen,
            redLabel = redLabel,
            dark = p.dark,
            selected = isSel,
            anySelected = anySel
        )
        cell.setOnClickListener { selectPalace(idx) }
        liveCells[idx] = cell
        return cell
    }

    private fun buildCell(idx: Int, p: BoardPalette): PalaceCellView {
        val c = chart.palaces[idx]
        val isSel = idx == selectedIndex
        val isDui = idx == chart.startIndex
        val isShen = idx == chart.bodyIndex
        val anySel = selectedIndex >= 0
        val marker = when {
            isDui && isShen -> "对\n身"
            isDui -> "对"
            isShen -> "身"
            else -> ""
        }
        val redLabel = when {
            !anySel -> ""
            isSel -> "自身"
            else -> redLiuQinOf(c.branch)
        }
        val art = CellArt(
            beast = c.beast, beastYi = c.beastYi, naYin = c.naYin, star = c.star,
            starGan = c.starGan, stem = c.stem, relation = c.relation,
            wangShuai = wsAt(c), changSheng = c.changSheng, branch = c.branch,
            jianChu = c.jianChu, xiu = c.xiu, gua = c.gua, gua64 = c.gua64,
            placeBranch = c.placeBranch, shen12 = c.shen12, name = c.name,
            liuShenYi = c.liuShenYi, liuShen = c.liuShen, liuQin = c.liuQin,
            mark = marker, redLabel = redLabel
        )
        val cell = PalaceCellView(context, art, p.dark, isSel, anySel)
        cell.setOnClickListener { selectPalace(idx) }
        liveCells[idx] = cell
        return cell
    }

    private fun buildSwatchRow(): LinearLayout {
        swatchMarkers.clear()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        PALETTES.forEachIndexed { i, pal ->
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                setOnClickListener {
                    paletteIndex = i
                    paletteApplied = true
                    refreshPalette()
                }
            }
            val block = View(context).apply {
                background = roundedBg(pal.bg, 2)
            }
            item.addView(block, LinearLayout.LayoutParams(dp(22), dp(16)))
            val marker = newText("▼", 8f, C_ACCENT_RED).apply {
                gravity = Gravity.CENTER
                visibility = if (i == paletteIndex) View.VISIBLE else View.INVISIBLE
            }
            swatchMarkers.add(marker)
            item.addView(marker, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(1) })
            row.addView(item, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(5) })
        }
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        val heart = HeartView(context, 26).apply {
            filled = favorite
            setOnClickListener {
                favorite = !favorite
                filled = favorite
            }
        }
        heartView = heart
        row.addView(heart)
        return row
    }

    private fun buildCapRow(p: BoardPalette): LinearLayout {
        val ink = if (p.dark) 0xFFF2F0F5.toInt() else C_INK
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val left = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        left.addView(newText(chart.pillars.text, 17f, ink, bold = true))
        left.addView(
            newText("${cast.year}年${cast.month}月${cast.day}日${cast.hour}时 起课", 15.5f, ink, bold = true),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        )
        row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (advanced) {
            val wheel = BranchWheelView(
                context, wheelBranch, ink,
                if (p.dark) 0xFF8A8595.toInt() else 0xFFBFBFBF.toInt(),
                if (p.dark) 0xFFA5A0B0.toInt() else 0xFF555555.toInt()
            ) { branch -> onWheelChanged(branch) }
            row.addView(wheel, LinearLayout.LayoutParams(dp(44), dp(84)).apply { marginStart = dp(6) })
        }
        return row
    }

    // ---------- 保存到存档（写入卦账） ----------

    private fun archiveFace(): String {
        val sb = StringBuilder()
        sb.append("【江氏小六壬 · ${if (advanced) "高级盘" else "普通盘"}】\n")
        sb.append("阳历：").append(
            String.format(Locale.CHINA, "%04d-%02d-%02d %02d:%02d", cast.year, cast.month, cast.day, cast.hour, cast.minute)
        ).append("\n")
        sb.append("农历：").append(chart.lunarText).append("\n")
        sb.append("报数：").append(if (userNumber > 0) userNumber.toString() else "-").append("\n")
        sb.append("四柱：").append(chart.pillars.text).append("\n")
        sb.append("日空：").append(chart.xunKongList.joinToString("")).append("\n")
        sb.append("起课数：").append(chart.number)
            .append("　时支：").append(chart.branch)
            .append("　时干：").append(chart.timeGan).append("\n")
        sb.append("对宫：").append(XinLiuRen.PALACES[chart.startIndex])
            .append("　身宫：").append(XinLiuRen.PALACES[chart.bodyIndex]).append("\n")
        if (advanced) sb.append("月建：").append(wheelBranch).append("月\n")
        sb.append("\n")
        val rows = listOf(
            DISPLAY_ORDER.copyOfRange(0, 3).toList(),
            DISPLAY_ORDER.copyOfRange(3, 6).toList()
        )
        for (row in rows) {
            sb.append(row.joinToString(" ｜ ") { idx ->
                val c = chart.palaces[idx]
                "[${c.name}${c.mark.trim()}] ${c.beast} ${c.liuShen} ${c.star}(${c.starGan}) " +
                    "${c.stem}${c.branch} ${c.liuQin} 藏${c.cangGan} ${c.naYin} ${c.xiu}宿 " +
                    "${c.jianChu} ${c.gua}→${c.gua64} ${wsAt(c)} ${c.changSheng}"
            }).append("\n")
        }
        return sb.toString()
    }

    private fun saveToArchive() {
        try {
            val createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            val mode = if (advanced) "江氏小六壬·高级盘" else "江氏小六壬·普通盘"
            val title = "江氏小六壬 · ${chart.pillars.text}"
            val seal = "${chart.pillars.text} · 对宫${XinLiuRen.PALACES[chart.startIndex]} · 身宫${XinLiuRen.PALACES[chart.bodyIndex]}"
            db.insert(createdAt, title, "jiangxiaoliuren", mode, archiveFace(), seal)
            Toast.makeText(context, "已存入卦账", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "保存失败：${e.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
        }
    }
}
