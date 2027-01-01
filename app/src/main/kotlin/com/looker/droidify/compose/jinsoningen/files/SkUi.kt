/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the colours and measures of the file and share dialogs, taken
 * from this app's own knobs.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.files

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.looker.droidify.jinsoningen.ColorRole
import com.looker.droidify.jinsoningen.ColorSlot
import com.looker.droidify.jinsoningen.LocalJinsoningenUi
import com.looker.droidify.jinsoningen.Measure
import com.looker.droidify.jinsoningen.RoleDefault

/**
 * What the ported files call a role, and the knob of this app that answers for it: a general colour
 * ([slot]) or a [ColorRole] of the UI page's “Filters” section.
 */
internal enum class SkRole(val slot: ColorSlot? = null, val role: ColorRole? = null) {
    GROUND(ColorSlot.BACKGROUND),
    WARNING(ColorSlot.WARN),
    PROGRESS(ColorSlot.ACCENT),
    TEXT_NOTE(ColorSlot.TEXT_DIM),
    TEXT_UNSET(ColorSlot.WARN),
    FIELD_FRAME(role = ColorRole.FIELD_FRAME),
    FIELD_TEXT(role = ColorRole.FIELD_TEXT),
    FIELD_CURSOR(ColorSlot.ACCENT),
    PILL_FRAME(ColorSlot.BORDER),
    PILL_TEXT(ColorSlot.ACCENT),
    PILL_GROUND(ColorSlot.BACKGROUND),
    PILL_DESTRUCTIVE(ColorSlot.WARN),
    SLIDER_TRACK(ColorSlot.TEXT_DIM),
    DIALOG_GROUND(ColorSlot.SURFACE),
    DIALOG_FRAME(ColorSlot.BORDER),
    DIALOG_TITLE(ColorSlot.ACCENT),
    DIALOG_TEXT(ColorSlot.TEXT),
    MENU_GROUND(role = ColorRole.PANEL_GROUND),
    MENU_FRAME(role = ColorRole.PANEL_FRAME),
    MENU_LABEL(role = ColorRole.MENU_ROW),
    LIST_PRIMARY(ColorSlot.TEXT),
    LIST_SECONDARY(ColorSlot.TEXT_DIM),
    LIST_DIVIDER(role = ColorRole.PANEL_LINE),
    FILTER_ON(role = ColorRole.BASE),
    FILTER_OFF(role = ColorRole.PANEL_LINE),
    FILTER_GLOW(role = ColorRole.BASE),
    FILTER_BADGE(role = ColorRole.BADGE_GROUND),
    FILTER_COUNT(role = ColorRole.COUNT_FOUND),
    FILE_SURROUND(role = ColorRole.FILE_SURROUND),
    FILE_SAVE(role = ColorRole.FILE_SAVE),
    FILE_OPEN(role = ColorRole.FILE_OPEN),
    FILE_DIRECTORY(role = ColorRole.FILE_DIRECTORY),
    FILE_NAME(role = ColorRole.FILE_NAME),
    FILE_BOX_FRAME(role = ColorRole.FILE_BOX_FRAME),
    FILE_MARK(role = ColorRole.FILE_MARK),
    FILE_BACK(role = ColorRole.FILE_BACK),
    FILE_TOOL(role = ColorRole.FILE_TOOL),
    FILE_ROW_LINE(role = ColorRole.FILE_ROW_LINE),
    FILE_GRIP(role = ColorRole.FILE_GRIP),
    SEARCH_NAME(role = ColorRole.SEARCH_NAME),
    SEARCH_TAGS(role = ColorRole.SEARCH_TAGS),
    SEARCH_REGEX(role = ColorRole.SEARCH_REGEX),
    SEARCH_HOW(role = ColorRole.SEARCH_HOW),
    FOUND_KINDS(role = ColorRole.FOUND_KINDS),
    FOUND_CODES(role = ColorRole.FOUND_CODES),
    FOUND_YEARS(role = ColorRole.FOUND_YEARS),
    FOUND_DIRECTORIES(role = ColorRole.FOUND_DIRECTORIES),
    FOUND_PICTURES(role = ColorRole.FOUND_PICTURES),
    FOUND_VIDEOS(role = ColorRole.FOUND_VIDEOS),
    FOUND_AUDIO(role = ColorRole.FOUND_AUDIO),
    FOUND_DOCUMENTS(role = ColorRole.FOUND_DOCUMENTS),
    FOUND_ARCHIVES(role = ColorRole.FOUND_ARCHIVES),
    FOUND_APPS(role = ColorRole.FOUND_APPS),
    FOUND_OTHER(role = ColorRole.FOUND_OTHER),
    ACCENT(ColorSlot.ACCENT),
    CHIP_FRAME(ColorSlot.BORDER),
    SWITCH_ON(ColorSlot.ACCENT),
    SWITCH_OFF(role = ColorRole.SHARE_SWITCH_OFF),
    ICON_VIEW(role = ColorRole.MENU_VIEW),
    ICON_SHARE(role = ColorRole.MENU_SHARE),
    ICON_CALL(role = ColorRole.KIND_SYSTEM),
    ICON_CONTACT(role = ColorRole.KIND_WORDS),
    ICON_BLOCK(role = ColorRole.SEARCH_NAME),
    ICON_DELETE(ColorSlot.WARN),
    SHARE_GRIP(role = ColorRole.SHARE_GRIP),
    SHARE_LINE(role = ColorRole.SHARE_LINE),
    SHARE_TILE(role = ColorRole.SHARE_TILE),
    SHARE_CAUTION(role = ColorRole.SHARE_CAUTION),
    COUNT_TEXT(role = ColorRole.SHARE_COUNT_TEXT),
    COUNT_GROUND(role = ColorRole.SHARE_COUNT_GROUND),
}

