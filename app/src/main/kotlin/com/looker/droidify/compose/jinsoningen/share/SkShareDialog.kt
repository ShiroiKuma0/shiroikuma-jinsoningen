/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the share dialog in place of the system’s sheet.
 * Ported from 白い熊 走査, sk/SkShareDialog.kt; the names are kept, so that a later change there can be compared.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.share

import android.app.Activity
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.looker.droidify.R
import com.looker.droidify.compose.jinsoningen.files.SkDialog
import com.looker.droidify.compose.jinsoningen.files.SkPill
import com.looker.droidify.compose.jinsoningen.files.SkRole
import com.looker.droidify.compose.jinsoningen.files.SkSize
import com.looker.droidify.compose.jinsoningen.files.SkUi
import com.looker.droidify.compose.jinsoningen.files.skIconSize
import com.looker.droidify.compose.jinsoningen.files.skPillFrame
import com.looker.droidify.compose.jinsoningen.files.skPillShape
import com.looker.droidify.jinsoningen.JinsoningenUiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Draws the share dialog that [SkShare] asks for. Placed once in every screen of its own window. */
@Composable
internal fun SkShareHost() {
    val activity = SkShare.activityOf(LocalContext.current) ?: return
    SkShareStore.open(activity)
    LifecycleResumeEffect(activity) {
        SkShare.hosts.remove(activity); SkShare.hosts.add(activity)
        onPauseOrDispose { if (activity.isFinishing) SkShare.hosts.remove(activity) }
    }
    val request = SkShare.request?.takeIf { it.activity === activity } ?: return
    // the lines are as high as their own letters, whatever the typography of the app says
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified)) {
        SkShareDialog(activity, request.send) { SkShare.request = null }
    }
}

/** What stands over the dialog. */
private sealed interface Over {
    class Of(val target: SkShareTarget) : Over
    /** The editor; [isNew]: of a protected destination that is not kept yet. */
    class Edit(val target: SkShareTarget, val isNew: Boolean = false) : Over
    data object Add : Over
    data object Hidden : Over
}

private val EDGE = 13.dp
/** Around a pill. */
private val GAP = 3.dp

/**
 * The share dialog: every app that takes what is shared as an outlined pill with its own icon, two beside each other from
 * 600 dp on. Held and moved, a pill finds its place, which is kept; held and let go, it shows its menu. "Add…" is always the
 * last. The list runs to the frame and fades where more follows; Cancel and the count float over it.
 */
