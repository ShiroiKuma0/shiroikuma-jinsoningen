/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the filter look of the app list.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.looker.droidify.R
import com.looker.droidify.utility.common.extension.getColorFromAttr
import com.google.android.material.R as MaterialR

/**
 * A view that draws itself in the house look. [JinsoningenViewTheme] hands it the repaint instead
 * of painting its children by type, which would flatten what it distinguishes (a number on a filled
 * badge would come out accent on accent).
 */
interface JinsoningenThemed {
    fun applyHouseLook()
}

/** The colours and measures of the black-yellow skill's “Filters” section. */
private class FilterLook(private val context: Context) {
    private val density = context.resources.displayMetrics.density

    val accent = context.getColorFromAttr(android.R.attr.colorPrimary).defaultColor
    val onAccent = context.getColorFromAttr(MaterialR.attr.colorOnPrimary).defaultColor
    val text = context.getColorFromAttr(MaterialR.attr.colorOnSurface).defaultColor
    val dim = context.getColorFromAttr(MaterialR.attr.colorOnSurfaceVariant).defaultColor

    val regular: Typeface
    val bold: Typeface

    init {
        val ui = JinsoningenUi.get(context)
        val family = if (ui.houseThemeActive) {
            JinsoningenFonts.typeface(context, ui.fontFamilyId)
        } else {
            null
        }
        val italic = if (ui.houseThemeActive && ui.fontItalic) Typeface.ITALIC else Typeface.NORMAL
        regular = Typeface.create(family ?: Typeface.DEFAULT, italic)
        bold = Typeface.create(family ?: Typeface.DEFAULT, Typeface.BOLD or italic)
    }

    fun dp(value: Float): Int = (value * density).toInt()

    /** [on]: the thick frame with a soft glow; otherwise the thin one. Never a fill. */
    fun frame(on: Boolean, inset: Float = GLOW): Drawable = FilterFrame(
        stroke = (if (on) ON_FRAME else OFF_FRAME) * density,
        color = accent,
        glow = if (on) GLOW * density else 0f,
        inset = inset * density,
    )

    fun icon(@DrawableRes res: Int, color: Int = accent): Drawable? =
        AppCompatResources.getDrawable(context, res)?.mutate()?.also { it.setTint(color) }

    companion object {
        const val ON_FRAME = 3f
        const val OFF_FRAME = 1.25f
        const val GLOW = 4f
    }
}

/** A fully rounded outline, drawn inset so that its glow stays within the view's own bounds. */
private class FilterFrame(
    private val stroke: Float,
    color: Int,
    glow: Float,
    private val inset: Float,
) : Drawable() {
    private val rect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        this.color = color
        if (glow > 0f) setShadowLayer(glow, 0f, 0f, color)
    }

    override fun draw(canvas: Canvas) {
        val edge = inset + stroke / 2f
        rect.set(bounds)
        rect.inset(edge, edge)
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * The search field: always on the screen, with the found and total counts inside it. Its ✕ empties
 * the text and nothing else — the search text is not a filter.
 */
class JinsoningenSearchField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs), JinsoningenThemed {

    var onQueryChange: ((String) -> Unit)? = null

    var query: String
        get() = input.text.toString()
        set(value) {
            if (value == query) return
            input.setText(value)
            input.setSelection(input.length())
        }

    private var found: Int? = null
    private var total: Int? = null

