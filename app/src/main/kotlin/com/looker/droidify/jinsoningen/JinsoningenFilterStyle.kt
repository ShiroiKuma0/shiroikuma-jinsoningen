/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the colours and measures of the filter look, the
 * tab bar and the menus.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import com.looker.droidify.R
import com.looker.droidify.utility.common.extension.getColorFromAttr
import kotlin.math.roundToInt
import com.google.android.material.R as MaterialR

/** What a role is while 白い熊 has not set it. */
sealed interface RoleDefault {
    /** The accent, or that share of the way from the background to it. Always opaque. */
    data class Accent(val percent: Int = 100) : RoleDefault
    data object Ground : RoleDefault

    /** The background at that opacity: what lies behind still shows through. */
    data class Veil(val percent: Int) : RoleDefault
    data class Fixed(val argb: Int) : RoleDefault
}

private const val HEAVY_GREEN = 0xFF00A550.toInt()
private const val LIGHT_BLUE = 0xFF00B0FF.toInt()
private const val HEAVY_BLUE = 0xFF0066FF.toInt()
private const val ORANGE = 0xFFFF8000.toInt()
private const val ROSE = 0xFFFF3D7F.toInt()
private const val RED = 0xFFFF0000.toInt()
private const val GREY = 0xFF9E9E9E.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

/** The groups the UI page lists the roles in. */
enum class RoleGroup(@param:StringRes val label: Int) {
    HEAD(R.string.fl_roles_head),
    STATES(R.string.fl_roles_states),
    GROUPS(R.string.fl_roles_groups),
    KINDS(R.string.fl_roles_kinds),
    TABS(R.string.fl_roles_tabs),
    MENUS(R.string.fl_roles_menus),
    FILES(R.string.fl_roles_files),
    SHARE(R.string.fl_roles_share),
}

/**
 * Every colour of the filter look, the tab bar, the menus, the file dialog and the share dialog. [key] is stored and exported: never
 * rename one.
 */
