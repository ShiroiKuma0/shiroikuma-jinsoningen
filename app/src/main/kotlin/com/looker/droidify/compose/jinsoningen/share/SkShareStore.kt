/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: where the arrangement of the share dialog is kept.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.share

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import com.looker.droidify.jinsoningen.JinsoningenUi
import com.looker.droidify.jinsoningen.JinsoningenUiState

/** The texts of the share dialog, kept with the knobs of the UI page, so that they travel in the export. */
internal object SkShareStore {
    private var ui: JinsoningenUiState? = null

    fun open(context: Context) {
        ui = JinsoningenUi.get(context)
    }

    /** Empty while it is not set. */
    fun text(key: String): String = ui?.shareTexts?.get(key).orEmpty()

    fun storeText(key: String, value: String) = storeTexts(mapOf(key to value))

    /** Several that belong together, in one write. */
    fun storeTexts(all: Map<String, String>) {
        ui?.updateShareTexts(all)
    }

    fun say(context: Context, @StringRes what: Int) =
        Toast.makeText(context, what, Toast.LENGTH_LONG).show()
}
