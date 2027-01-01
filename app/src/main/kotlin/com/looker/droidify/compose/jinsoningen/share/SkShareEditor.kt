/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the editor of a pill of the share dialog.
 * Ported from 白い熊 走査, sk/SkShareEditor.kt; the names are kept, so that a later change there can be compared.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.share

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.R
import com.looker.droidify.compose.jinsoningen.SkColorPicker
import com.looker.droidify.compose.jinsoningen.files.SK_DISABLED
import com.looker.droidify.compose.jinsoningen.files.SkDialog
import com.looker.droidify.compose.jinsoningen.files.SkFileKind
import com.looker.droidify.compose.jinsoningen.files.SkPill
import com.looker.droidify.compose.jinsoningen.files.SkRole
import com.looker.droidify.compose.jinsoningen.files.SkSwitch
import com.looker.droidify.compose.jinsoningen.files.SkTextField
import com.looker.droidify.compose.jinsoningen.files.SkUi
import com.looker.droidify.compose.jinsoningen.files.rememberFileChoice
import com.looker.droidify.compose.jinsoningen.files.skIconSize
import com.looker.droidify.compose.jinsoningen.files.skPillFrame
import com.looker.droidify.compose.jinsoningen.files.skPillShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The editor of a pill of the share dialog, an app or a direct target: "Edit…" in the menu of a long press. The form was
 * chosen by 白い熊 on 2026-12-31 and is the same in every sister app (the theme's "The editor of a share pill"): everything
 * open, nothing behind a further tap. This is the reference for apps built with Compose.
 *
 * It opens by itself, on a target that [isNew], when the app that was asked for a destination says that it is a protected
 * one. Nothing is written before Save; Cancel keeps nothing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkShareEditor(of: SkShareTarget, isNew: Boolean, isProtected: Boolean, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val before = remember { if (isNew) null else SkShareTargets.edits[of.key] }
    var target by remember { mutableStateOf(of) }
    var warned by remember { mutableStateOf(isProtected) }
    var name by remember { mutableStateOf(of.shownName(before)) }
    var icon by remember { mutableStateOf(before?.icon) }
    var picture by remember { mutableStateOf(before?.picture) }
    var color by remember { mutableStateOf(before?.color) }
    var frame by remember { mutableStateOf(before?.frame == true) }
    var text by remember { mutableStateOf(before?.text == true) }
    var picking by remember { mutableStateOf(false) }
    var listing by remember { mutableStateOf(false) }
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    val unnamed = stringResource(R.string.sk_share_unnamed); val exists = R.string.sk_share_exists; val gone = R.string.sk_share_app_gone

    // only what differs from the pill as it is by itself
    val edit = SkShareEdit(name.trim().takeIf { it.isNotEmpty() && it != target.label }, icon, picture, color, color != null && frame, color != null && text).takeIf { it.changed }

    val choose = rememberLauncherForActivityResult(SkPickDestination()) { picked ->
        val old = target.link
        if (picked != null && old != null) {
            val link = SkShareLink(old.app, picked.destination, picked.label ?: unnamed, picked.picture)
            if (link.key != of.key && SkShareTargets.links.any { it.key == link.key }) SkShareStore.say(context, exists)
            else {
                // a name of one's own stays, the name of the old destination does not
                if (edit?.name == null) name = link.name
                target = SkShareTarget(link.key, link.name, target.icon, null, link)
                warned = picked.isProtected
            }
        }
    }
    val unread = R.string.sk_share_picture_unread
    fun take(make: () -> SkSharePicture?) { scope.launch { val made = withContext(Dispatchers.IO) { make() }; if (made != null) { picture = made; icon = null } else SkShareStore.say(context, unread) } }
    val choosePicture = rememberFileChoice(SkFileKind.PICTURE) { uri -> take { SkShareIcons.ofFile(context, uri) } }
    fun save() {
        val link = target.link
        if (link == null) SkShareTargets.storeEdit(target.key, edit)
        else if (!SkShareTargets.save(if (isNew) null else of.key, link, edit)) { SkShareStore.say(context, exists); return }
        onSaved()
    }

    // the pill itself is the preview, as it will look with the two switches
    if (picking) SkColorPicker(
        stringResource(R.string.sk_share_color), color ?: SkUi.color(SkRole.MENU_LABEL).toArgb(), alpha = false, swatches = SK_SHARE_COLORS,
        preview = { SkSharePreview(target, SkShareEdit(edit?.name, icon, picture, it, frame, text)) }, onCancel = { picking = false },
    ) { color = it; picking = false }
    if (listing) SkAppIconDialog(onDismiss = { listing = false }) { id -> listing = false; take { SkShareIcons.ofApp(context, id) } }

    SkDialog(onDismiss = onDismiss, title = stringResource(R.string.sk_share_editor), icon = Icons.Rounded.Edit, wide = true, buttons = {
        Foot(
            reset = if (edit == null) null else ({ name = target.label; icon = null; picture = null; color = null; frame = false; text = false }),
            save = stringResource(if (isNew) R.string.sk_share_editor_add else R.string.sk_files_save), onCancel = onDismiss, onSave = ::save,
        )
    }) {
        if (warned) {
            val ink = SkUi.color(SkRole.SHARE_CAUTION)
            Row(Modifier.fillMaxWidth().border(1.25.dp, ink, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, null, tint = ink, modifier = Modifier.size(skIconSize(14.sp)))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.sk_share_protected), color = ink, fontSize = 14.sp)
            }
            Spacer(Modifier.height(8.dp))
        }
        // the pill as it will be
        SkSharePreview(target, edit)

        target.link?.let { link ->
            Caption(R.string.sk_share_send_to)
            Row(
                Modifier.fillMaxWidth().clip(skPillShape()).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(false, SkUi.color(SkRole.PILL_FRAME))
                    .clickable(role = Role.Button) { runCatching { choose.launch(link.app to link.destination) }.onFailure { SkShareStore.say(context, gone) } }
                    .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val app = target.icon
                if (app != null) Image(app, null, Modifier.size(22.dp)) else Icon(Icons.Rounded.Share, null, tint = SkUi.color(SkRole.PILL_TEXT), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(link.name, color = SkUi.color(SkRole.PILL_TEXT), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("›", color = SkUi.color(SkRole.PILL_TEXT), fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }

        Caption(R.string.sk_share_name)
        SkTextField(name, { name = it }, singleLine = true, hint = target.label)

        Caption(R.string.sk_share_icon)
        val glyphs = stringResource(R.string.sk_share_icon)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Tile(icon == null && picture == null, target.label, { icon = null; picture = null }) { SkShareOwnIcon(target, Modifier.fillMaxSize()) }
            SK_SHARE_GLYPHS.entries.forEachIndexed { i, (key, glyph) ->
                Tile(icon == key && picture == null, "$glyphs ${i + 1}", { icon = key; picture = null }) { Icon(glyph, null, tint = color?.let { Color(it) } ?: SkUi.color(SkRole.MENU_LABEL), modifier = Modifier.fillMaxSize()) }
            }
        }
        // any app's icon, any picture: the one in use shows it, and then no tile above is marked
        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val ofApp = picture?.takeIf { it.ofApp }; val ofFile = picture?.takeIf { !it.ofApp }
            SkPill(stringResource(R.string.sk_share_app_icon), Modifier.semantics { selected = ofApp != null }, main = ofApp != null, opens = true, icon = Icons.Rounded.Apps, iconTint = SkUi.color(SkRole.FOUND_APPS), textSize = 15.sp, picture = ofApp?.image) { listing = true }
            SkPill(stringResource(R.string.sk_share_picture), Modifier.semantics { selected = ofFile != null }, main = ofFile != null, opens = true, icon = Icons.Rounded.Image, iconTint = SkUi.color(SkRole.FOUND_PICTURES), textSize = 15.sp, picture = ofFile?.image) { choosePicture() }
        }

        Caption(R.string.sk_share_color)
        val colours = stringResource(R.string.sk_share_color)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            // first the colours the icon has by itself
            Row(
                Modifier.clip(skPillShape()).skPillFrame(color == null, SkUi.color(if (color == null) SkRole.ACCENT else SkRole.PILL_FRAME))
                    .selectable(color == null, role = Role.RadioButton) { color = null }.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val own = if (icon == null) Brush.linearGradient(listOf(SkRole.SEARCH_NAME, SkRole.FILE_SAVE, SkRole.FILE_OPEN, SkRole.FILE_DIRECTORY).map { SkUi.color(it) }) else SolidColor(SkUi.color(SkRole.MENU_LABEL))
                Box(Modifier.size(34.dp).background(own, CircleShape).border(1.dp, SkUi.color(SkRole.SHARE_TILE), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sk_share_own_colors), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = 14.sp, fontWeight = if (color == null) FontWeight.Bold else FontWeight.Normal)
            }
            SK_SHARE_COLORS.forEachIndexed { i, each -> Swatch(each, color == each, name = "$colours ${i + 1}") { color = each } }
            // last any other colour; it shows the one in use when that is none of the swatches
            Swatch(color?.takeIf { it !in SK_SHARE_COLORS }, color != null && color !in SK_SHARE_COLORS, "…") { picking = true }
        }

        Spacer(Modifier.height(8.dp))
        Toggle(R.string.sk_share_color_frame, frame, color != null) { frame = it }
        Toggle(R.string.sk_share_color_text, text, color != null) { text = it }
    }
}

