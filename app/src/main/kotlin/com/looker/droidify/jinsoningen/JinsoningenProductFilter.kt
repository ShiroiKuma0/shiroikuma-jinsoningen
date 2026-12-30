/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: what narrows the app lists.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

/** Every app is in exactly one of these. */
enum class ProductState { NOT_INSTALLED, UP_TO_DATE, UPDATABLE }

/** The filters of the app lists, all of which can be on together. The search text is not one. */
data class ProductFilter(
    val state: ProductState? = null,
    val category: String? = null,
    val repositoryId: Long? = null,
    val sistersOnly: Boolean = false,
) {
    val narrows: Boolean get() = this != ProductFilter()
}
