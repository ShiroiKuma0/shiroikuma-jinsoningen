/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the filter look of the app list.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.ClipData
import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.AttributeSet
import android.util.TypedValue
import android.view.DragEvent
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.getSystemService
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.looker.droidify.R
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * A view that draws itself in the house look. [JinsoningenViewTheme] hands it the repaint instead
 * of painting its children by type, which would flatten what it distinguishes (a number on a filled
 * badge would come out accent on accent).
 */
interface JinsoningenThemed {
    fun applyHouseLook()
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
    private val more = ImageView(context)

    /** The ⋮ at the right end, with the anchor for its menu. */
    var onMore: ((View) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val look = FilterLook(context)
        setPaddingRelative(look.dp(16f), 0, look.dp(5f), 0)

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
        addView(input, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))

        clear.isVisible = false
        clear.contentDescription = context.getString(R.string.clear_search)
        val pad = look.dp(12f)
        clear.scaleType = ImageView.ScaleType.CENTER_INSIDE
        clear.setPadding(pad, 0, pad, 0)
        clear.setOnClickListener { input.setText("") }
        addView(clear, LayoutParams(look.dp(44f), LayoutParams.MATCH_PARENT))

        count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        count.setSingleLine()
        addView(count, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        more.scaleType = ImageView.ScaleType.CENTER_INSIDE
        more.contentDescription = context.getString(R.string.fl_more)
        more.setOnClickListener { onMore?.invoke(it) }
        addView(more)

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
            setSpan(ForegroundColorSpan(look.color(ColorRole.COUNT_FOUND)), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            total?.let { append(" / $it") }
        }
    }

    override fun applyHouseLook() {
        val look = FilterLook(context)
        val ink = look.color(ColorRole.FIELD_TEXT)
        val height = look.px(Measure.FIELD_HEIGHT).roundToInt()
        minimumHeight = height
        input.updateLayoutParams { this.height = height }
        clear.updateLayoutParams { this.height = height }
        background = GlowFrame(look.color(ColorRole.FIELD_FRAME), look.px(Measure.FRAME_OFF))
        magnifier.setImageDrawable(look.icon(R.drawable.ic_fl_search, ink))
        clear.setImageDrawable(look.icon(R.drawable.ic_fl_close, ink))
        input.typeface = look.regular
        input.setTextColor(ink)
        input.setHintTextColor(look.color(ColorRole.FIELD_HINT))
        count.typeface = look.regular
        count.setTextColor(look.color(ColorRole.COUNT_TOTAL))
        val round = height - look.dp(10f)
        more.layoutParams = LayoutParams(round, round).apply { marginStart = look.dp(10f) }
        val pad = (round * 0.2f).roundToInt()
        more.setPadding(pad, pad, pad, pad)
        more.setImageDrawable(look.icon(R.drawable.ic_fl_more_vert, ink))
        more.background = GlowFrame(look.color(ColorRole.FIELD_FRAME), look.px(Measure.FRAME_OFF))
        showCounts(look)
    }
}

/**
 * The head above the app list, by the “Filters” section of the black-yellow skill: the search
 * field, the share bar, and the filter row — 族 fixed at the left, in the scrolling middle only what
 * is on (or the pinned filters while nothing is), and fixed at the right “✕ All” and the fold button.
 *
 * What the fold button opens is [foldUnder], a view of its own that the screen lays over the top of
 * the list. The screen owns the filters: it hands over a [FilterModel] and is told of every choice.
 */
class JinsoningenFilterHead @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs), JinsoningenThemed {

    var onSisters: ((Boolean) -> Unit)? = null

    /** A group's new choice; null stands for its default. */
    var onChoose: ((group: String, chip: String?) -> Unit)? = null
    var onClearAll: (() -> Unit)? = null
    var onOpenUiPage: (() -> Unit)? = null

    var model: FilterModel = FilterModel()
        set(value) {
            if (field == value) return
            field = value
            render()
        }

    val searchField = JinsoningenSearchField(context)
    val foldUnder = JinsoningenFoldUnder(context, this)

    internal val config = JinsoningenUiConfig(context)
    internal val chips = FilterChips(context)