enum class ColorRole(
    val key: String,
    val group: RoleGroup,
    @param:StringRes val label: Int,
    val default: RoleDefault,
) {
    FIELD_FRAME("role_field_frame", RoleGroup.HEAD, R.string.fl_role_field_frame, RoleDefault.Accent()),
    FIELD_TEXT("role_field_text", RoleGroup.HEAD, R.string.fl_role_field_text, RoleDefault.Accent()),
    FIELD_HINT("role_field_hint", RoleGroup.HEAD, R.string.fl_role_field_hint, RoleDefault.Accent(55)),
    COUNT_FOUND("role_count_found", RoleGroup.HEAD, R.string.fl_role_count_found, RoleDefault.Accent()),
    COUNT_TOTAL("role_count_total", RoleGroup.HEAD, R.string.fl_role_count_total, RoleDefault.Accent(70)),
    BASE("role_base", RoleGroup.HEAD, R.string.fl_role_base, RoleDefault.Accent()),
    BADGE_GROUND("role_badge_ground", RoleGroup.HEAD, R.string.fl_role_badge_ground, RoleDefault.Accent()),
    BADGE_TEXT("role_badge_text", RoleGroup.HEAD, R.string.fl_role_badge_text, RoleDefault.Ground),
    PANEL_FRAME("role_panel_frame", RoleGroup.HEAD, R.string.fl_role_panel_frame, RoleDefault.Accent()),
    PANEL_GROUND("role_panel_ground", RoleGroup.HEAD, R.string.fl_role_panel_ground, RoleDefault.Ground),
    PANEL_LINE("role_panel_line", RoleGroup.HEAD, R.string.fl_role_panel_line, RoleDefault.Accent(70)),
    HELP("role_help", RoleGroup.HEAD, R.string.fl_role_help, RoleDefault.Accent(78)),
    DROP_MARK("role_drop_mark", RoleGroup.HEAD, R.string.fl_role_drop_mark, RoleDefault.Accent()),

    NOT_INSTALLED("role_state_not_installed", RoleGroup.STATES, R.string.fl_state_not_installed, RoleDefault.Fixed(LIGHT_BLUE)),
    UP_TO_DATE("role_state_up_to_date", RoleGroup.STATES, R.string.fl_state_up_to_date, RoleDefault.Fixed(HEAVY_GREEN)),
    UPDATABLE("role_state_updatable", RoleGroup.STATES, R.string.fl_state_updatable, RoleDefault.Fixed(ORANGE)),

    GROUP_STATE("role_group_state", RoleGroup.GROUPS, R.string.fl_group_state, RoleDefault.Accent()),
    GROUP_CATEGORY("role_group_category", RoleGroup.GROUPS, R.string.fl_group_category, RoleDefault.Fixed(HEAVY_BLUE)),
    GROUP_REPOSITORY("role_group_repository", RoleGroup.GROUPS, R.string.repository, RoleDefault.Fixed(ORANGE)),
    GROUP_SORT("role_group_sort", RoleGroup.GROUPS, R.string.fl_group_sort, RoleDefault.Accent()),

    KIND_WORDS("role_kind_words", RoleGroup.KINDS, R.string.fl_kind_words, RoleDefault.Fixed(LIGHT_BLUE)),
    KIND_SYSTEM("role_kind_system", RoleGroup.KINDS, R.string.fl_kind_system, RoleDefault.Fixed(HEAVY_GREEN)),
    KIND_NET("role_kind_net", RoleGroup.KINDS, R.string.fl_kind_net, RoleDefault.Fixed(HEAVY_BLUE)),
    KIND_PLAY("role_kind_play", RoleGroup.KINDS, R.string.fl_kind_play, RoleDefault.Fixed(ORANGE)),
    KIND_TOOLS("role_kind_tools", RoleGroup.KINDS, R.string.fl_kind_tools, RoleDefault.Accent()),

    TAB_LABEL("role_tab_label", RoleGroup.TABS, R.string.fl_role_tab_label, RoleDefault.Accent()),
    TAB_DIM("role_tab_dim", RoleGroup.TABS, R.string.fl_role_tab_dim, RoleDefault.Accent(82)),
    TAB_FRAME("role_tab_frame", RoleGroup.TABS, R.string.fl_role_tab_frame, RoleDefault.Accent()),
    TAB_EXPLORE("role_tab_explore", RoleGroup.TABS, R.string.available, RoleDefault.Accent()),
    TAB_INSTALLED("role_tab_installed", RoleGroup.TABS, R.string.installed, RoleDefault.Fixed(HEAVY_GREEN)),
    TAB_UPDATES("role_tab_updates", RoleGroup.TABS, R.string.updates, RoleDefault.Fixed(ORANGE)),

    MENU_ROW("role_menu_row", RoleGroup.MENUS, R.string.fl_role_menu_row, RoleDefault.Accent()),
    MENU_VIEW("role_menu_view", RoleGroup.MENUS, R.string.fl_role_menu_view, RoleDefault.Accent()),
    MENU_SYNC("role_menu_sync", RoleGroup.MENUS, R.string.fl_role_menu_sync, RoleDefault.Fixed(HEAVY_GREEN)),
    MENU_SHARE("role_menu_share", RoleGroup.MENUS, R.string.fl_role_menu_share, RoleDefault.Fixed(ORANGE)),

    FILE_SURROUND("role_file_surround", RoleGroup.FILES, R.string.fl_role_file_surround, RoleDefault.Veil(70)),
    FILE_SAVE("role_file_save", RoleGroup.FILES, R.string.fl_role_file_save, RoleDefault.Fixed(ORANGE)),
    FILE_OPEN("role_file_open", RoleGroup.FILES, R.string.fl_role_file_open, RoleDefault.Fixed(LIGHT_BLUE)),
    FILE_DIRECTORY("role_file_directory", RoleGroup.FILES, R.string.fl_role_file_directory, RoleDefault.Fixed(HEAVY_BLUE)),
    FILE_NAME("role_file_name", RoleGroup.FILES, R.string.fl_role_file_name, RoleDefault.Fixed(LIGHT_BLUE)),
    FILE_BOX_FRAME("role_file_box_frame", RoleGroup.FILES, R.string.fl_role_file_box_frame, RoleDefault.Accent(70)),
    FILE_MARK("role_file_mark", RoleGroup.FILES, R.string.fl_role_file_mark, RoleDefault.Accent()),
    FILE_BACK("role_file_back", RoleGroup.FILES, R.string.fl_role_file_back, RoleDefault.Accent(55)),
    FILE_TOOL("role_file_tool", RoleGroup.FILES, R.string.fl_role_file_tool, RoleDefault.Accent()),
    FILE_ROW_LINE("role_file_row_line", RoleGroup.FILES, R.string.fl_role_file_row_line, RoleDefault.Accent(30)),
    FILE_GRIP("role_file_grip", RoleGroup.FILES, R.string.fl_role_file_grip, RoleDefault.Accent()),
    SEARCH_NAME("role_search_name", RoleGroup.FILES, R.string.fl_role_search_name, RoleDefault.Fixed(ROSE)),
    SEARCH_TAGS("role_search_tags", RoleGroup.FILES, R.string.fl_role_search_tags, RoleDefault.Fixed(LIGHT_BLUE)),
    SEARCH_REGEX("role_search_regex", RoleGroup.FILES, R.string.fl_role_search_regex, RoleDefault.Fixed(ORANGE)),
    SEARCH_HOW("role_search_how", RoleGroup.FILES, R.string.fl_role_search_how, RoleDefault.Fixed(HEAVY_BLUE)),
    FOUND_KINDS("role_found_kinds", RoleGroup.FILES, R.string.fl_role_found_kinds, RoleDefault.Fixed(HEAVY_BLUE)),
    FOUND_CODES("role_found_codes", RoleGroup.FILES, R.string.fl_role_found_codes, RoleDefault.Accent()),
    FOUND_YEARS("role_found_years", RoleGroup.FILES, R.string.fl_role_found_years, RoleDefault.Fixed(ORANGE)),
    FOUND_DIRECTORIES("role_found_directories", RoleGroup.FILES, R.string.fl_role_found_directories, RoleDefault.Fixed(WHITE)),
    FOUND_PICTURES("role_found_pictures", RoleGroup.FILES, R.string.fl_role_found_pictures, RoleDefault.Fixed(LIGHT_BLUE)),
    FOUND_VIDEOS("role_found_videos", RoleGroup.FILES, R.string.fl_role_found_videos, RoleDefault.Fixed(ROSE)),
    FOUND_AUDIO("role_found_audio", RoleGroup.FILES, R.string.fl_role_found_audio, RoleDefault.Fixed(ORANGE)),
    FOUND_DOCUMENTS("role_found_documents", RoleGroup.FILES, R.string.fl_role_found_documents, RoleDefault.Accent()),
    FOUND_ARCHIVES("role_found_archives", RoleGroup.FILES, R.string.fl_role_found_archives, RoleDefault.Accent(55)),
    FOUND_APPS("role_found_apps", RoleGroup.FILES, R.string.fl_role_found_apps, RoleDefault.Fixed(RED)),
    FOUND_OTHER("role_found_other", RoleGroup.FILES, R.string.fl_role_found_other, RoleDefault.Fixed(GREY)),

    SHARE_GRIP("role_share_grip", RoleGroup.SHARE, R.string.fl_role_share_grip, RoleDefault.Accent()),
    SHARE_LINE("role_share_line", RoleGroup.SHARE, R.string.fl_role_share_line, RoleDefault.Accent(70)),
    SHARE_TILE("role_share_tile", RoleGroup.SHARE, R.string.fl_role_share_tile, RoleDefault.Accent(70)),
    SHARE_SWITCH_OFF("role_share_switch_off", RoleGroup.SHARE, R.string.fl_role_share_switch_off, RoleDefault.Accent(55)),
    SHARE_CAUTION("role_share_caution", RoleGroup.SHARE, R.string.fl_role_share_caution, RoleDefault.Fixed(ORANGE)),
    SHARE_COUNT_TEXT("role_share_count_text", RoleGroup.SHARE, R.string.fl_role_share_count_text, RoleDefault.Accent(78)),
    SHARE_COUNT_GROUND("role_share_count_ground", RoleGroup.SHARE, R.string.fl_role_share_count_ground, RoleDefault.Ground),
}