@Composable
private fun SkShareDialog(activity: Activity, send: Intent, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val iconPx = with(density) { 28.dp.roundToPx() }
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 2 else 1
    var again by remember { mutableIntStateOf(0) }
    var over by remember { mutableStateOf<Over?>(null) }
    val targets = remember { mutableStateListOf<SkShareTarget>() }
    // names and icons of some thirty apps are read from their packages: not on the drawing thread
    val ready by produceState(false, again) {
        val found = withContext(Dispatchers.IO) { SkShareTargets.of(activity, send, iconPx) }
        targets.clear(); targets.addAll(found); value = true
    }
    var picking by remember { mutableStateOf("") }
    val unnamed = stringResource(R.string.sk_share_unnamed); val gone = R.string.sk_share_app_gone; val exists = R.string.sk_share_exists
    val pick = rememberLauncherForActivityResult(SkPickDestination()) { picked ->
        if (picked != null) {
            val link = SkShareLink(picking, picked.destination, picked.label ?: unnamed, picked.picture)
            when {
                SkShareTargets.links.any { it.key == link.key } -> SkShareStore.say(activity, exists)
                // nothing of a protected contact is kept before it was looked at
                picked.isProtected -> over = Over.Edit(SkShareTargets.target(activity, link, iconPx), isNew = true)
                else -> { SkShareTargets.save(null, link, null); again++ }
            }
        }
    }
    val edits = SkShareStore.text(JinsoningenUiConfig.SHARE_EDITS).let { remember(it) { SkShareTargets.edits } }
    if (!ready) return

    val keep = { SkShareTargets.keepOrder(targets.map { it.key }) }
    fun move(from: Int, to: Int) { targets.add(to, targets.removeAt(from)); keep() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT) }
        // clear of the bars at both ends; a tap beside the panel closes it
        Box(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)).padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(SkUi.dp(SkSize.DIALOG_RADIUS)); val frame = SkUi.dp(SkSize.DIALOG_FRAME)
            Column(
                Modifier.widthIn(max = if (columns == 2) 620.dp else 420.dp).fillMaxWidth().clip(shape).background(SkUi.color(SkRole.DIALOG_GROUND))
                    .then(if (frame.value > 0f) Modifier.border(frame, SkUi.color(SkRole.DIALOG_FRAME), shape) else Modifier)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { }.padding(frame),
            ) {
                Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val size = SkUi.size(SkSize.HEADING_SIZE).sp; val ink = SkUi.color(SkRole.DIALOG_TITLE)
                    Icon(Icons.Rounded.Share, null, tint = ink, modifier = Modifier.size(skIconSize(size)))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.sk_share_title), color = ink, fontSize = size, fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT).toInt()), modifier = Modifier.semantics { heading() })
                }
                Targets(targets, edits, columns, frame, Modifier.weight(1f, fill = false), onKeep = keep, onMenu = { over = Over.Of(it) }, onAdd = { over = Over.Add }, onCancel = onDismiss) {
                    onDismiss(); SkShareTargets.send(activity, send, it)
                }
            }
        }
        when (val o = over) {
            null -> {}
            is Over.Of -> Menu(o.target.shownName(edits[o.target.key]), { over = null }, o.target, edits[o.target.key]) {
                val at = targets.indexOfFirst { it.key == o.target.key }
                SkMenuItem(stringResource(R.string.sk_share_edit), icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true, onClick = { over = Over.Edit(o.target) })
                if (at > 0) SkMenuItem(stringResource(R.string.sk_share_to_top), icon = Icons.Rounded.VerticalAlignTop, onClick = { over = null; move(at, 0) })
                if (at in 0 until targets.lastIndex) SkMenuItem(stringResource(R.string.sk_share_to_bottom), icon = Icons.Rounded.VerticalAlignBottom, onClick = { over = null; move(at, targets.lastIndex) })
                if (SkShareTargets.order.isNotEmpty()) SkMenuItem(stringResource(R.string.sk_share_reset_order), icon = Icons.Rounded.RestartAlt, tint = SkRole.ICON_CALL, onClick = { over = null; SkShareTargets.resetOrder(); again++ })
                val link = o.target.link
                if (link != null) {
                    SkMenuItem(stringResource(R.string.sk_share_remove), icon = Icons.Rounded.Delete, destructive = true, onClick = { over = null; SkShareTargets.remove(link); again++ })
                } else SkMenuItem(stringResource(R.string.sk_share_hide), icon = Icons.Rounded.VisibilityOff, tint = SkRole.ICON_BLOCK, onClick = { over = null; SkShareTargets.hide(o.target.key, true); again++ })
            }
            is Over.Edit -> SkShareEditor(o.target, o.isNew, isProtected = o.isNew, onDismiss = { over = null }) { over = null; again++ }
            Over.Add -> {
                val offering = remember { SkShareTargets.offering(activity) }; val hidden = SkShareTargets.hidden.size
                Menu(stringResource(R.string.sk_share_add_title), { over = null }) {
                    offering.forEach { (app, label) ->
                        SkMenuItem(stringResource(R.string.sk_share_target_in, label), icon = Icons.Rounded.AddCircleOutline, tint = SkRole.ICON_SHARE, opens = true, onClick = {
                            over = null; picking = app
                            runCatching { pick.launch(app to null) }.onFailure { SkShareStore.say(activity, gone) }
                        })
                    }
                    if (hidden > 0) SkMenuItem(stringResource(R.string.sk_share_hidden, hidden), icon = Icons.Rounded.Visibility, opens = true, onClick = { over = Over.Hidden })
                    if (offering.isEmpty() && hidden == 0) Text(stringResource(R.string.sk_share_nothing_to_add), color = SkUi.color(SkRole.DIALOG_TEXT))
                }
            }
            Over.Hidden -> Menu(stringResource(R.string.sk_share_hidden_title), { over = null }) {
                SkShareTargets.hidden.forEach { key ->
                    SkMenuItem(remember(key) { SkShareTargets.label(activity, key) }, icon = Icons.Rounded.Visibility, onClick = { over = null; SkShareTargets.hide(key, false); again++ })
                }
            }
        }
    }
}

