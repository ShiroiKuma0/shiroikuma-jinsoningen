/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the tag list that all of 白い熊's apps share.
 * Ported from 白い熊 走査, sk/SkTagStore.kt.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.files

import java.io.File

/**
 * The tag list: an Org file that all of 白い熊's apps share ([SkTagList] reads it); its path is a
 * setting of the UI page. This app only reads it. Without it the search works, but other words do
 * not find a tag.
 */
internal object SkTagStore {
    private var kept: List<SkTag> = emptyList()
    private var keptOf = ""

    /** The tags of the list at [path], read again when the file has changed. Not for the main thread. */
    @Synchronized
    fun tags(path: String): List<SkTag> {
        if (path.isEmpty()) return emptyList()
        val file = File(path)
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != keptOf) {
            kept = runCatching { SkTagList.parse(file.readText()) }.getOrDefault(emptyList())
            keptOf = state
        }
        return kept
    }
}