    private val shareBar = JinsoningenShareBar(context)
    private val row = LinearLayout(context)
    private val sisters = TextView(context)
    private val middleScroll = HorizontalScrollView(context)
    private val middle = LinearLayout(context)
    private val clearAll = FrameLayout(context)
    private val foldBox = FrameLayout(context)
    private val fold = ImageView(context)
    private val badge = TextView(context)
    internal val drag = FilterDrag(this, row, middle, middleScroll)

    init {
        orientation = VERTICAL
        softLayerForGlow()
        addView(searchField, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        shareBar.onChoose = { onChoose?.invoke(FilterGroup.STATE, it) }
        addView(shareBar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        row.gravity = Gravity.CENTER_VERTICAL
        sisters.text = "族"
        sisters.gravity = Gravity.CENTER
        sisters.includeFontPadding = false
        sisters.contentDescription = context.getString(R.string.sister_apps)
        sisters.setOnClickListener { onSisters?.invoke(!model.sistersOnly) }
        sisters.setOnLongClickListener {
            explain(context.getString(R.string.sister_apps), context.getString(R.string.sister_apps_help))
            true
        }
        row.addView(sisters)

        middle.gravity = Gravity.CENTER_VERTICAL
        middleScroll.isHorizontalScrollBarEnabled = false
        middleScroll.addView(middle, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        row.addView(middleScroll, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(clearAll, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        fold.scaleType = ImageView.ScaleType.CENTER_INSIDE
        fold.contentDescription = context.getString(R.string.fl_fold_button)
        fold.setOnClickListener { foldUnder.isOpen = !foldUnder.isOpen }
        fold.setOnLongClickListener {
            explain(context.getString(R.string.fl_fold_button), context.getString(R.string.fl_fold_help))
            true
        }
        foldBox.addView(fold)
        badge.gravity = Gravity.CENTER
        badge.includeFontPadding = false
        foldBox.addView(badge)
        row.addView(foldBox)
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        applyHouseLook()
    }

    /** Both parts from the model. Waits while a chip is in the air. */
    internal fun render() {
        if (drag.isCarrying) return
        searchField.applyHouseLook()
        renderRow()
        foldUnder.render()
    }

    override fun applyHouseLook() {
        if (drag.isCarrying) return
        searchField.applyHouseLook()
        renderRow()
    }

    private fun renderRow() {
        val look = FilterLook(context)
        val base = look.color(ColorRole.BASE)

        val states = model.states
        // A state without apps has no share, and so no segment — unless it is the chosen one.
        val segments = states?.chips.orEmpty().filter {
            it.id != FilterGroup.ALL && ((it.count ?: 0) > 0 || it.id == states?.chosen)
        }
        shareBar.isVisible = states != null
        shareBar.show(segments, states?.active?.id)

        val round = look.roundButton
        sisters.layoutParams = LayoutParams(round, round)
        sisters.setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.ROUND_BUTTON) * 0.52f)
        sisters.typeface = look.bold
        sisters.setTextColor(base)
        sisters.background = look.frame(base, on = model.sistersOnly)
        sisters.isSelected = model.sistersOnly

        middle.removeAllViews()
        val groups = model.orderedGroups(config.filterGroupOrder)
        groups.forEach { group ->
            val chip = group.active ?: return@forEach
            val token = chips.token(look, chip) { onChoose?.invoke(group.id, null) }
            token.setOnClickListener { foldUnder.isOpen = true }
            token.setOnLongClickListener {
                explain(group, chip)
                true
            }
            middle.addView(token)
        }
        if (middle.childCount == 0) {
            pins().forEach { pin ->
                val (group, chip) = model.chip(pin) ?: return@forEach
                val view = chips.chip(look, chip.copy(count = null), on = false)
                view.tag = pin
                view.setOnClickListener { onChoose?.invoke(group.id, chip.id) }
                view.setOnLongClickListener { drag.start(it, it, FilterDrag.Kind.PIN, group, chip) }
                middle.addView(view)
            }
        }
        if (middle.childCount == 0) {
            middle.addView(chips.help(look, context.getString(R.string.fl_nothing_on)))
        }

        clearAll.isVisible = model.onCount >= 2
        clearAll.removeAllViews()
        clearAll.addView(
            chips.pill(look, R.drawable.ic_fl_close, context.getString(R.string.filter_all)).apply {
                contentDescription = context.getString(R.string.clear_all_filters)
                setOnClickListener { onClearAll?.invoke() }
            },
        )

        fold.layoutParams = FrameLayout.LayoutParams(round, round)
        val pad = (look.inset + look.px(Measure.ROUND_BUTTON) * 0.18f).roundToInt()
        fold.setPadding(pad, pad, pad, pad)
        fold.background = look.frame(base, on = foldUnder.isOpen)
        fold.setImageDrawable(
            look.icon(
                if (foldUnder.isOpen) {
                    R.drawable.ic_fl_keyboard_arrow_up
                } else {
                    R.drawable.ic_fl_keyboard_arrow_down
                },
                base,
            ),
        )
        val badgeSize = look.px(Measure.BADGE).roundToInt()
        badge.isVisible = model.onCount > 0
        badge.layoutParams = FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP or Gravity.END)
        badge.text = model.onCount.toString()
        badge.setTextSize(TypedValue.COMPLEX_UNIT_PX, badgeSize * 0.68f)
        badge.typeface = look.bold
        badge.setTextColor(look.color(ColorRole.BADGE_TEXT))
        badge.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(look.color(ColorRole.BADGE_GROUND))
        }
    }

    internal fun pins(): List<String> = config.filterPins ?: model.defaultPins

    internal fun startDrag(
        held: View,
        carried: View,
        kind: FilterDrag.Kind,
        group: FilterGroup,
        chip: FilterChip?,
    ): Boolean = drag.start(held, carried, kind, group, chip)

    internal fun explain(group: FilterGroup, chip: FilterChip?) {
        val label = chip?.label ?: group.label
        val help = when {
            chip == null -> R.string.fl_group_help
            group.id == FilterGroup.SORT -> R.string.fl_sort_help
            chip.id == group.default -> R.string.fl_all_help
            else -> R.string.fl_chip_help
        }
        explain(label, context.getString(help, label))
    }

    private fun explain(title: String, help: String) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(help)
            .setPositiveButton(R.string.ok, null)
            .setNeutralButton(R.string.fl_open_ui_page) { _, _ -> onOpenUiPage?.invoke() }
            .show()
    }
}

