/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: which apps the 族 filter lets through.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock

/**
 * The family's own test, shared with 白い熊 応用管理 and 白い熊 考直, reads the **installed** app's
 * manifest: a sister app declares the `shiroikuma.automation.contract` meta-data. A store also
 * lists apps that are not installed, whose manifests it cannot read, so the product query accepts
 * the family's package prefix as well — see `Database.ProductAdapter.query`.
 */
object JinsoningenSisterApps {

    const val PACKAGE_PREFIX = "shiroikuma."

    private const val META_CONTRACT = "shiroikuma.automation.contract"
    private const val CACHE_MS = 5_000L

    @Volatile
    private var cached: Set<String>? = null

    @Volatile
    private var cachedAt = 0L

    /** Installed sister apps, disabled ones included. Asks the package manager: not for the UI thread. */
    fun installed(context: Context): Set<String> {
        cached?.takeIf { SystemClock.elapsedRealtime() - cachedAt < CACHE_MS }?.let { return it }
        val packages = runCatching {
            context.packageManager
                .getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { it.metaData?.containsKey(META_CONTRACT) == true }
                .mapTo(mutableSetOf()) { it.packageName }
        }.getOrDefault(emptySet())
        cached = packages
        cachedAt = SystemClock.elapsedRealtime()
        return packages
    }
}
