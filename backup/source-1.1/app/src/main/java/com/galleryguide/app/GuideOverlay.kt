package com.galleryguide.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val ORANGE = 0xFFE8590C.toInt()
private const val RED = 0xFFE00000.toInt()
/** 거의 까맣게. 위치를 가늠할 수 있도록 아주 조금만 비칩니다. */
private const val BLACK_SHADE = 0xE6000000.toInt()
private const val NAVY = 0xFF12355B.toInt()
private const val CREAM = 0xFFFFF8E7.toInt()

/** 눌러야 할 곳을 테두리와 화살표로 알리고, 필요하면 나머지를 어둡게 합니다. 터치는 갤러리로 전달됩니다. */
private class SpotlightView(context: Context) : View(context) {
    var result: GuideResult? = null
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val dim = Paint().apply { color = BLACK_SHADE }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RED
        style = Paint.Style.STROKE
        strokeWidth = 6 * density
    }
    private val arrowOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 18 * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val arrow = Paint(arrowOutline).apply {
        color = RED
        strokeWidth = 11 * density
    }
    private val location = IntArray(2)

    override fun onDraw(canvas: Canvas) {
        val current = result ?: return
        if (current.targets.isEmpty()) return
        // 화면 좌표를 이 창의 좌표로 바꿉니다.
        getLocationOnScreen(location)
        fun toView(area: Area, margin: Float) = RectF(
            area.left - location[0].toFloat(), area.top - location[1].toFloat(),
            area.right - location[0].toFloat(), area.bottom - location[1].toFloat(),
        ).apply { inset(-margin, -margin) }

        val radius = 16 * density
        val holes = current.targets.map { toView(it, 6 * density) }

        // 눌러야 할 단추(와 입력에 필요한 곳)만 남기고 까맣게 덮습니다.
        // 겹치는 곳이 다시 어두워지지 않도록 남길 곳을 잘라낸 뒤 칠합니다.
        val shade = Path().apply { addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW) }
        (holes + current.open.map { toView(it, 6 * density) }).forEach { opening ->
            val cut = Path().apply { addRoundRect(opening, radius, radius, Path.Direction.CW) }
            shade.op(cut, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(shade, dim)

        val wave = sin(SystemClock.uptimeMillis() / 250.0).toFloat()
        // 화살표가 있는 단추 하나일 때만 테두리를 키웠다 줄여 눈에 띄게 합니다.
        // 나란히 붙은 단추는 테두리가 서로 덮지 않도록 그대로 둡니다.
        val grow = if (current.stage.arrow) (wave + 1) * 3 * density else 0f
        holes.forEach { hole ->
            canvas.drawRoundRect(RectF(hole).apply { inset(-grow, -grow) }, radius + grow, radius + grow, ring)
        }

        if (current.stage.arrow) drawArrow(canvas, holes.first(), wave * 6 * density)
        postInvalidateDelayed(32)
    }

    /** 화면 가운데 쪽에서 대상을 향하는 화살표 */
    private fun drawArrow(canvas: Canvas, hole: RectF, bounce: Float) {
        val below = hole.centerY() < height / 2f
        val direction = if (below) 1 else -1
        val side = if (hole.centerX() > width / 2f) -1 else 1
        val tipX = hole.centerX()
        val tipY = (if (below) hole.bottom else hole.top) + direction * (22 * density + bounce)
        val startX = tipX + side * 80 * density
        val startY = tipY + direction * 110 * density

        val angle = atan2(tipY - startY, tipX - startX).toDouble()
        val head = 34 * density
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(tipX, tipY)
            for (turn in listOf(PI * 0.8, -PI * 0.8)) {
                moveTo(tipX, tipY)
                lineTo(tipX + head * cos(angle + turn).toFloat(), tipY + head * sin(angle + turn).toFloat())
            }
        }
        canvas.drawPath(path, arrowOutline)
        canvas.drawPath(path, arrow)
    }
}