/** Below Android 9 a shape's glow is drawn only by a software layer. */
internal fun View.softLayerForGlow() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) setLayerType(View.LAYER_TYPE_SOFTWARE, null)
}

/** The pieces the row and the fold-under share. Icon, frame and count carry the filter's colour. */
internal class FilterChips(private val context: Context) {

    fun chip(look: FilterLook, chip: FilterChip, on: Boolean): TextView {
        val ink = look.color(chip.color)
        return text(look, chip.label, chip.icon, ink, on).apply {
            chip.count?.let { count ->
                text = SpannableStringBuilder(chip.label).apply {
                    val from = length
                    append("  $count")
                    setSpan(ForegroundColorSpan(ink), from, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(StyleSpan(Typeface.BOLD), from, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            isSelected = on
        }
    }

    /** An action: a thin frame in the base colour. */
    fun pill(look: FilterLook, icon: Int, label: String): TextView =
        text(look, label, icon, look.color(ColorRole.BASE), on = false)

    private fun text(look: FilterLook, label: String, icon: Int, ink: Int, on: Boolean) =
        TextView(context).apply {
            text = label
            typeface = if (on) look.bold else look.regular
            setTextColor(look.color(ColorRole.BASE))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.CHIP_TEXT))
            setSingleLine()
            includeFontPadding = false
            gravity = Gravity.CENTER_VERTICAL
            look.lead(this, icon, ink)
            background = look.frame(ink, on)
            // The room of the thick frame is always there, so that lighting a chip moves nothing.
            val edge = (look.inset + look.px(Measure.FRAME_ON)).roundToInt()
            setPaddingRelative(edge + look.dp(7f), 0, edge + look.dp(9f), 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, look.chipHeight)
        }

    fun token(look: FilterLook, chip: FilterChip, onClear: () -> Unit): View {
        val ink = look.color(chip.color)
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = look.frame(ink, on = true)
            val label = text(look, chip.label, chip.icon, ink, on = true)
            label.background = null
            label.setPaddingRelative(label.paddingStart, 0, 0, 0)
            addView(label)
            val cross = ImageView(context).apply {
                setImageDrawable(look.icon(R.drawable.ic_fl_close, ink))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                contentDescription = context.getString(R.string.fl_switch_off, chip.label)
                setPaddingRelative(
                    look.dp(7f), 0, (look.inset + look.px(Measure.FRAME_ON)).roundToInt() + look.dp(6f), 0,
                )
                setOnClickListener { onClear() }
            }
            val width = look.px(Measure.CHIP_TEXT) * 1.25f + cross.paddingStart + cross.paddingEnd
            addView(cross, LinearLayout.LayoutParams(width.roundToInt(), look.chipHeight))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, look.chipHeight)
        }
    }

