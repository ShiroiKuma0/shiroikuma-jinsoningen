/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the share bar under the search field.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.looker.droidify.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One rounded segment per exclusive state, as wide as its share and in its colour. A tap chooses
 * the state, a tap on the chosen one goes back to “All”, and a held segment says what it is.
 */
internal class JinsoningenShareBar(context: Context) : View(context) {

    var onChoose: ((String?) -> Unit)? = null

    private var states: List<FilterChip> = emptyList()
    private var chosen: String? = null
    private var spans: List<ClosedFloatingPointRange<Float>> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bubble: PopupWindow? = null

    private val gestures = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val state = stateAt(e.x) ?: return false
                choose(state)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                stateAt(e.x)?.let(::showBubble)
            }
        },
    )

    init {
        contentDescription = context.getString(R.string.fl_share_bar)
    }

    fun show(states: List<FilterChip>, chosen: String?) {
        this.states = states
        this.chosen = chosen
        requestLayout()
        invalidate()
    }

    fun choose(state: FilterChip) {
        onChoose?.invoke(state.id.takeIf { it != chosen })
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val look = FilterLook(context)
        // The bar is thin, the finger is not.
        val height = maxOf(look.px(Measure.BAR_CHOSEN) + 2 * look.inset, look.dp(22f).toFloat())
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height.roundToInt())
    }

    override fun onDraw(canvas: Canvas) {
        val look = FilterLook(context)
        val gap = look.dp(4f).toFloat()
        val widths = segmentWidths(
            counts = states.map { it.count ?: 0 },
            room = width - 2 * look.inset - gap * (states.size - 1),
            smallest = look.px(Measure.BAR_MIN),
        )
        var x = look.inset
        spans = widths.map { segment -> (x..x + segment).also { x += segment + gap } }
        states.zip(spans).forEach { (state, span) ->
            val ink = look.color(state.color)
            val on = state.id == chosen
            val half = look.px(if (on) Measure.BAR_CHOSEN else Measure.BAR_HEIGHT) / 2f
            paint.color = if (chosen == null || on) {
                ink
            } else {
                val alpha = Color.alpha(ink) * look.fraction(Measure.BAR_DIM)
                ColorUtils.setAlphaComponent(ink, alpha.roundToInt())
            }
            if (on && look.inset > 0f) {
                paint.setShadowLayer(look.inset, 0f, 0f, look.glowOf(ink))
            } else {
                paint.clearShadowLayer()
            }
            val middle = height / 2f
            canvas.drawRoundRect(
                span.start, middle - half, span.endInclusive, middle + half, half, half, paint,
            )
        }
    }

    private fun stateAt(x: Float): FilterChip? = states.zip(spans).minByOrNull { (_, span) ->
        if (x in span) 0f else minOf(abs(x - span.start), abs(x - span.endInclusive))
    }?.first

    // A tap reaches the gesture detector; there is no click of the whole bar to perform.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = gestures.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            hideBubble()
        }
        return handled || super.onTouchEvent(event)
    }

    private fun showBubble(state: FilterChip) {
        hideBubble()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val look = FilterLook(context)
        val ink = look.color(state.color)
        val text = TextView(context).apply {
            this.text = SpannableStringBuilder(state.label).apply {
                val from = length
                append("  ${state.count ?: 0}")
                setSpan(ForegroundColorSpan(ink), from, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            typeface = look.bold
            setTextColor(look.color(ColorRole.BASE))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.CHIP_TEXT))
            gravity = Gravity.CENTER_VERTICAL
            look.lead(this, state.icon, ink)
            val side = look.dp(14f)
            val top = look.dp(8f)
            setPadding(side, top, side, top)
            background = GlowFrame(
                ink = ink,
                stroke = look.px(Measure.FRAME_ON),
                ground = look.color(ColorRole.PANEL_GROUND),
            )
            measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
        }
        val span = spans.getOrNull(states.indexOf(state)) ?: return
        val place = IntArray(2).also(::getLocationInWindow)
        val x = place[0] + (span.start + span.endInclusive - text.measuredWidth) / 2f
        val furthest = (rootView.width - text.measuredWidth).coerceAtLeast(0)
        bubble = PopupWindow(text, text.measuredWidth, text.measuredHeight, false).also {
            it.showAtLocation(
                this, Gravity.TOP or Gravity.START,
                x.roundToInt().coerceIn(0, furthest), place[1] + height,
            )
        }
    }

    private fun hideBubble() {
        bubble?.dismiss()
        bubble = null
    }

    override fun onDetachedFromWindow() {
        hideBubble()
        super.onDetachedFromWindow()
    }
}

/**
 * Shares [room] out in proportion to [counts], none narrower than [smallest]: a state of four apps
 * can still be hit. What the smallest ones take is taken from the others.
 */
internal fun segmentWidths(counts: List<Int>, room: Float, smallest: Float): List<Float> {
    if (counts.isEmpty() || room <= 0f) return counts.map { 0f }
    val floor = minOf(smallest, room / counts.size)
    val small = mutableSetOf<Int>()
    while (true) {
        val rest = room - floor * small.size
        val sum = counts.filterIndexed { index, _ -> index !in small }.sum()
        fun share(index: Int) =
            if (sum > 0) rest * counts[index] / sum else rest / (counts.size - small.size)

        val more = counts.indices.filter { it !in small && share(it) < floor - 0.01f }
        if (more.isEmpty()) return counts.indices.map { if (it in small) floor else share(it) }
        small += more
    }
}
