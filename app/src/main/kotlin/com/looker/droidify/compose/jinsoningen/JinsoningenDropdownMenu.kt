/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the house menu of the Compose screens.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.R
import com.looker.droidify.jinsoningen.ColorRole
import com.looker.droidify.jinsoningen.LocalJinsoningenUi
import com.looker.droidify.jinsoningen.Measure

/** Material's menu with the house frame. Fill it with [JinsoningenMenuItem]s. */
@Composable
fun JinsoningenDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ui = LocalJinsoningenUi.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ui.measure(Measure.PANEL_RADIUS).dp),
        containerColor = if (ui.houseThemeActive) {
            Color(ui.role(ColorRole.PANEL_GROUND))
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(ui.measure(Measure.FRAME_OFF).dp, rowInk()),
        content = content,
    )
}

/** An outlined pill as wide as the menu; [color] says what the row does and colours its icon only. */
@Composable
fun JinsoningenMenuItem(
    label: String,
    @DrawableRes icon: Int,
    color: ColorRole,
    onClick: () -> Unit,
    enabled: Boolean = true,
    /** Whether it opens a screen, a dialog or a picker. */
    opens: Boolean = false,
) {
    val ui = LocalJinsoningenUi.current
    val ink = rowInk()
    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .fillMaxWidth()
            .height(42.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .border(ui.measure(Measure.FRAME_OFF).dp, ink, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color(ui.role(color)),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = ink,
            fontSize = 16.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        if (opens) {
            Icon(
                painter = painterResource(R.drawable.ic_fl_chevron_right),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun rowInk(): Color {
    val ui = LocalJinsoningenUi.current
    return if (ui.houseThemeActive) {
        Color(ui.role(ColorRole.MENU_ROW))
    } else {
        MaterialTheme.colorScheme.primary
    }
}