/** A size of the filter look, stored in hundredths of its [unit]. [key] is never renamed either. */
enum class Measure(
    val key: String,
    @param:StringRes val label: Int,
    val default: Int,
    val range: IntRange,
    val step: Int,
    val unit: String = "dp",
) {
    FRAME_OFF("measure_frame_off", R.string.fl_measure_frame_off, 125, 50..400, 25),
    FRAME_ON("measure_frame_on", R.string.fl_measure_frame_on, 300, 100..600, 25),
    GLOW("measure_glow", R.string.fl_measure_glow, 500, 0..1200, 50),
    GLOW_STRENGTH("measure_glow_strength", R.string.fl_measure_glow_strength, 7000, 0..10000, 500, "%"),
    CHIP_HEIGHT("measure_chip_height", R.string.fl_measure_chip_height, 3000, 2200..4400, 100),
    CHIP_TEXT("measure_chip_text", R.string.fl_measure_chip_text, 1300, 900..2000, 50, "sp"),
    FIELD_HEIGHT("measure_field_height", R.string.fl_measure_field_height, 4400, 3200..6000, 100),
    BAR_HEIGHT("measure_bar_height", R.string.fl_measure_bar_height, 500, 200..1400, 50),
    BAR_CHOSEN("measure_bar_chosen", R.string.fl_measure_bar_chosen, 900, 300..2000, 50),
    BAR_DIM("measure_bar_dim", R.string.fl_measure_bar_dim, 3800, 0..10000, 100, "%"),
    BAR_MIN("measure_bar_min", R.string.fl_measure_bar_min, 1400, 400..4800, 100),
    ROUND_BUTTON("measure_round_button", R.string.fl_measure_round_button, 3400, 2600..5200, 100),
    BADGE("measure_badge", R.string.fl_measure_badge, 1600, 1000..2600, 100),
    PANEL_RADIUS("measure_panel_radius", R.string.fl_measure_panel_radius, 1400, 0..3200, 100),
    TAB_TEXT("measure_tab_text", R.string.fl_measure_tab_text, 1500, 1000..2200, 50, "sp"),
}

