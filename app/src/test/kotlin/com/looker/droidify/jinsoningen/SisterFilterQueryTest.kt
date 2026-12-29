package com.looker.droidify.jinsoningen

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.looker.droidify.database.Database
import com.looker.droidify.database.Database.Schema
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.model.ProductItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The 族 filter and the totals, against the real product query. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SisterFilterQueryTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        Database.init(ApplicationProvider.getApplicationContext())
        db = Database::class.java.getDeclaredField("db").apply { isAccessible = true }
            .get(Database) as SQLiteDatabase
        listOf(Schema.Product.name, Schema.Installed.name, Schema.Repository.name)
            .forEach { db.delete(it, null, null) }
        repository(1, enabled = true)
        repository(2, enabled = false)
        product(1, "org.example.music", "Music")
        product(1, "shiroikuma.mise", "Mise")
        product(1, "shiroikuma.jikan", "Jikan")
        product(1, "com.other.family", "Family under another name")
        // The same letters elsewhere in the name do not make an app a sister.
        product(1, "org.shiroikuma.fake", "Fake")
        product(2, "shiroikuma.hidden", "In a disabled repository")
        installed("shiroikuma.mise")
        installed("org.example.music")
    }

    @Test
    fun `off lets everything through`() =
        assertEquals(5, packages(sisters = null).size)

    @Test
    fun `on keeps the prefix and the declared packages`() = assertEquals(
        setOf("shiroikuma.mise", "shiroikuma.jikan", "com.other.family"),
        packages(sisters = setOf("com.other.family")),
    )

    @Test
    fun `on works with no installed sister app`() = assertEquals(
        setOf("shiroikuma.mise", "shiroikuma.jikan"),
        packages(sisters = emptySet()),
    )

    @Test
    fun `combines with the search text and the installed list`() {
        assertEquals(setOf("shiroikuma.jikan"), packages(emptySet(), search = "Jikan"))
        assertEquals(setOf("shiroikuma.mise"), packages(emptySet(), installed = true))
    }

    @Test
    fun `totals match the unfiltered lists`() = runBlocking {
        val totals = Database.ProductAdapter.getTotalsStream(false).first()
        assertEquals(packages(null).size, totals.available)
        assertEquals(packages(null, installed = true).size, totals.installed)
        assertEquals(0, totals.updates)
    }

    private fun packages(
        sisters: Set<String>?,
        search: String = "",
        installed: Boolean = false,
    ): Set<String> = Database.ProductAdapter.query(
        installed = installed,
        updates = false,
        searchQuery = search,
        section = ProductItem.Section.All,
        order = SortOrder.NAME,
        signal = null,
        sisterPackages = sisters,
    ).use { cursor ->
        val column = cursor.getColumnIndexOrThrow(Schema.Product.ROW_PACKAGE_NAME)
        buildSet { while (cursor.moveToNext()) add(cursor.getString(column)) }
    }

    private fun repository(id: Long, enabled: Boolean) = insert(
        Schema.Repository.name,
        Schema.Repository.ROW_ID to id,
        Schema.Repository.ROW_ENABLED to if (enabled) 1 else 0,
        Schema.Repository.ROW_DELETED to 0,
        Schema.Repository.ROW_DATA to ByteArray(0),
    )

    private fun product(repository: Long, packageName: String, name: String) = insert(
        Schema.Product.name,
        Schema.Product.ROW_REPOSITORY_ID to repository,
        Schema.Product.ROW_PACKAGE_NAME to packageName,
        Schema.Product.ROW_NAME to name,
        Schema.Product.ROW_SUMMARY to "",
        Schema.Product.ROW_DESCRIPTION to "",
        Schema.Product.ROW_ADDED to 0,
        Schema.Product.ROW_UPDATED to 0,
        Schema.Product.ROW_VERSION_CODE to 1,
        Schema.Product.ROW_SIGNATURES to "",
        Schema.Product.ROW_COMPATIBLE to 1,
        Schema.Product.ROW_DATA to ByteArray(0),
        Schema.Product.ROW_DATA_ITEM to ByteArray(0),
    )

    private fun installed(packageName: String) = insert(
        Schema.Installed.name,
        Schema.Installed.ROW_PACKAGE_NAME to packageName,
        Schema.Installed.ROW_VERSION to "1",
        Schema.Installed.ROW_VERSION_CODE to 1,
        Schema.Installed.ROW_SIGNATURE to "",
    )

    private fun insert(table: String, vararg values: Pair<String, Any>) {
        val row = ContentValues().apply {
            values.forEach { (column, value) ->
                when (value) {
                    is Long -> put(column, value)
                    is Int -> put(column, value)
                    is String -> put(column, value)
                    is ByteArray -> put(column, value)
                }
            }
        }
        db.insertOrThrow(table, null, row)
    }
}
