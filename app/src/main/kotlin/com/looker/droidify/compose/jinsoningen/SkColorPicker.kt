/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the one colour picker, of the UI page and of a share pill.
 * Ported from 白い熊 走査, sk/SkPickers.kt.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.R
import com.looker.droidify.compose.jinsoningen.files.SkDialog
import com.looker.droidify.compose.jinsoningen.files.SkPill
import com.looker.droidify.compose.jinsoningen.files.SkRole
import com.looker.droidify.compose.jinsoningen.files.SkSize
import com.looker.droidify.compose.jinsoningen.files.SkSwatch
import com.looker.droidify.compose.jinsoningen.files.SkTextField
import com.looker.droidify.compose.jinsoningen.files.SkUi
import com.looker.droidify.jinsoningen.LocalJinsoningenUi

/**
 * Asks for a colour, beginning with [start]. At the top the [preview], which follows every movement and stays in sight; then
 * the [swatches], or the colours chosen before (one tap takes one); the sliders — red, green, blue and, with [alpha], how
 * solid it is —; and the colour as a number, to be read or written. All of them follow each other.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkColorPicker(title: String, start: Int, alpha: Boolean = true, swatches: List<Int>? = null, preview: @Composable (Int) -> Unit = { ColorSample(it) }, onCancel: () -> Unit, onPicked: (Int) -> Unit) {
    var argb by remember { mutableIntStateOf(start) }
    fun apply(v: Int) { argb = v }
    SkDialog(
        onDismiss = onCancel,
        title = title,
        icon = Icons.Rounded.Palette,
        wide = true,
        pinned = { preview(argb); Spacer(Modifier.height(12.dp)) },
        buttons = {
            SkPill(stringResource(R.string.cancel)) { onCancel() }
            SkPill(stringResource(R.string.ok), main = true) { onPicked(argb) }
        },
    ) {
        // The colours chosen before, newest first; the two primaries stand in until there are some.
        val colours = stringResource(R.string.sk_share_color)
        val recent = swatches ?: LocalJinsoningenUi.current.recentColors
        if (swatches == null) {
            Text(stringResource(R.string.sk_ui_color_recent), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            Spacer(Modifier.height(4.dp))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            recent.forEachIndexed { i, c -> SkSwatch(Color(c), 34.dp, Modifier.selectable(c == argb, role = Role.RadioButton) { apply(c) }.semantics { contentDescription = "$colours ${i + 1}" }, chosen = c == argb) }
        }
        Spacer(Modifier.height(8.dp))
        Channel(stringResource(R.string.sk_ui_color_red), (argb shr 16) and 0xFF) { apply((argb and 0xFF00FFFF.toInt()) or (it shl 16)) }
        Channel(stringResource(R.string.sk_ui_color_green), (argb shr 8) and 0xFF) { apply((argb and 0xFFFF00FF.toInt()) or (it shl 8)) }
        Channel(stringResource(R.string.sk_ui_color_blue), argb and 0xFF) { apply((argb and 0xFFFFFF00.toInt()) or it) }
        if (alpha) Channel(stringResource(R.string.sk_ui_color_alpha), (argb ushr 24) and 0xFF) { apply((argb and 0x00FFFFFF) or (it shl 24)) }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkSwatch(Color(argb), 34.dp)
            Spacer(Modifier.width(8.dp))
            HexField(argb, alpha) { apply(it) }
        }
    }
}

/** The colour as a ground, as a frame and as text, on the page's ground. */
@Composable
private fun ColorSample(argb: Int) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(SkUi.color(SkRole.GROUND)).border(1.25.dp, SkUi.color(SkRole.DIALOG_FRAME), shape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(8.dp)).background(Color(argb)))
        Box(Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(8.dp)).border(3.dp, Color(argb), RoundedCornerShape(8.dp)))
        Column {
            Text(stringResource(R.string.sk_ui_color_sample), color = Color(argb), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold)
            Text(hex(argb), color = Color(argb), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontFamily = FontFamily.Monospace)
        }
    }
}

/** A colour written as #RRGGBB, or with [alpha] also as #AARRGGBB; null while it is not one. */
internal fun skReadHex(text: String, alpha: Boolean): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.any { it !in '0'..'9' && it.lowercaseChar() !in 'a'..'f' }) return null
    return when (digits.length) { 6 -> digits.toLong(16).toInt() or 0xFF000000.toInt(); 8 -> if (alpha) digits.toLong(16).toInt() else null; else -> null }
}

/** The number of the colour. What is being typed stays as it is, and counts as soon as it is a colour; any other change is written into it. */
@Composable
private fun HexField(argb: Int, alpha: Boolean, onChange: (Int) -> Unit) {
    fun written(v: Int) = if (alpha) hex(v) else "#" + hex(v).takeLast(6)
    var text by remember { mutableStateOf(written(argb)) }
    LaunchedEffect(argb) { if (skReadHex(text, alpha) != argb) text = written(argb) }
    val hint = if (alpha) "#AARRGGBB" else "#RRGGBB"
    SkTextField(text, { typed -> text = typed.trim().take(9); skReadHex(text, alpha)?.takeIf { it != argb }?.let(onChange) }, singleLine = true, hint = hint)
}

@Composable
private fun Channel(name: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.width(64.dp), maxLines = 1)
        Slider(value = value.toFloat(), onValueChange = { onChange(Math.round(it).coerceIn(0, 255)) }, valueRange = 0f..255f, modifier = Modifier.weight(1f).height(34.dp).semantics { contentDescription = name },
            colors = SliderDefaults.colors(thumbColor = SkUi.color(SkRole.ACCENT), activeTrackColor = SkUi.color(SkRole.ACCENT), inactiveTrackColor = SkUi.color(SkRole.SLIDER_TRACK).copy(alpha = 0.4f)))
        Text("$value", color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(36.dp).padding(start = 6.dp))
    }
}

private fun hex(argb: Int): String = "#%08X".format(argb)