/**
 * The colours, measures and typefaces of one drawing pass. Under the Light theme the roles stand
 * down like every other knob: the accent ones answer from the theme, the meaning ones keep their
 * defaults.
 */
internal class FilterLook(private val context: Context) {
    private val ui = JinsoningenUi.get(context)
    private val density = context.resources.displayMetrics.density

    val regular: Typeface
    val bold: Typeface

    init {
        val family = if (ui.houseThemeActive) {
            JinsoningenFonts.typeface(context, ui.fontFamilyId)
        } else {
            null
        }
        val italic = if (ui.houseThemeActive && ui.fontItalic) Typeface.ITALIC else Typeface.NORMAL
        regular = Typeface.create(family ?: Typeface.DEFAULT, italic)
        bold = Typeface.create(family ?: Typeface.DEFAULT, Typeface.BOLD or italic)
    }

    fun color(role: ColorRole): Int {
        if (ui.houseThemeActive) return ui.role(role)
        return when (val default = role.default) {
            is RoleDefault.Accent -> ColorUtils.blendARGB(
                attr(MaterialR.attr.colorSurface),
                attr(android.R.attr.colorPrimary),
                default.percent / 100f,
            )

            RoleDefault.Ground -> attr(MaterialR.attr.colorSurface)
            is RoleDefault.Veil -> ColorUtils.setAlphaComponent(
                attr(MaterialR.attr.colorSurface),
                default.percent * 255 / 100,
            )

            is RoleDefault.Fixed -> default.argb
        }
    }