/** 다른 앱 위에 띄우는 포커스 효과와 설명창 (접근성 서비스에서만 사용) */
class GuideOverlay(
    private val context: Context,
    private val voice: Voice,
    private val onRestart: () -> Unit,
    private val onDone: () -> Unit,
    private val onNext: (Route) -> Unit,
    private val onClose: () -> Unit,
) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val spotlight = SpotlightView(context)
    private var shown = false
    private var shownResult: GuideResult? = null

    /** 설명창이 가려서는 안 되는 곳을 덮을 때 사용자가 위아래를 바꿀 수 있습니다. */
    private var flipped = false
    private var atTop = false

    /** 설명창을 화면 아래에서 띄울 거리(px) */
    private var aboveTarget = 0

    private val messageView = TextView(context).apply {
        textSize = 22f
        setTextColor(0xFF111111.toInt())
        typeface = Typeface.DEFAULT_BOLD
    }
    private val voiceButton = button("") { toggleVoice() }
    private val compactVoiceButton = button("") { toggleVoice() }
    private val restartButton = button("처음부터") { onRestart() }
    private val voiceRow = row(voiceButton, button("다시 듣기") { shownResult?.let { voice.speak(it.stage.message) } })
    private val doneRow = row(button("다 넣었어요") { onDone() })

    /** 사진을 넣은 뒤 다음 할 일을 고르는 단추 */
    private val nextChoices = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(row(button(Route.EXISTING_ALBUM.label) { onNext(Route.EXISTING_ALBUM) }))
        addView(row(button(Route.NEW_ALBUM.label) { onNext(Route.NEW_ALBUM) }))
        addView(row(button("그만하기") { onClose() }))
    }
    private val controlRow = row(
        restartButton,
        compactVoiceButton,
        button("창 옮기기") {
            flipped = !flipped
            placeCard()
        },
        button("끝내기") { onClose() },
    )
    private val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(CREAM).apply { setStroke(dp(4), ORANGE) }
        setPadding(dp(14), dp(12), dp(14), dp(10))
        addView(messageView)
        addView(voiceRow)
        addView(nextChoices)
        addView(doneRow)
        addView(controlRow)
    }

    private val spotlightParams = params(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }
    private val cardParams = params(WindowManager.LayoutParams.WRAP_CONTENT, 0).apply { gravity = Gravity.BOTTOM }

    fun show(result: GuideResult) {
        val changed = result.stage != shownResult?.stage
        if (shown && result == shownResult) return
        if (changed) flipped = false
        shownResult = result
        messageView.text = result.stage.message
        spotlight.result = result
        updateVoiceLabel()

        // 작은 설명창: 위쪽 줄을 감추고 '처음부터' 자리에 음성 단추를 둡니다.
        val compact = result.stage.picking
        voiceRow.visibility = if (compact) View.GONE else View.VISIBLE
        restartButton.visibility = if (compact) View.GONE else View.VISIBLE
        compactVoiceButton.visibility = if (compact) View.VISIBLE else View.GONE
        messageView.textSize = if (compact) 19f else 22f
        val asksNext = result.stage == GuideStage.FINISHED
        nextChoices.visibility = if (asksNext) View.VISIBLE else View.GONE
        controlRow.visibility = if (asksNext) View.GONE else View.VISIBLE
        doneRow.visibility = if (result.canFinish) View.VISIBLE else View.GONE

        // 설명창은 눌러야 할 곳(또는 선택 창)의 반대쪽에 둡니다.
        val focus = result.targets.reduceOrNull(Area::union)
        val screenHeight = realHeight()
        // 최근 사진은 보통 위에 있으므로 고르는 동안에는 아래 단추 바로 위에 둡니다.
        aboveTarget = if (compact) {
            // 아래쪽의 누를 곳이나 아래 탭 바로 위. 위치를 모르면 탭 높이만큼 띄웁니다.
            // 오른쪽 위 '완료'처럼 위쪽에 있는 단추는 기준으로 삼지 않습니다.
            val lower = result.targets.firstOrNull { it.centerY > screenHeight / 2 } ?: result.keepClear
            lower?.let { screenHeight - it.top + dp(24) } ?: dp(96)
        } else {
            0
        }
        atTop = when {
            compact -> false
            // 이름을 정할 때는 아래에 키보드가 나오므로 설명창을 위에 둡니다.
            result.stage == GuideStage.NAME -> true
            focus != null -> focus.centerY > screenHeight / 2
            else -> false
        }
        if (!shown) {
            windows.addView(spotlight, spotlightParams)
            windows.addView(card, cardParams)
            shown = true
        }
        placeCard()
        if (changed) voice.speak(result.stage.message)
    }

    fun hide() {
        if (!shown) return
        shown = false
        shownResult = null
        voice.stop()
        windows.removeView(card)
        windows.removeView(spotlight)
    }

    private fun placeCard() {
        val top = atTop != flipped
        cardParams.gravity = if (top) Gravity.TOP else Gravity.BOTTOM
        cardParams.y = if (top) 0 else aboveTarget
        if (shown) windows.updateViewLayout(card, cardParams)
    }

    private fun updateVoiceLabel() {
        val label = if (voice.enabled) "음성 켜짐" else "음성 꺼짐"
        voiceButton.text = label
        compactVoiceButton.text = label
    }

    private fun toggleVoice() {
        voice.toggle()
        updateVoiceLabel()
        shownResult?.let { voice.speak(it.stage.message) }
    }

    @Suppress("DEPRECATION")
    private fun realHeight() = DisplayMetrics().also(windows.defaultDisplay::getRealMetrics).heightPixels

    private fun params(height: Int, extraFlags: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        height,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or extraFlags,
        PixelFormat.TRANSLUCENT,
    )

    private fun dp(value: Int) = (value * density).toInt()

    private fun rounded(fill: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = 14 * density
    }

    private fun button(label: String, onClick: () -> Unit) = Button(context).apply {
        text = label
        textSize = 17f
        isAllCaps = false
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(NAVY)
        minHeight = dp(52)
        setPadding(dp(6), dp(6), dp(6), dp(6))
        setOnClickListener { onClick() }
    }

    private fun row(vararg buttons: Button) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(8), 0, 0)
        buttons.forEach { item ->
            addView(
                item,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    .apply { setMargins(dp(3), 0, dp(3), 0) },
            )
        }
    }
}