/** The menu of a pill, headed by the pill's own icon and name, or of "Add…", over the dialog. */
@Composable
private fun Menu(title: String, onDismiss: () -> Unit, target: SkShareTarget? = null, edit: SkShareEdit? = null, rows: @Composable () -> Unit) =
    SkDialog(onDismiss = onDismiss, title = title.takeIf { target == null }, pinned = target?.let { t ->
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkShareIcon(t, edit, 28.dp)
                Spacer(Modifier.width(10.dp))
                Text(title, color = SkUi.color(SkRole.DIALOG_TITLE), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT).toInt()), modifier = Modifier.semantics { heading() })
            }
            Spacer(Modifier.height(12.dp))
        }
    }, buttons = { SkPill(stringResource(R.string.cancel), icon = Icons.Rounded.Close, onClick = onDismiss) }) { rows() }

/** The pill that is held: which one, where the finger is, and where in the pill it took hold. */
private class Held(val key: String, finger: Offset, val grab: Offset) {
    var finger by mutableStateOf(finger)
    var moved = false
}

@Composable
private fun Targets(
    targets: MutableList<SkShareTarget>, edits: Map<String, SkShareEdit>, columns: Int, frame: Dp, modifier: Modifier,
    onKeep: () -> Unit, onMenu: (SkShareTarget) -> Unit, onAdd: () -> Unit, onCancel: () -> Unit, onSend: (SkShareTarget) -> Unit,
) {
    val density = LocalDensity.current; val haptic = LocalHapticFeedback.current
    val state = rememberLazyGridState()
    var held by remember { mutableStateOf<Held?>(null) }
    var cancelTall by remember { mutableStateOf(36.dp) }
    val ground = SkUi.color(SkRole.DIALOG_GROUND)
    val side = EDGE - frame; val top = 4.dp; val bottom = cancelTall + 10.dp
    val pads = with(density) { Offset(side.toPx(), top.toPx()) }
    // the pixels of the list above what is shown of it, and below: every line is equally high
    val beyond by remember(columns, bottom) {
        derivedStateOf {
            val line = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.height ?: 0
            val above = state.firstVisibleItemIndex / columns * line + state.firstVisibleItemScrollOffset
            val all = (targets.size + columns) / columns * line + with(density) { (top + bottom).roundToPx() }
            (if (state.canScrollBackward) above.toFloat() else 0f) to (if (state.canScrollForward) (all - state.layoutInfo.viewportSize.height - above).coerceAtLeast(1).toFloat() else 0f)
        }
    }
    /** Puts the held pill in the place of the one it lies over. */
    fun swap() {
        val h = held ?: return
        val from = targets.indexOfFirst { it.key == h.key }
        val under = state.layoutInfo.visibleItemsInfo.firstOrNull { i -> (h.finger - Offset(i.offset.x.toFloat(), i.offset.y.toFloat())).let { it.x >= 0 && it.y >= 0 && it.x < i.size.width && it.y < i.size.height } } ?: return
        if (from < 0 || under.index == from || under.index >= targets.size) return
        // the list would follow a first pill that moves away
        if (from == state.firstVisibleItemIndex || under.index == state.firstVisibleItemIndex) state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        targets.add(under.index, targets.removeAt(from))
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        LaunchedEffect(held) {
            // near an end the list moves on under the held pill
            val h = held ?: return@LaunchedEffect
            val zone = with(density) { 48.dp.toPx() }; val step = with(density) { 8.dp.toPx() }
            while (true) {
                withFrameNanos { }
                val y = h.finger.y + pads.y; val tall = state.layoutInfo.viewportSize.height
                val by = when { !h.moved -> 0f; y < zone -> -step; y > tall - zone -> step; else -> 0f }
                if (by != 0f && state.scrollBy(by) != 0f) swap()
            }
        }
        LazyVerticalGrid(
            GridCells.Fixed(columns),
            Modifier.fillMaxWidth().drawWithContent {
                // the list comes out of the ground and goes back into it, wherever more of it follows
                drawContent()
                val (above, below) = beyond; val high = 48.dp.toPx(); val low = 80.dp.toPx()
                if (above > 0) drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = minOf(1f, above / high)), ground.copy(alpha = 0f)), 0f, high), size = Size(size.width, high))
                if (below > 0) drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground.copy(alpha = minOf(1f, below / low))), size.height - low, size.height), Offset(0f, size.height - low), Size(size.width, low))
            }.pointerInput(columns, pads) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { at ->
                        val finger = at - pads
                        val item = state.layoutInfo.visibleItemsInfo.firstOrNull { i -> finger.x >= i.offset.x && finger.y >= i.offset.y && finger.x < i.offset.x + i.size.width && finger.y < i.offset.y + i.size.height }
                        targets.getOrNull(item?.index ?: -1)?.let {
                            held = Held(it.key, finger, finger - Offset(item!!.offset.x.toFloat(), item.offset.y.toFloat()))
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = {
                        val h = held; held = null
                        if (h != null) { if (h.moved) onKeep() else targets.firstOrNull { it.key == h.key }?.let(onMenu) }
                    },
                    onDragCancel = { if (held?.moved == true) onKeep(); held = null },
                ) { change, by ->
                    held?.let { h ->
                        change.consume()
                        h.finger += by
                        val start = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == h.key }?.offset
                        if (!h.moved && start != null) h.moved = (h.finger - h.grab - Offset(start.x.toFloat(), start.y.toFloat())).getDistance() > viewConfiguration.touchSlop
                        if (h.moved) swap()
                    }
                }
            },
            state, contentPadding = PaddingValues(start = side, end = side, top = top, bottom = bottom), userScrollEnabled = held == null,
        ) {
            itemsIndexed(targets, key = { _, t -> t.key }) { _, t ->
                val mine = held?.takeIf { it.key == t.key }; val edit = edits[t.key]
                Pill(
                    t.shownName(edit), thick = mine != null,
                    if (mine == null) Modifier.animateItem() else Modifier.zIndex(1f).graphicsLayer {
                        val at = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == t.key }?.offset ?: return@graphicsLayer
                        translationX = mine.finger.x - mine.grab.x - at.x; translationY = mine.finger.y - mine.grab.y - at.y
                    },
                    onMenu = { onMenu(t) },
                    // The finger that let go of a held pill has not tapped it. One that never moved is taken by the tap, not by the
                    // drag, which is then given up: the menu has to open from here.
                    onClick = { val h = held; if (h == null) onSend(t) else if (!h.moved) onMenu(t) },
                    frame = shareFrameColor(edit), ink = shareTextColor(edit),
                    icon = { SkShareIcon(t, edit, 28.dp) },
                )
            }
            item(key = "\nadd") {
                Pill(stringResource(R.string.sk_share_add), thick = false, Modifier, opens = true, onClick = onAdd, icon = { Icon(Icons.Rounded.AddCircleOutline, null, tint = SkUi.color(SkRole.ICON_SHARE), modifier = Modifier.size(28.dp)) })
            }
        }
        Bar(state, beyond, Modifier.align(Alignment.TopEnd))
        Row(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp - frame, bottom = 8.dp - frame), verticalAlignment = Alignment.Top) {
            val count by remember {
                derivedStateOf {
                    val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                    if (last < 0 || beyond.first + beyond.second <= 0f) "" else "${minOf(last + 1, targets.size)}/${targets.size}"
                }
            }
            if (count.isNotEmpty()) {
                // its middle stands level with the top edge of Cancel
                SkFloatingCount(count, Modifier.layout { m, c -> val p = m.measure(c); layout(p.width, 0) { p.place(0, -p.height / 2) } })
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.onSizeChanged { cancelTall = with(density) { it.height.toDp() } }.clip(skPillShape()).background(ground)) { SkPill(stringResource(R.string.cancel), textSize = 16.sp, onClick = onCancel) }
        }
    }
}

