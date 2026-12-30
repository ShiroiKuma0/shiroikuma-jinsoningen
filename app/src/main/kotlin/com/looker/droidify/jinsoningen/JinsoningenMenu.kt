/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the house menu of the View screens.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.graphics.ColorUtils
import com.looker.droidify.R
import kotlin.math.roundToInt

/**
 * A menu whose every row is an outlined pill as wide as the menu, with a coloured icon at the left
 * and a › where it opens something. The Compose screens have the same rows in
 * `compose/jinsoningen/JinsoningenDropdownMenu.kt`.
 */
class JinsoningenMenu(private val context: Context, private val items: List<Item>) {

    class Item(
        val label: String,
        @param:DrawableRes val icon: Int,
        /** What the row does; colours its icon only. */
        val color: ColorRole,
        val opens: Boolean = false,
        val onClick: () -> Unit,
    )

    /** At the right edge of [anchor], below it — or as far up as its height needs. */
    fun show(anchor: View): PopupWindow {
        val look = FilterLook(context)
        val popup = PopupWindow(context)
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val side = look.dp(8f)
            setPadding(side, look.dp(5f), side, look.dp(5f))
            minimumWidth = look.dp(220f)
        }
        items.forEach { item ->
            val pill = row(look, item)
            pill.setOnClickListener {
                popup.dismiss()
                item.onClick()
            }
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(42f))
            params.topMargin = look.dp(3f)
            params.bottomMargin = look.dp(3f)
            column.addView(pill, params)
        }
        val content = ScrollView(context).apply {
            addView(column)
            background = GlowFrame(
                ink = look.color(ColorRole.MENU_ROW),
                stroke = look.px(Measure.FRAME_OFF),
                radius = look.px(Measure.PANEL_RADIUS),
                ground = look.color(ColorRole.PANEL_GROUND),
            )
            measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        }
        val root = anchor.rootView
        val place = IntArray(2).also(anchor::getLocationInWindow)
        val width = content.measuredWidth.coerceAtMost(root.width)
        val height = content.measuredHeight.coerceAtMost(root.height)
        popup.contentView = content
        popup.width = width
        popup.height = height
        popup.isFocusable = true
        popup.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        popup.showAtLocation(
            anchor,
            Gravity.TOP or Gravity.LEFT,
            (place[0] + anchor.width - width).coerceIn(0, root.width - width),
            (place[1] + anchor.height + look.dp(4f)).coerceIn(0, root.height - height),
        )
        return popup
    }

    private fun row(look: FilterLook, item: Item) = LinearLayout(context).apply {
        val ink = look.color(ColorRole.MENU_ROW)
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(look.dp(14f), 0, look.dp(12f), 0)
        val mask = GradientDrawable().apply {
            cornerRadius = look.dp(100f).toFloat()
            setColor(Color.WHITE)
        }
        background = RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink, (Color.alpha(ink) * 0.3f).roundToInt())),
            GlowFrame(ink, look.px(Measure.FRAME_OFF)),
            mask,
        )
        val icon = ImageView(context)
        icon.setImageDrawable(look.icon(item.icon, look.color(item.color)))
        addView(icon, LinearLayout.LayoutParams(look.dp(22f), look.dp(22f)))
        val label = TextView(context).apply {
            text = item.label
            typeface = look.regular
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setSingleLine()
            setPaddingRelative(look.dp(12f), 0, look.dp(12f), 0)
        }
        addView(label, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (item.opens) {
            val opens = ImageView(context)
            opens.setImageDrawable(look.icon(R.drawable.ic_fl_chevron_right, ink))
            addView(opens, LinearLayout.LayoutParams(look.dp(20f), look.dp(20f)))
        }
    }
}