    private val magnifier = ImageView(context)
    private val input = object : AppCompatEditText(context) {
        // As upstream's own search view did: back puts the keyboard away AND leaves the input.
        override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) clearFocus()
            return super.onKeyPreIme(keyCode, event)
        }
    }
    private val clear = ImageView(context)
    private val count = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val look = FilterLook(context)
        minimumHeight = look.dp(48f)
        setPaddingRelative(look.dp(16f), 0, look.dp(18f), 0)

        addView(magnifier, LayoutParams(look.dp(20f), look.dp(20f)))

        input.background = null
        input.hint = context.getString(R.string.search)
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        input.isSingleLine = true
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        input.setPaddingRelative(look.dp(10f), 0, look.dp(4f), 0)
        input.setOnEditorActionListener { view, _, _ ->
            context.getSystemService<InputMethodManager>()
                ?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
            true
        }
        input.doAfterTextChanged {
            clear.isVisible = !it.isNullOrEmpty()
            onQueryChange?.invoke(it?.toString().orEmpty())
        }
        addView(input, LayoutParams(0, look.dp(48f), 1f))

        clear.isVisible = false
        clear.contentDescription = context.getString(R.string.clear_search)
        val pad = look.dp(12f)
        clear.setPadding(pad, pad, pad, pad)
        clear.setOnClickListener { input.setText("") }
        addView(clear, LayoutParams(look.dp(44f), look.dp(48f)))

        count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        count.setSingleLine()
        addView(count, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        applyHouseLook()
    }

    /** [total] is left out while it is not known; without [found] there is nothing to show yet. */
    fun setCounts(found: Int?, total: Int?) {
        if (found == this.found && total == this.total) return
        this.found = found
        this.total = total
        showCounts(FilterLook(context))
    }

    private fun showCounts(look: FilterLook) {
        count.text = SpannableStringBuilder().apply {
            val found = found ?: return@apply
            append(found.toString())
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(look.accent), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            total?.let { append(" / $it") }
        }
    }

    override fun applyHouseLook() {
        val look = FilterLook(context)
        background = look.frame(on = false, inset = 0f)
        magnifier.setImageDrawable(look.icon(R.drawable.ic_search))
        clear.setImageDrawable(look.icon(R.drawable.ic_cancel))
        input.typeface = look.regular
        input.setTextColor(look.text)
        input.setHintTextColor(look.dim)
        count.typeface = look.regular
        count.setTextColor(look.dim)
        showCounts(look)
    }
}

/**
 * The filter row: 族 fixed at the left, in the scrolling middle only what is on, and fixed at the
 * right “✕ All” (while two or more filters are on) and the fold button with the number that are on.
 */
class JinsoningenFilterRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs), JinsoningenThemed {

    /** A filter that is on. [onClick] is a tap on its name, [onClear] a tap on its ✕. */
    class Token(val label: String, val onClear: () -> Unit, val onClick: (() -> Unit)? = null)

    data class State(
        val sistersOnly: Boolean = false,
        val tokens: List<Token> = emptyList(),
        /** The thin chip that names the unfiltered list, shown when it has no token of its own. */
        val baseLabel: String? = null,
        val canUnfold: Boolean = false,
        val unfolded: Boolean = false,
    ) {
        val onCount: Int get() = tokens.size + if (sistersOnly) 1 else 0
    }

    var state = State()
        set(value) {
            field = value
            applyHouseLook()
        }

    var onSistersClick: (() -> Unit)? = null
    var onClearAll: (() -> Unit)? = null
    var onFoldClick: (() -> Unit)? = null

    private val sisters = TextView(context)
    private val middle = LinearLayout(context)
    private val clearAll = LinearLayout(context)
    private val foldBox = FrameLayout(context)
    private val fold = ImageView(context)
    private val badge = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val look = FilterLook(context)
        val height = look.dp(ROW_HEIGHT)
        minimumHeight = height