@Composable
private fun Caption(label: Int) = Text(stringResource(label), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

/** One icon to choose; the chosen one has the thick frame. */
@Composable
private fun Tile(chosen: Boolean, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(44.dp).clip(shape).border(if (chosen) 3.dp else 1.dp, SkUi.color(if (chosen) SkRole.ACCENT else SkRole.SHARE_TILE), shape)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = label }.padding(9.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** One colour to choose; the chosen one has a ring around it with the ground between, so that yellow shows it too. */
@Composable
private fun Swatch(argb: Int?, chosen: Boolean, sign: String? = null, name: String? = null, onClick: () -> Unit) {
    val label = name ?: stringResource(R.string.sk_share_color_other)
    Box(
        Modifier.size(34.dp).clip(CircleShape).then(if (chosen) Modifier.border(3.dp, SkUi.color(SkRole.ACCENT), CircleShape) else Modifier)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().padding(if (chosen) 5.dp else 0.dp).background(argb?.let { Color(it) } ?: Color.Transparent, CircleShape).border(1.dp, SkUi.color(SkRole.SHARE_TILE), CircleShape))
        // over a colour of one's own the ring alone says it
        if (sign != null && argb == null) Text(sign, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = 16.sp)
    }
}

/** What else the colour goes to; without one it has nothing to do and stands back. */
@Composable
private fun Toggle(label: Int, on: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else SK_DISABLED).toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkSwitch(on, null)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(label), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = 16.sp, modifier = Modifier.weight(1f))
    }
}

/** Reset at the left where something was changed, the others at the right; Reset on a line of its own when it is too narrow. */
@Composable
private fun Foot(reset: (() -> Unit)?, save: String, onCancel: () -> Unit, onSave: () -> Unit) {
    Layout(content = {
        SkPill(stringResource(R.string.cancel), onClick = onCancel)
        SkPill(save, main = true, onClick = onSave)
        if (reset != null) SkPill(stringResource(R.string.ui_reset), onClick = reset)
    }, modifier = Modifier.fillMaxWidth()) { parts, room ->
        val gap = 8.dp.roundToPx(); val wide = room.maxWidth
        val put = parts.map { it.measure(Constraints(maxWidth = wide)) }
        val cancel = put[0]; val main = put[1]; val back = put.getOrNull(2)
        val stacked = back != null && back.width + gap + cancel.width + gap + main.width > wide
        val y = if (stacked) back.height + gap else 0
        layout(wide, y + maxOf(cancel.height, main.height, if (stacked) 0 else back?.height ?: 0)) {
            back?.placeRelative(0, 0)
            main.placeRelative(wide - main.width, y)
            cancel.placeRelative(wide - main.width - gap - cancel.width, y)
        }
    }
}