    fun help(look: FilterLook, value: String) = TextView(context).apply {
        text = value
        typeface = look.regular
        setTextColor(look.color(ColorRole.HELP))
        setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.CHIP_TEXT) * 0.9f)
        setPaddingRelative(look.dp(8f), 0, look.dp(8f), 0)
    }
}

/**
 * What the fold button opens, in place under the row: one line per group, or with “All” every chip
 * in view. It lies over the top of the list, leaves with it when it is scrolled and comes back when
 * it is scrolled up; [onInset] tells the lists how much room to keep for it. It never takes more
 * than [LARGEST_SHARE] of the height: beyond that its lines scroll, and the list stays in use.
 */
class JinsoningenFoldUnder internal constructor(
    context: Context,
    private val head: JinsoningenFilterHead,
) : FrameLayout(context), JinsoningenThemed {

    var onInset: ((Int) -> Unit)? = null

    /** The room the lists keep at their top at present. */
    var inset = 0
        private set

    private val stored = JinsoningenUiConfig(context)

    /** Until it is folded again, also after a restart. */
    var isOpen: Boolean = stored.foldUnderOpen
        set(value) {
            if (field == value) return
            field = value
            stored.foldUnderOpen = value
            translationY = 0f
            scrollToChosen = value
            isVisible = value
            if (!value) report(0)
            head.render()
        }

    private var isWide = stored.foldUnderWide
        set(value) {
            field = value
            stored.foldUnderWide = value
            scrollToChosen = true
            head.render()
        }

    private var scrollToChosen = true
    private val panel = LinearLayout(context)
    private val scroll = ScrollView(context)
    internal val lines = LinearLayout(context)
    private val divider = View(context)
    private val foot = LinearLayout(context)
    private val scrollers = mutableMapOf<String, HorizontalScrollView>()
    internal val boxes = mutableMapOf<String, ViewGroup>()

    init {
        softLayerForGlow()
        isVisible = isOpen
        // The rows beneath it must not be tapped through it.
        isClickable = true
        panel.orientation = LinearLayout.VERTICAL
        lines.orientation = LinearLayout.VERTICAL
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(lines, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        panel.addView(scroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        panel.addView(divider)
        foot.gravity = Gravity.CENTER_VERTICAL
        panel.addView(foot, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(panel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            heightMeasureSpec
        } else {
            val most = (MeasureSpec.getSize(heightMeasureSpec) * LARGEST_SHARE).roundToInt()
            MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST)
        }
        super.onMeasure(widthMeasureSpec, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (isOpen) report(height)
    }

    private fun report(height: Int) {
        if (inset == height) return
        inset = height
        // Often called while the screen is being laid out, when no list may ask for a layout.
        post { onInset?.invoke(inset) }
    }

    fun onListScrolled(dy: Int, atTop: Boolean) {
        if (!isOpen) return
        animate().cancel()
        translationY = if (atTop) 0f else (translationY - dy).coerceIn(-height.toFloat(), 0f)
    }

    /** Back in full view, whatever the list below it is scrolled to: another tab was opened. */
    fun comeBack() {
        if (translationY != 0f) animate().translationY(0f).setDuration(150).start()
    }

    override fun applyHouseLook() = head.render()

    internal fun render() {
        if (!isOpen) return
        val look = FilterLook(context)
        setBackgroundColor(look.ground)
        setPadding(look.dp(10f), look.dp(2f), look.dp(10f), look.dp(6f))
        frame(look, dropHere = false)
        val side = look.dp(8f)
        panel.setPadding(side, look.dp(5f), side, look.dp(5f))

        val offsets = scrollers.mapValues { it.value.scrollX }
        lines.removeAllViews()
        scrollers.clear()
        boxes.clear()
        val groups = head.model.orderedGroups(head.config.filterGroupOrder)
        val headings = groups.map { heading(look, it) }
        headings.forEach { it.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED) }
        val column = headings.maxOfOrNull { it.measuredWidth } ?: 0
        groups.zip(headings).forEach { (group, heading) ->
            lines.addView(line(look, group, heading, column, offsets[group.id] ?: 0))
        }

        divider.setBackgroundColor(look.color(ColorRole.PANEL_LINE))
        divider.layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, look.dp(1f)).apply {
            topMargin = look.dp(3f)
        }
        foot.removeAllViews()
        foot.addView(
            head.chips.pill(
                look,
                if (isWide) R.drawable.ic_fl_keyboard_arrow_up else R.drawable.ic_fl_keyboard_arrow_down,
                context.getString(if (isWide) R.string.fl_less else R.string.filter_all),
            ).apply { setOnClickListener { isWide = !isWide } },
        )
        foot.addView(
            head.chips.help(look, context.getString(R.string.fl_help_line)),
            LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f),
        )
        foot.addView(
            head.chips.pill(look, R.drawable.ic_fl_close, context.getString(R.string.fl_clear))
                .apply { setOnClickListener { head.onClearAll?.invoke() } },
        )
        if (scrollToChosen) {
            scrollToChosen = false
            post(::bringChosenIntoView)
        }
    }

    private fun bringChosenIntoView() = scrollers.forEach { (group, scroller) ->
        boxes[group]?.children?.firstOrNull { it.isSelected }?.let {
            scroller.scrollTo((it.left - scroller.width / 4).coerceAtLeast(0), 0)
        }
    }

    /** The panel's frame; dashed while a pin over it would be taken out of the row. */
    internal fun frame(look: FilterLook, dropHere: Boolean) {
        panel.background = GlowFrame(
            ink = look.color(if (dropHere) ColorRole.DROP_MARK else ColorRole.PANEL_FRAME),
            stroke = look.px(if (dropHere) Measure.FRAME_ON else Measure.FRAME_OFF),
            radius = look.px(Measure.PANEL_RADIUS),
            ground = look.color(ColorRole.PANEL_GROUND),
            dashed = dropHere,
        )
    }

    private fun heading(look: FilterLook, group: FilterGroup) = TextView(context).apply {
        val ink = look.color(group.color)
        text = group.label
        typeface = look.bold
        setTextColor(ink)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(Measure.CHIP_TEXT) * 1.05f)
        setSingleLine()
        gravity = Gravity.CENTER_VERTICAL
        look.lead(this, group.icon, ink)
        setPaddingRelative(look.dp(4f), 0, look.dp(6f), 0)
    }

    private fun line(
        look: FilterLook,
        group: FilterGroup,
        heading: TextView,
        column: Int,
        offset: Int,
    ): View {
        val line = LinearLayout(context)
        line.tag = group.id
        heading.setOnLongClickListener {
            if (group.id == FilterGroup.STATE || group.id == FilterGroup.SORT) {
                head.explain(group, null)
                true
            } else {
                head.startDrag(it, line, FilterDrag.Kind.LINE, group, null)
            }
        }
        val box: ViewGroup = if (isWide) FlowBox(context) else LinearLayout(context)
        group.orderedChips(head.config.filterChipOrder(group.id)).forEach { chip ->
            val on = chip.id == (group.chosen ?: group.default)
            val view = head.chips.chip(look, chip, on)
            view.setOnClickListener {
                head.onChoose?.invoke(group.id, chip.id.takeIf { !on && it != group.default })
            }
            if (group.id == FilterGroup.STATE && chip.id == FilterGroup.ALL) {
                view.setOnLongClickListener {
                    head.explain(group, chip)
                    true
                }
            } else {
                view.tag = chip.id
                view.setOnLongClickListener {
                    head.startDrag(it, it, FilterDrag.Kind.CHIP, group, chip)
                }
            }
            box.addView(view)
        }
        boxes[group.id] = box
        if (isWide) {
            line.orientation = LinearLayout.VERTICAL
            line.addView(heading, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, look.dp(26f)))
            line.addView(box, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        } else {
            line.gravity = Gravity.CENTER_VERTICAL
            line.addView(heading, LinearLayout.LayoutParams(column, look.chipHeight))
            val scroller = HorizontalScrollView(context)
            scroller.isHorizontalScrollBarEnabled = false
            scroller.addView(box)
            line.addView(scroller, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            scrollers[group.id] = scroller
            if (offset > 0) scroller.post { scroller.scrollTo(offset, 0) }
        }
        return line
    }

    /** A carried chip near an end of what scrolls there pulls it along. */
    internal fun pull(group: String, x: Float, y: Float) {
        scrollers[group]?.pullSideways(rectOf(scrollers.getValue(group)), x)
        val rect = rectOf(scroll)
        val edge = (EDGE * resources.displayMetrics.density).toInt()
        if (y < rect.top + edge) scroll.scrollBy(0, -edge / 3)
        if (y > rect.bottom - edge) scroll.scrollBy(0, edge / 3)
    }

    companion object {
        private const val LARGEST_SHARE = 0.8f
    }
}

