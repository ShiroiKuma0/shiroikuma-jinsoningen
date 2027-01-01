/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: a line of a menu of the share dialog.
 * Ported from 白い熊 走査, sk/SkMenu.kt; the names are kept, so that a later change there can be compared.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.share

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.compose.jinsoningen.files.SK_DISABLED
import com.looker.droidify.compose.jinsoningen.files.SkRole
import com.looker.droidify.compose.jinsoningen.files.SkSize
import com.looker.droidify.compose.jinsoningen.files.SkUi
import com.looker.droidify.compose.jinsoningen.files.skPillShape

/**
 * An action of a menu: a regular pill across the menu's width, 8 dp from its sides and 3 dp from
 * its neighbours, the icon in the colour of [tint]. [opens] adds the › of a row that leads to a
 * screen, a dialog or a submenu; a [destructive] row lends its red to frame, icon and label.
 */
@Composable
internal fun SkMenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: SkRole = SkRole.ICON_VIEW,
    opens: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = skPillShape()
    val ink = SkUi.color(if (destructive) SkRole.ICON_DELETE else SkRole.MENU_LABEL)
    val frame = SkUi.dp(SkSize.MENU_FRAME)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp).alpha(if (enabled) 1f else SK_DISABLED).clip(shape)
            .then(if (frame.value > 0f) Modifier.border(frame, if (destructive) ink else SkUi.color(SkRole.MENU_FRAME), shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 42.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The icon's place is kept on a row without one, so that the labels of a menu share one edge.
        Box(Modifier.size(22.dp)) { if (icon != null) Icon(icon, null, tint = SkUi.color(if (destructive) SkRole.ICON_DELETE else tint), modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(label, color = ink, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (opens) Text("›", color = ink, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.padding(start = 8.dp))
    }
}

