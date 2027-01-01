/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the pill, the small dialog and the field of the file
 * dialog. Ported from 白い熊 走査, sk/SkWidgets.kt.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.files

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** What is disabled is drawn at 38 %. */
internal const val SK_DISABLED = 0.38f

internal fun skPillShape(): Shape = CircleShape

/** The frame of a pill: 3 dp for the main action of a block, 1.25 dp for every other, both settable. */
@Composable
internal fun skPillWidth(main: Boolean): Dp = SkUi.dp(if (main) SkSize.PILL_MAIN else SkSize.PILL_REGULAR)

@Composable
internal fun Modifier.skPillFrame(main: Boolean, color: Color, shape: Shape = skPillShape()): Modifier {
    val width = skPillWidth(main)
    return if (width.value <= 0f) this else border(width, color, shape)
}

/**
 * The button of the theme: an outlined pill that hugs its label, never filled. [main] is the one
 * action its block is for (thick frame, bold); [opens] adds the › of a row that leads somewhere;
 * a [destructive] pill lends its red to frame and label.
 */
@Composable
internal fun SkPill(
    label: String,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    opens: Boolean = false,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    textSize: TextUnit = SkUi.size(SkSize.LABEL_SIZE).sp,
    /** Stands in the place of the [icon], in its own colours. */
    picture: ImageBitmap? = null,
    /** What a long press does — it also works while the pill is not [enabled], so that it can say what the pill is for. */
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val ink = SkUi.color(if (destructive) SkRole.PILL_DESTRUCTIVE else SkRole.PILL_TEXT)
    val frame = SkUi.color(if (destructive) SkRole.PILL_DESTRUCTIVE else SkRole.PILL_FRAME)
    val shape = skPillShape()
    Row(
        modifier
            .alpha(if (enabled) 1f else SK_DISABLED)
            .clip(shape)
            .background(SkUi.color(SkRole.PILL_GROUND))
            .skPillFrame(main, frame, shape)
            .then(
                if (onLongClick == null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                else Modifier.combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = { if (enabled) onClick() }),
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (picture != null || icon != null) {
            val size = Modifier.size(skIconSize(textSize))
            if (picture != null) Image(picture, null, size) else if (icon != null) Icon(icon, null, tint = iconTint ?: ink, modifier = size)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label, color = ink, fontSize = textSize, fontWeight = if (main) FontWeight.Bold else FontWeight.Normal,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = if (fillWidth) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
        )
        if (opens) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.size(skIconSize(textSize)))
        }
    }
}

/** An icon beside a label: as tall as the label's line (1.25 × its size), never under 18 dp. */
@Composable
internal fun skIconSize(textSize: TextUnit): Dp = with(LocalDensity.current) { maxOf((textSize * 1.25f).toDp(), 18.dp) }

/**
 * The dialog of the theme: its ground, a frame, a bold title, the text in the dialog's colour, and
 * pills for buttons. The main button comes last in [buttons].
 */
@Composable
internal fun SkDialog(
    onDismiss: () -> Unit,
    title: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    wide: Boolean = false,
    /** The size of the page, for a long list that is leafed through; the buttons stay at the foot. */
    page: Boolean = false,
    /** False where [content] scrolls by itself, a lazy list on a [page]. */
    scrolls: Boolean = true,
    warns: Boolean = false,
    pinned: (@Composable ColumnScope.() -> Unit)? = null,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = !wide && !page)) {
        SkDialogPanel(
            Modifier.then(if (page) Modifier.fillMaxSize().padding(6.dp) else if (wide) Modifier.padding(horizontal = 16.dp).widthIn(max = 560.dp) else Modifier),
            title, icon, iconTint, buttons, warns, pinned, page, scrolls, content,
        )
    }
}