@Composable
private fun Pill(label: String, thick: Boolean, modifier: Modifier, opens: Boolean = false, onMenu: (() -> Unit)? = null, onClick: () -> Unit,
    frame: Color = SkUi.color(SkRole.MENU_FRAME), ink: Color = SkUi.color(SkRole.MENU_LABEL), icon: @Composable () -> Unit) {
    val shape = skPillShape(); val menu = stringResource(R.string.sk_share_menu)
    Row(
        modifier.padding(GAP).fillMaxWidth().heightIn(min = 42.dp).clip(shape).background(SkUi.color(SkRole.DIALOG_GROUND)).skPillFrame(thick, frame, shape)
            .clickable(role = Role.Button, onClick = onClick).then(if (onMenu == null) Modifier else Modifier.semantics { onLongClick(menu) { onMenu(); true } })
            .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(10.dp))
        Text(label, color = ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (opens) Text("›", color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** The scroll bar in the gap between the pills and the frame: a grip on a thin line. Only the grip is dragged. */
@Composable
private fun BoxScope.Bar(state: LazyGridState, beyond: Pair<Float, Float>, modifier: Modifier) {
    val room = beyond.first + beyond.second
    if (room <= 0f) return
    val density = LocalDensity.current
    val tall = with(density) { state.layoutInfo.viewportSize.height.toDp() } - 4.dp
    val grip = minOf(72.dp, tall / 3); val way = tall - grip
    var pulled by remember { mutableFloatStateOf(-1f) }
    val at = way * (if (pulled >= 0f) pulled else beyond.first / room)
    val now by androidx.compose.runtime.rememberUpdatedState(beyond)
    Box(modifier.padding(end = 3.dp).width(20.dp).height(tall)) {
        Box(Modifier.align(Alignment.TopEnd).padding(end = 2.4.dp).width(1.25.dp).height(tall).background(SkUi.color(SkRole.SHARE_LINE)))
        Box(Modifier.align(Alignment.TopEnd).offset(y = at).size(if (pulled >= 0f) 8.dp else 6.dp, grip).background(SkUi.color(SkRole.SHARE_GRIP), CircleShape))
        Box(Modifier.align(Alignment.TopEnd).offset(y = at - 10.dp).size(20.dp, grip + 20.dp).pointerInput(state, tall) {
            val reach = way.toPx().coerceAtLeast(1f)
            detectVerticalDragGestures(onDragStart = { pulled = now.first / (now.first + now.second).coerceAtLeast(1f) }, onDragEnd = { pulled = -1f }, onDragCancel = { pulled = -1f }) { change, moved ->
                change.consume()
                pulled = (pulled + moved / reach).coerceIn(0f, 1f)
                state.dispatchRawDelta(pulled * (now.first + now.second) - now.first)
            }
        })
    }
}

/**
 * A figure that floats over a list, how far one is in it: bare bold digits, the ground coming up softly around them and gone
 * 14 dp further out. Never a frame: a framed one looks like a pill to be tapped.
 */
@Composable
internal fun SkFloatingCount(text: String, modifier: Modifier = Modifier) {
    val ground = SkUi.color(SkRole.COUNT_GROUND)
    Text(text, color = SkUi.color(SkRole.COUNT_TEXT), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = modifier.drawBehind {
        // laid down in layers from the outside in: a blur is not drawn by every version of the system
        val core = 3.dp.toPx(); val spread = 11.dp.toPx(); val half = 10.dp.toPx(); val steps = 12
        var covered = 0f
        for (i in 1..steps) {
            val t = i / steps.toFloat(); val cover = t * t * (3 - 2 * t) * 0.97f; val out = core + spread * (1 - t)
            drawRoundRect(ground.copy(alpha = ((cover - covered) / (1 - covered)).coerceIn(0f, 1f)), Offset(-out, size.height / 2 - half - out), Size(size.width + 2 * out, 2 * (half + out)), CornerRadius(half + out))
            covered = cover
        }
    })
}
