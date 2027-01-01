/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: how a pill of the share dialog looks.
 * Ported from 白い熊 走査, sk/SkSharePill.kt; the names are kept, so that a later change there can be compared.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.compose.jinsoningen.files.SkRole
import com.looker.droidify.compose.jinsoningen.files.SkUi
import com.looker.droidify.compose.jinsoningen.files.skPillFrame
import com.looker.droidify.compose.jinsoningen.files.skPillShape

// How a pill of the share dialog looks: what it is by itself ([SkShareTarget]) and what was changed on it in its editor
// ([SkShareEdit]), put together. The dialog, its menus and the editor's preview all draw from here.

/** The glyphs a pill can wear. The keys are the same in every 白い熊 app: those of the quick targets of 書類管理. */
internal val SK_SHARE_GLYPHS: Map<String, ImageVector> = linkedMapOf(
    "folder" to Icons.Outlined.Folder,
    "move" to Icons.AutoMirrored.Rounded.DriveFileMove,
    "send" to Icons.AutoMirrored.Rounded.Send,
    "terminal" to Icons.Outlined.Terminal,
    "movie" to Icons.Rounded.Movie,
    "video" to Icons.Outlined.Movie,
    "image" to Icons.Outlined.Image,
    "camera" to Icons.Outlined.PhotoCamera,
    "audio" to Icons.Rounded.MusicNote,
    "book" to Icons.Rounded.Book,
    "document" to Icons.AutoMirrored.Outlined.Article,
    "archive" to Icons.Rounded.Archive,
    "android" to Icons.Rounded.Android,
    "download" to Icons.Outlined.FileDownload,
    "cloud" to Icons.Rounded.Cloud,
    "computer" to Icons.Outlined.Computer,
    "sd" to Icons.Outlined.SdCard,
    "lock" to Icons.Outlined.Lock,
    "home" to Icons.Rounded.Home,
    "work" to Icons.Rounded.Work,
    "star" to Icons.Rounded.Star,
    "heart" to Icons.Rounded.Favorite,
    "bookmark" to Icons.Rounded.Bookmark,
    "person" to Icons.Outlined.Person,
    "bolt" to Icons.Rounded.Bolt,
)

/** The colours the editor offers after "Own colours"; the last swatch opens the picker. */
internal val SK_SHARE_COLORS = listOf(0xFF3399FF, 0xFFFFFF00, 0xFF8C8C00, 0xFFFF2222, 0xFFFF8800, 0xFF33DD33, 0xFF00DDEE, 0xFFFFFFFF).map { it.toInt() }

internal fun SkShareTarget.shownName(edit: SkShareEdit?): String = edit?.name ?: label

/** A colour changes the glyph alone, unless the frame and the text were switched on too. */
@Composable
internal fun shareFrameColor(edit: SkShareEdit?): Color = edit?.color?.takeIf { edit.frame }?.let { Color(it) } ?: SkUi.color(SkRole.MENU_FRAME)

@Composable
internal fun shareTextColor(edit: SkShareEdit?): Color = edit?.color?.takeIf { edit.text }?.let { Color(it) } ?: SkUi.color(SkRole.MENU_LABEL)

/** What the pill wears by itself: the picture its destination came with, else the icon of the app. Never tinted. */
@Composable
internal fun SkShareOwnIcon(target: SkShareTarget, modifier: Modifier) {
    val own = target.picture ?: target.icon
    if (own != null) Image(own, null, modifier) else Icon(Icons.Rounded.Share, null, tint = SkUi.color(SkRole.MENU_LABEL), modifier = modifier)
}

/** The pill as it looks with [edit], for the editor and its colour picker. */
@Composable
internal fun SkSharePreview(target: SkShareTarget, edit: SkShareEdit?) {
    Row(
        Modifier.clip(skPillShape()).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(true, shareFrameColor(edit)).padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkShareIcon(target, edit, 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(target.shownName(edit), color = shareTextColor(edit), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The icon of a pill. Where it is a glyph or a picture, the app's own small icon stands at the lower right, on a disc of the
 * ground, so that it stays plain where the item goes.
 */
@Composable
internal fun SkShareIcon(target: SkShareTarget, edit: SkShareEdit?, size: Dp, modifier: Modifier = Modifier) {
    val chosen = edit?.picture?.image
    val glyph = if (chosen != null) null else edit?.icon?.let { SK_SHARE_GLYPHS[it] }
    val badge = target.icon?.takeIf { chosen != null || glyph != null || target.picture != null }
    Box(modifier.size(size)) {
        // a little smaller than the place, so that the badge can stand out of it
        val base = Modifier.size(if (badge != null) size * 0.86f else size)
        if (chosen != null) Image(chosen, null, base)
        else if (glyph != null) Icon(glyph, null, tint = edit?.color?.let { Color(it) } ?: SkUi.color(SkRole.MENU_LABEL), modifier = base)
        else SkShareOwnIcon(target, base)
        if (badge != null) Box(Modifier.align(Alignment.BottomEnd).size(size * 0.54f).clip(CircleShape).background(SkUi.color(SkRole.DIALOG_GROUND))) {
            Image(badge, null, Modifier.fillMaxSize().padding(size * 0.54f * 0.08f))
        }
    }
}