private const val EDGE = 28

internal fun ViewGroup.rectOf(view: View): Rect = Rect().also {
    view.getDrawingRect(it)
    offsetDescendantRectToMyCoords(view, it)
}

internal fun HorizontalScrollView.pullSideways(rect: Rect, x: Float) {
    val edge = (EDGE * resources.displayMetrics.density).toInt()
    if (x < rect.left + edge) scrollBy(-edge / 3, 0)
    if (x > rect.right - edge) scrollBy(edge / 3, 0)
}

/** Chips one after another, wrapping at the end of the line. */
internal class FlowBox(context: Context) : ViewGroup(context) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        children.forEach { child ->
            child.measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                getChildMeasureSpec(heightMeasureSpec, 0, child.layoutParams.height),
            )
        }
        setMeasuredDimension(width, place(width) { _, _, _ -> })
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val width = right - left
        val mirrored = layoutDirection == LAYOUT_DIRECTION_RTL
        place(width) { child, x, y ->
            val start = if (mirrored) width - x - child.measuredWidth else x
            child.layout(start, y, start + child.measuredWidth, y + child.measuredHeight)
        }
    }

    private fun place(width: Int, at: (View, Int, Int) -> Unit): Int {
        var x = 0
        var y = 0
        var line = 0
        children.forEach { child ->
            if (x > 0 && x + child.measuredWidth > width) {
                x = 0
                y += line
                line = 0
            }
            at(child, x, y)
            x += child.measuredWidth
            line = maxOf(line, child.measuredHeight)
        }
        return y + line
    }
}

