package com.looker.droidify.jinsoningen

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.ImageView
import androidx.core.view.children
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlin.math.abs
import kotlin.math.hypot

/**
 * The frame around the list of a tab. Pulled down at its top, the list is refreshed.
 *
 * It also settles which way a finger goes, once for every touch: the pager of the tabs takes
 * whatever goes a little sideways, however far it goes down as well. Here the pager gets a touch
 * only when it goes at least [SIDEWAYS] times as far sideways as up or down.
 */
class JinsoningenListFrame @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : SwipeRefreshLayout(context, attrs) {

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var settled = false

    /** Something inside keeps the touch: the list that scrolls already, or the fast scroller. */
    private var taken = false

    private val giveUp = Runnable { isRefreshing = false }

    init {
        applyLook()
    }

    /** Called when the list was pulled. The circle stays until [reported], or [PATIENCE] at most. */
    fun onPull(refresh: () -> Unit) = setOnRefreshListener {
        refresh()
        postDelayed(giveUp, PATIENCE)
    }

    /** The synchronisation has reported in, and the bar under the search field shows it from here. */
    fun reported() {
        removeCallbacks(giveUp)
        if (isRefreshing) isRefreshing = false
    }

    /** The circle comes out under the open fold-under, which lies over the top of the list. */
    fun setTopInset(inset: Int) {
        val rest = inset - progressCircleDiameter
        setProgressViewOffset(false, rest, inset + (PULL * resources.displayMetrics.density).toInt())
    }

    fun applyLook() {
        val ui = JinsoningenUi.get(context)
        if (!ui.houseThemeActive) return
        setColorSchemeColors(ui.accentColor)
        children.filterIsInstance<ImageView>().firstOrNull()?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ui.background)
            setStroke(resources.displayMetrics.density.toInt().coerceAtLeast(1), ui.accentColor)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(giveUp)
        super.onDetachedFromWindow()
    }

    override fun requestDisallowInterceptTouchEvent(disallow: Boolean) {
        taken = disallow
        super.requestDisallowInterceptTouchEvent(disallow)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                settled = false
                taken = false
                // The pager has noted where the finger went down, and waits from here on.
                parent?.requestDisallowInterceptTouchEvent(true)
            }

            MotionEvent.ACTION_MOVE -> if (!settled) {
                val across = abs(event.x - downX)
                val along = abs(event.y - downY)
                if (hypot(across, along) > slop) {
                    settled = true
                    if (!taken && across > along * SIDEWAYS) {
                        parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    private companion object {
        const val SIDEWAYS = 2f
        const val PULL = 64
        const val PATIENCE = 5_000L
    }
}
