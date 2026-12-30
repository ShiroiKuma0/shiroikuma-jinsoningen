/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the house tab bar.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.Context
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.graphics.ColorUtils
import com.looker.droidify.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tabs in the house style: one border line runs along the bottom, turns up the left side of the
 * active tab, along its top, slants down on its right and runs on. The tabs behind are lower and
 * weaker; nothing is filled. These tabs are fixed by the app, so a tap is all they answer.
 */
class JinsoningenTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : HorizontalScrollView(context, attrs), JinsoningenThemed {

    class Tab(val label: String, @param:DrawableRes val icon: Int, val color: ColorRole)

    var onSelect: ((Int) -> Unit)? = null

    var tabs: List<Tab> = emptyList()
        set(value) {
            field = value
            applyHouseLook()
        }

    var selected = 0
        set(value) {
            if (field == value) return
            field = value
            applyHouseLook()
        }

    private val row = Row(context)
    private val density = resources.displayMetrics.density
    private val markPaint = Paint()
    private var downX = 0f
    private var downY = 0f

    init {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
        addView(row, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
    }

    override fun applyHouseLook() {
        val look = FilterLook(context)
        row.build(look)
        // Not before it is laid out: the active tab has no place yet.
        post {
            row.getChildAt(selected)?.let { smoothScrollTo((it.left - width / 4).coerceAtLeast(0), 0) }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // 42 dp around the settled 15 sp label; a larger label makes the whole bar higher.
        val label = FilterLook(context).px(Measure.TAB_TEXT)
        val height = maxOf(BAR * density, label * 1.5f + 18 * density).roundToInt()
        super.onMeasure(
            widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
    }

    /** While the row is wider than the screen, a sideways swipe on it is its own. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val scrolls = canScrollHorizontally(1) || canScrollHorizontally(-1)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                if (scrolls) parent?.requestDisallowInterceptTouchEvent(true)
            }

            MotionEvent.ACTION_MOVE -> {
                val dy = abs(event.y - downY)
                if (scrolls && dy > abs(event.x - downX) && dy > 8 * density) {
                    parent?.requestDisallowInterceptTouchEvent(false)
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    /** ‹ and › where tabs are hidden, on a strip that fades into the tabs. */
    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (canScrollHorizontally(-1)) drawMark(canvas, atStart = true)
        if (canScrollHorizontally(1)) drawMark(canvas, atStart = false)
    }

    private fun drawMark(canvas: Canvas, atStart: Boolean) {
        val look = FilterLook(context)
        val strip = MARK * density
        val left = scrollX + if (atStart) 0f else width - strip
        val clear = ColorUtils.setAlphaComponent(look.ground, 0)
        markPaint.shader = LinearGradient(
            left, 0f, left + strip, 0f,
            if (atStart) intArrayOf(look.ground, look.ground, clear) else intArrayOf(clear, look.ground, look.ground),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, 0f, left + strip, height - 2 * density, markPaint)
        val side = (18 * density).toInt()
        val x = (if (atStart) left else left + strip - side).toInt()
        val y = (height - side) / 2
        look.icon(R.drawable.ic_fl_chevron_right, look.color(ColorRole.TAB_LABEL))?.run {
            setBounds(x, y, x + side, y + side)
            canvas.save()
            if (atStart) canvas.scale(-1f, 1f, x + side / 2f, 0f)
            draw(canvas)
            canvas.restore()
        }
    }

    private inner class Row(context: Context) : LinearLayout(context) {
        private val slant = SLANT * resources.displayMetrics.density
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * resources.displayMetrics.density
            pathEffect = CornerPathEffect(8 * resources.displayMetrics.density)
        }
        private var frame = 0
        private val path = Path()

        init {
            gravity = Gravity.BOTTOM
            setWillNotDraw(false)
            setPaddingRelative((8 * resources.displayMetrics.density).toInt(), 0, 0, 0)
        }

        fun build(look: FilterLook) {
            frame = look.color(ColorRole.TAB_FRAME)
            removeAllViews()
            tabs.forEachIndexed { index, tab ->
                val active = index == selected
                val label = TextView(context).apply {
                    text = tab.label
                    typeface = if (active) look.bold else look.regular
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.TAB_TEXT))
                    setTextColor(look.color(if (active) ColorRole.TAB_LABEL else ColorRole.TAB_DIM))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    maxWidth = look.dp(200f)
                    gravity = Gravity.CENTER_VERTICAL
                    setPaddingRelative(look.dp(12f), 0, look.dp(8f), 0)
                    val ink = look.color(tab.color)
                    look.lead(this, tab.icon, if (active) ink else dimmed(ink, BEHIND_ICON))
                    isSelected = active
                    setOnClickListener { onSelect?.invoke(index) }
                }
                val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
                params.topMargin = look.dp(if (active) 4f else 8f)
                params.marginEnd = slant.toInt()
                addView(label, params)
            }
            invalidate()
        }

        private fun dimmed(ink: Int, share: Float) =
            ColorUtils.setAlphaComponent(ink, (255 * share).roundToInt())

        private fun shoulder(tab: View, bottom: Float) {
            val top = tab.top + line.strokeWidth / 2
            // The slant falls away from where the label starts, also right to left.
            val mirrored = layoutDirection == View.LAYOUT_DIRECTION_RTL
            val left = tab.left.toFloat()
            val right = tab.right.toFloat()
            path.lineTo(if (mirrored) left - slant else left, bottom)
            path.lineTo(left, top)
            path.lineTo(right, top)
            path.lineTo(if (mirrored) right else right + slant, bottom)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val bottom = height - line.strokeWidth / 2
            line.color = dimmed(frame, BEHIND_FRAME)
            for (index in 0..<childCount) {
                if (index == selected) continue
                val tab = getChildAt(index)
                path.rewind()
                path.moveTo(tab.left.toFloat() - if (layoutDirection == View.LAYOUT_DIRECTION_RTL) slant else 0f, bottom)
                shoulder(tab, bottom)
                canvas.drawPath(path, line)
            }
            line.color = frame
            path.rewind()
            path.moveTo(0f, bottom)
            getChildAt(selected)?.let { shoulder(it, bottom) }
            path.lineTo(width.toFloat(), bottom)
            canvas.drawPath(path, line)
        }
    }

    private companion object {
        const val BAR = 42
        const val SLANT = 10
        const val MARK = 32
        const val BEHIND_FRAME = 0.65f
        const val BEHIND_ICON = 0.88f
    }
}