        sisters.text = "族"
        sisters.gravity = Gravity.CENTER
        sisters.includeFontPadding = false
        sisters.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19f)
        sisters.setOnClickListener { onSistersClick?.invoke() }
        sisters.setOnLongClickListener {
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.sister_apps)
                .setMessage(R.string.sister_apps_help)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            true
        }
        addView(sisters, LayoutParams(height, height))

        middle.orientation = HORIZONTAL
        middle.gravity = Gravity.CENTER_VERTICAL
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(middle, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height))
        }
        addView(scroll, LayoutParams(0, height, 1f))

        clearAll.gravity = Gravity.CENTER_VERTICAL
        clearAll.contentDescription = context.getString(R.string.clear_all_filters)
        clearAll.setOnClickListener { onClearAll?.invoke() }
        addView(clearAll, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height))

        fold.scaleType = ImageView.ScaleType.CENTER_INSIDE
        val pad = look.dp(12f)
        fold.setPadding(pad, pad, pad, pad)
        fold.contentDescription = context.getString(R.string.choose_category)
        fold.setOnClickListener { onFoldClick?.invoke() }
        foldBox.addView(fold, FrameLayout.LayoutParams(height, height))
        badge.gravity = Gravity.CENTER
        badge.includeFontPadding = false
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
        val badgeSize = look.dp(17f)
        foldBox.addView(badge, FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP or Gravity.END))
        addView(foldBox, LayoutParams(height, height))

        applyHouseLook()
    }

    override fun applyHouseLook() {
        val look = FilterLook(context)

        sisters.typeface = look.bold
        sisters.setTextColor(look.accent)
        sisters.background = look.frame(on = state.sistersOnly)
        sisters.isSelected = state.sistersOnly
        sisters.contentDescription = context.getString(R.string.sister_apps)

        middle.removeAllViews()
        state.baseLabel?.let { label ->
            middle.addView(chip(look, label, on = false, onClick = { onFoldClick?.invoke() }))
        }
        state.tokens.forEach { token ->
            val chip = chip(look, token.label, on = true, onClick = token.onClick)
            chip.addView(cross(look, token))
            middle.addView(chip)
        }

        clearAll.isVisible = state.onCount >= 2
        clearAll.background = look.frame(on = false)
        clearAll.setPaddingRelative(look.dp(12f), 0, look.dp(14f), 0)
        clearAll.removeAllViews()
        clearAll.addView(
            ImageView(context).apply { setImageDrawable(look.icon(R.drawable.ic_cancel)) },
            LayoutParams(look.dp(16f), look.dp(16f)).apply { marginEnd = look.dp(4f) },
        )
        clearAll.addView(label(look, context.getString(R.string.filter_all), look.regular))

        foldBox.isVisible = state.canUnfold
        fold.background = look.frame(on = state.unfolded)
        fold.setImageDrawable(look.icon(R.drawable.ic_arrow_down))
        fold.scaleY = if (state.unfolded) -1f else 1f
        badge.isVisible = state.onCount > 0
        badge.text = state.onCount.toString()
        badge.typeface = look.bold
        badge.setTextColor(look.onAccent)
        badge.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(look.accent)
        }
    }

    private fun chip(look: FilterLook, text: String, on: Boolean, onClick: (() -> Unit)?) =
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = look.frame(on)
            val end = if (on) 4f else 18f
            setPaddingRelative(look.dp(18f), 0, look.dp(end), 0)
            addView(label(look, text, if (on) look.bold else look.regular))
            onClick?.let { action -> setOnClickListener { action() } }
            layoutParams = LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, look.dp(ROW_HEIGHT))
        }

    private fun cross(look: FilterLook, token: Token): View = ImageView(context).apply {
        setImageDrawable(look.icon(R.drawable.ic_cancel))
        contentDescription = context.getString(R.string.clear_filter)
        val side = look.dp(9f)
        val vertical = look.dp(14f)
        setPadding(side, vertical, side, vertical)
        setOnClickListener { token.onClear() }
        layoutParams = LayoutParams(look.dp(36f), look.dp(ROW_HEIGHT))
    }

    private fun label(look: FilterLook, value: String, face: Typeface) = TextView(context).apply {
        text = value
        typeface = face
        setTextColor(look.accent)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setSingleLine()
    }

    private companion object {
        /** Touch height; the frames are drawn [FilterLook.GLOW] inside it. */
        const val ROW_HEIGHT = 46f
    }
}