/**
 * Held and carried: a chip within its own group or up into the row, a pin within the row or back
 * down, a line by its heading. Held and let go, the thing says what it does.
 *
 * It is a system drag, because the row and the fold-under lie in different parts of the screen.
 */
internal class FilterDrag(
    private val head: JinsoningenFilterHead,
    internal val row: ViewGroup,
    internal val pinned: ViewGroup,
    private val pinnedScroll: HorizontalScrollView,
) {
    enum class Kind { CHIP, PIN, LINE }

    private class Carried(
        val kind: Kind,
        val group: FilterGroup,
        val chip: FilterChip?,
        val view: View,
    ) {
        var firstHost: View? = null
        var startX = 0f
        var startY = 0f
        var lastY = 0f
        var moved = false

        /** The part of the head it is over now. */
        var over: View? = null
        var leftDownwards = false
        val pin: String get() = FilterModel.pin(group.id, chip!!.id)
    }

    private var carried: Carried? = null
    val isCarrying: Boolean get() = carried != null

    init {
        row.setOnDragListener(::onDrag)
        head.foldUnder.setOnDragListener(::onDrag)
    }

    fun start(held: View, view: View, kind: Kind, group: FilterGroup, chip: FilterChip?): Boolean {
        val next = lift(view, kind, group, chip)
        val started = ViewCompat.startDragAndDrop(
            held, ClipData.newPlainText("", ""), View.DragShadowBuilder(held), next, 0,
        )
        if (started) {
            held.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } else {
            carried = null
            head.explain(group, chip)
        }
        return true
    }

    /** What the drag events carry as their local state from here on. */
    internal fun lift(view: View, kind: Kind, group: FilterGroup, chip: FilterChip?): Any =
        Carried(kind, group, chip, view).also { carried = it }

    internal fun onDrag(host: View, event: DragEvent): Boolean {
        val it = carried ?: return false
        when (event.action) {
            DragEvent.ACTION_DRAG_LOCATION -> moveTo(it, host, event.x, event.y)

            DragEvent.ACTION_DRAG_EXITED -> {
                it.moved = true
                it.over = null
                it.leftDownwards = host === row && it.lastY > row.height / 2f
                mark(null)
            }

            DragEvent.ACTION_DRAG_ENDED -> end(it)
        }
        return true
    }

    private fun moveTo(it: Carried, host: View, x: Float, y: Float) {
        if (it.firstHost == null) {
            it.firstHost = host
            it.startX = x
            it.startY = y
        }
        val slop = ViewConfiguration.get(head.context).scaledTouchSlop
        if (host !== it.firstHost || hypot(x - it.startX, y - it.startY) > slop) it.moved = true
        it.lastY = y
        if (!it.moved) return
        it.view.alpha = 0.35f
        it.over = host
        mark(it)
        when (it.kind) {
            Kind.CHIP -> if (host === head.foldUnder) {
                head.foldUnder.boxes[it.group.id]?.let { box ->
                    makeRoom(box, head.foldUnder, it.view, x, y)
                }
                head.foldUnder.pull(it.group.id, x, y)
            }

            Kind.PIN -> if (host === row) {
                makeRoom(pinned, row, it.view, x, row.height / 2f)
                pinnedScroll.pullSideways(row.rectOf(pinnedScroll), x)
            }

            Kind.LINE -> if (host === head.foldUnder) moveLine(it, y)
        }
    }

    /** Puts [view] where the finger is; its neighbours move up. What has no tag keeps its place. */
    private fun makeRoom(box: ViewGroup, host: ViewGroup, view: View, x: Float, y: Float) {
        val target = box.children.firstOrNull {
            it !== view && it.tag != null && host.rectOf(it).contains(x.toInt(), y.toInt())
        } ?: return
        replace(box, view, box.indexOfChild(target))
    }

    private fun moveLine(it: Carried, y: Float) {
        val lines = head.foldUnder.lines
        val target = lines.children.firstOrNull { line ->
            val rect = head.foldUnder.rectOf(line)
            line !== it.view && line.tag != FilterGroup.STATE && line.tag != FilterGroup.SORT &&
                y.toInt() in rect.top..rect.bottom
        } ?: return
        // A tall line under the finger would swap back at once if it changed places too early.
        val rect = head.foldUnder.rectOf(target)
        val down = lines.indexOfChild(target) > lines.indexOfChild(it.view)
        val far = if (down) y > rect.bottom - it.view.height / 2f else y < rect.top + it.view.height / 2f
        if (far) replace(lines, it.view, lines.indexOfChild(target))
    }

    private fun replace(box: ViewGroup, view: View, index: Int) {
        val params = view.layoutParams
        box.removeView(view)
        box.addView(view, index, params)
    }

    private fun mark(it: Carried?) {
        val look = FilterLook(head.context)
        val pinHere = it?.kind == Kind.CHIP && it.over === row
        row.background = if (pinHere) {
            GlowFrame(look.color(ColorRole.DROP_MARK), look.px(Measure.FRAME_OFF), dashed = true)
        } else {
            null
        }
        head.foldUnder.frame(look, dropHere = it?.kind == Kind.PIN && it.over === head.foldUnder)
    }

    private fun end(it: Carried) {
        carried = null
        it.view.alpha = 1f
        mark(null)
        if (it.moved) keep(it) else head.explain(it.group, it.chip)
        // Not at once: the views are still being told that the drag has ended.
        head.post { head.render() }
    }

    private fun keep(it: Carried) {
        val config = head.config
        fun ViewGroup.order() = children.mapNotNull { child -> child.tag as? String }.toList()
        when (it.kind) {
            Kind.CHIP -> if (it.over === row) {
                config.filterPins = (head.pins() + it.pin).distinct()
            } else {
                head.foldUnder.boxes[it.group.id]?.let { box ->
                    config.setFilterChipOrder(it.group.id, box.order())
                }
            }

            Kind.PIN -> if (it.over === row) {
                // A pin that has no place on this tab is not in the row, and must not be lost.
                val shown = pinned.order()
                config.filterPins = shown + (head.pins() - shown.toSet())
            } else if (it.over === head.foldUnder || it.leftDownwards) {
                config.filterPins = head.pins() - it.pin
            }

            Kind.LINE -> config.filterGroupOrder = head.foldUnder.lines.order()
                .filter { id -> id != FilterGroup.STATE && id != FilterGroup.SORT }
        }
    }
}