    /** The background of the screen the head lies on. */
    val ground: Int
        get() = if (ui.houseThemeActive) ui.background else attr(MaterialR.attr.colorSurfaceContainer)

    private fun attr(res: Int): Int = context.getColorFromAttr(res).defaultColor

    fun dp(value: Float): Int = (value * density).roundToInt()

    fun fraction(measure: Measure): Float = ui.measure(measure) / 100f

    /** In pixels. */
    fun px(measure: Measure): Float = when (measure.unit) {
        "sp" -> ui.measure(measure) * density * context.resources.configuration.fontScale
        else -> ui.measure(measure) * density
    }

    /** How far a frame stays inside its view, so that lighting it moves nothing. */
    val inset: Float get() = px(Measure.GLOW)

    val chipHeight: Int get() = (px(Measure.CHIP_HEIGHT) + 2 * inset).roundToInt()
    val roundButton: Int get() = (px(Measure.ROUND_BUTTON) + 2 * inset).roundToInt()

    fun glowOf(ink: Int): Int =
        ColorUtils.setAlphaComponent(ink, (Color.alpha(ink) * fraction(Measure.GLOW_STRENGTH)).roundToInt())

    /** [on]: the thick frame with a soft glow; otherwise the thin one. Never a fill. */
    fun frame(ink: Int, on: Boolean): Drawable = GlowFrame(
        ink = ink,
        stroke = px(if (on) Measure.FRAME_ON else Measure.FRAME_OFF),
        inset = inset,
        glow = if (on) px(Measure.GLOW) else 0f,
        glowInk = glowOf(ink),
    )

    fun icon(@DrawableRes res: Int, ink: Int): Drawable? =
        AppCompatResources.getDrawable(context, res)?.mutate()?.also { it.setTint(ink) }

    /** An icon before the text, sized by it. */
    fun lead(view: TextView, @DrawableRes res: Int, ink: Int) {
        val side = (view.textSize * 1.25f).roundToInt()
        val icon = icon(res, ink)?.also { it.setBounds(0, 0, side, side) }
        // Not the relative form: a view that is measured before it is attached would leave it out.
        val mirrored = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        view.setCompoundDrawables(icon.takeUnless { mirrored }, null, icon.takeIf { mirrored }, null)
        view.compoundDrawablePadding = dp(6f)
    }
}

/** An outline drawn [inset] inside its bounds, so that its glow stays within the view. */
internal class GlowFrame(
    ink: Int,
    private val stroke: Float,
    private val inset: Float = 0f,
    glow: Float = 0f,
    glowInk: Int = ink,
    /** Null: fully round. */
    private val radius: Float? = null,
    private val ground: Int = Color.TRANSPARENT,
    dashed: Boolean = false,
) : Drawable() {
    private val rect = RectF()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ground }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = ink
        if (glow > 0f) setShadowLayer(glow, 0f, 0f, glowInk)
        if (dashed) pathEffect = DashPathEffect(floatArrayOf(stroke * 3, stroke * 2.5f), 0f)
    }

    override fun draw(canvas: Canvas) {
        val edge = inset + stroke / 2f
        rect.set(bounds)
        rect.inset(edge, edge)
        if (rect.width() <= 0 || rect.height() <= 0) return
        val round = radius ?: (rect.height() / 2f)
        if (ground != Color.TRANSPARENT) canvas.drawRoundRect(rect, round, round, fill)
        canvas.drawRoundRect(rect, round, round, paint)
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
