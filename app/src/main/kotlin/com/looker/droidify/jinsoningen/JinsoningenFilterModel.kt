/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: what the filter head shows.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import androidx.annotation.DrawableRes

data class FilterChip(
    val id: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val color: ColorRole,
    /** How many apps it lets through, where that is known. */
    val count: Int? = null,
)

/**
 * One line of the fold-under. At most one of its chips is chosen; [default] is the chip that stands
 * for “nothing chosen” (“All”, the usual sort order) and is therefore never a token.
 */
data class FilterGroup(
    val id: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val color: ColorRole,
    val chips: List<FilterChip>,
    val chosen: String? = null,
    val default: String? = null,
) {
    /** The chip that narrows or reorders the list, if one does. */
    val active: FilterChip? get() = chips.firstOrNull { it.id == chosen && it.id != default }

    companion object {
        /** Always the first line; its chips are the segments of the share bar. */
        const val STATE = "state"

        /** Always the last line. */
        const val SORT = "sort"

        /** The first chip of [STATE], which never moves. */
        const val ALL = "all"
    }
}

data class FilterModel(
    val sistersOnly: Boolean = false,
    val groups: List<FilterGroup> = emptyList(),
    /** The pins until 白い熊 has moved one, as [pin] writes them. */
    val defaultPins: List<String> = emptyList(),
) {
    val states: FilterGroup? get() = group(FilterGroup.STATE)

    val onCount: Int get() = groups.count { it.active != null } + if (sistersOnly) 1 else 0

    fun group(id: String): FilterGroup? = groups.firstOrNull { it.id == id }

    fun chip(pin: String): Pair<FilterGroup, FilterChip>? {
        val group = group(pin.substringBefore('/')) ?: return null
        val chip = group.chips.firstOrNull { it.id == pin.substringAfter('/') } ?: return null
        return group to chip
    }

    companion object {
        fun pin(group: String, chip: String): String = "$group/$chip"
    }
}

/**
 * [this] in the stored [order]: what the order does not know keeps its own order and comes after,
 * so that a new category never displaces one that was placed by hand.
 */
internal fun <T> List<T>.inOrder(order: List<String>?, id: (T) -> String): List<T> {
    if (order == null) return this
    val placed = order.mapNotNull { wanted -> firstOrNull { id(it) == wanted } }.distinct()
    return placed + (this - placed.toSet())
}

/** The lines as they stand: “State” first and “Sort by” last, whatever the stored order says. */
internal fun FilterModel.orderedGroups(order: List<String>?): List<FilterGroup> {
    val (fixed, free) = groups.partition { it.id == FilterGroup.STATE || it.id == FilterGroup.SORT }
    return fixed.filter { it.id == FilterGroup.STATE } +
        free.inOrder(order) { it.id } +
        fixed.filter { it.id == FilterGroup.SORT }
}

internal fun FilterGroup.orderedChips(order: List<String>?): List<FilterChip> {
    val (fixed, free) = chips.partition { it.id == FilterGroup.ALL && id == FilterGroup.STATE }
    return fixed + free.inOrder(order) { it.id }
}