/** The panel of [SkDialog]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkDialogPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    buttons: @Composable RowScope.() -> Unit,
    warns: Boolean = false,
    pinned: (@Composable ColumnScope.() -> Unit)? = null,
    page: Boolean = false,
    scrolls: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A dialog that reports a failure lends the warning's red to its frame and title.
    val edge = SkUi.color(if (warns) SkRole.TEXT_UNSET else SkRole.DIALOG_FRAME)
    val head = SkUi.color(if (warns) SkRole.TEXT_UNSET else SkRole.DIALOG_TITLE)
    val shape = RoundedCornerShape(SkUi.dp(SkSize.DIALOG_RADIUS))
    val frame = SkUi.dp(SkSize.DIALOG_FRAME)
    Column(
        modifier.fillMaxWidth().clip(shape).background(SkUi.color(SkRole.DIALOG_GROUND))
            .then(if (frame.value > 0f) Modifier.border(frame, edge, shape) else Modifier)
            .padding(if (page) 14.dp else 20.dp),
    ) {
        if (title != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val size = SkUi.size(SkSize.HEADING_SIZE).sp
                if (icon != null) {
                    Icon(icon, null, tint = iconTint ?: head, modifier = Modifier.size(skIconSize(size)))
                    Spacer(Modifier.width(10.dp))
                }
                Text(title, color = head, fontSize = size, fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT).toInt()),
                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = TextUnit.Unspecified))
            }
            Spacer(Modifier.height(12.dp))
        }
        CompositionLocalProvider(
            LocalContentColor provides SkUi.color(SkRole.DIALOG_TEXT),
            LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(lineHeight = TextUnit.Unspecified, color = SkUi.color(SkRole.DIALOG_TEXT)),
        ) {
            // What is pinned stays in sight above the part that scrolls.
            pinned?.invoke(this@Column)
            Column(Modifier.weight(1f, fill = page).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)) { content() }
        }
        Spacer(Modifier.height(16.dp))
        // Pills wrap under each other when a translation makes them too wide for one line.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons()
        }
    }
}

/** A field to write in, in the theme's field roles. */
@Composable
internal fun SkTextField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, singleLine: Boolean = false, hint: String = "") {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.fillMaxWidth().border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(SkRole.FIELD_FRAME), shape).padding(horizontal = 12.dp, vertical = 10.dp)) {
        if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().then(if (singleLine) Modifier else Modifier.heightIn(min = 72.dp)), singleLine = singleLine,
            textStyle = LocalTextStyle.current.copy(color = SkUi.color(SkRole.FIELD_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp), cursorBrush = SolidColor(SkUi.color(SkRole.FIELD_CURSOR)),
        )
    }
}

/**
 * The switch of the theme: an outlined pill with a solid dot, right and in the "on" colour when on,
 * left and in the opaque dim yellow when off. Nothing is filled in either state.
 */
@Composable
internal fun SkSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    val width = if (small) 44.dp else 52.dp
    val height = if (small) 24.dp else 28.dp
    val at by animateFloatAsState(if (checked) 1f else 0f, tween(180, easing = FastOutSlowInEasing), label = "switch")
    val color = SkUi.color(if (checked) SkRole.SWITCH_ON else SkRole.SWITCH_OFF)
    val outline = 2.dp
    val click = if (onCheckedChange == null) Modifier
    else Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    Canvas(modifier.alpha(if (enabled) 1f else SK_DISABLED).clip(RoundedCornerShape(50)).then(click).size(width, height)) {
        val stroke = outline.toPx()
        val h = size.height
        if (stroke > 0f) {
            drawRoundRect(
                color, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, h - stroke),
                cornerRadius = CornerRadius((h - stroke) / 2), style = Stroke(stroke),
            )
        }
        val radius = h * 0.46f / 2
        val inset = h / 2
        drawCircle(color, radius, Offset(inset + (size.width - 2 * inset) * at, h / 2))
    }
}

/** A small square of [color] with a frame, so that black on black is still seen as a swatch. The [chosen] one has a ring around it, with the ground between. */
@Composable
internal fun SkSwatch(color: Color, size: Dp = 28.dp, modifier: Modifier = Modifier, chosen: Boolean = false) {
    val shape = RoundedCornerShape(6.dp)
    Box(modifier.size(size).clip(shape).then(if (chosen) Modifier.border(3.dp, SkUi.color(SkRole.ACCENT), shape).padding(5.dp) else Modifier).background(color).border(1.25.dp, SkUi.color(SkRole.CHIP_FRAME), shape))
}