/** The measures the ported files ask for. */
internal enum class SkSize(val measure: Measure? = null) {
    LABEL_SIZE,
    NOTE_SIZE,
    HEADING_SIZE,
    HEADING_WEIGHT,
    DIALOG_FRAME,
    DIALOG_RADIUS,
    PILL_MAIN(Measure.FRAME_ON),
    PILL_REGULAR(Measure.FRAME_OFF),
    MENU_FRAME(Measure.FRAME_OFF),
    FILTER_ON_FRAME(Measure.FRAME_ON),
    FILTER_OFF_FRAME(Measure.FRAME_OFF),
    FILTER_GLOW(Measure.GLOW_STRENGTH),
    FILTER_BAR(Measure.BAR_HEIGHT),
    FILTER_BAR_CHOSEN(Measure.BAR_CHOSEN),
    FILTER_DIM(Measure.BAR_DIM),
    FILTER_BADGE(Measure.BADGE),
    FILTER_CHIP(Measure.CHIP_HEIGHT),
    FILTER_TEXT(Measure.CHIP_TEXT),
}

internal object SkUi {
    /** The file dialog's own memory: a thing of this install, so not in the file that is exported. */
    const val APP_PREFS = "jinsoningen_files"

    /** Under the Light theme the knobs stand down, as everywhere, and the theme's colours answer. */
    @Composable
    fun color(of: SkRole): Color {
        val ui = LocalJinsoningenUi.current
        if (ui.houseThemeActive) return Color(of.role?.let(ui::role) ?: ui.colorOf(of.slot!!))
        val scheme = MaterialTheme.colorScheme
        return when (of.slot) {
            ColorSlot.BACKGROUND, ColorSlot.SURFACE -> scheme.surface
            ColorSlot.TEXT -> scheme.onSurface
            ColorSlot.TEXT_DIM -> scheme.onSurfaceVariant
            ColorSlot.ACCENT, ColorSlot.BORDER, ColorSlot.ICON -> scheme.primary
            ColorSlot.DIVIDER -> scheme.outlineVariant
            ColorSlot.WARN -> scheme.error
            null -> when (val default = of.role!!.default) {
                is RoleDefault.Accent -> lerp(scheme.surface, scheme.primary, default.percent / 100f)
                RoleDefault.Ground -> scheme.surface
                is RoleDefault.Veil -> scheme.surface.copy(alpha = default.percent / 100f)
                // White would not be seen on a light ground.
                is RoleDefault.Fixed -> Color(default.argb).let { if (it == Color.White) scheme.onSurface else it }
            }
        }
    }

    @Composable
    fun size(of: SkSize): Float {
        val ui = LocalJinsoningenUi.current
        return when (of) {
            SkSize.LABEL_SIZE -> ui.fontSize.toFloat()
            SkSize.NOTE_SIZE -> ui.labelSize.toFloat()
            SkSize.HEADING_SIZE -> ui.headingSize.toFloat()
            SkSize.HEADING_WEIGHT -> ui.headingWeight.toFloat()
            // As the app's other dialogs: a frame is never missing on a black ground.
            SkSize.DIALOG_FRAME -> maxOf(ui.borderWidth, 2).toFloat()
            SkSize.DIALOG_RADIUS -> ui.cornerRadius.toFloat()
            else -> ui.measure(of.measure!!)
        }
    }

    @Composable
    fun dp(of: SkSize): Dp = size(of).dp
}
