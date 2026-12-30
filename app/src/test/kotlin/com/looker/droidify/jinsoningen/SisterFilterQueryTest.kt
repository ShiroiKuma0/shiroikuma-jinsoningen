package com.looker.droidify.jinsoningen

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.looker.droidify.database.Database
import com.looker.droidify.database.Database.Schema
import com.looker.droidify.datastore.model.SortOrder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The filters, the state counts and the totals, against the real product query. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SisterFilterQueryTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        Database.init(ApplicationProvider.getApplicationContext())
        db = Database::class.java.getDeclaredField("db").apply { isAccessible = true }
            .get(Database) as SQLiteDatabase
        listOf(
            Schema.Product.name, Schema.Installed.name, Schema.Repository.name, Schema.Category.name,
        )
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

    /** One update, one up to date, one with an update its signature does not match. */
    private fun threeStates() {
        repository(3, enabled = true)
        product(3, "org.new", "New", version = 2, signature = "aa")
        installed("org.new", signature = "aa")
        product(3, "org.same", "Same", version = 1, signature = "aa")
        installed("org.same", signature = "aa")
        product(3, "org.foreign", "Foreign", version = 2, signature = "bb")
        installed("org.foreign", signature = "aa")
        category(3, "org.new", "Automation")
        category(3, "org.same", "Automation")
        category(3, "shiroikuma.jikan", "Automation")
    }

    @Test
    fun `each state holds its own apps and none is left out`() {
        threeStates()
        fun of(state: ProductState) = packages(null, filter = ProductFilter(state))
        assertEquals(setOf("org.new"), of(ProductState.UPDATABLE))
        assertEquals(
            setOf("org.same", "org.foreign", "shiroikuma.mise", "org.example.music"),
            of(ProductState.UP_TO_DATE),
        )
        assertEquals(
            setOf("shiroikuma.jikan", "com.other.family", "org.shiroikuma.fake"),
            of(ProductState.NOT_INSTALLED),
        )
        assertEquals(8, packages(null).size)
    }

    @Test
    fun `state, category and repository narrow together`() {
        threeStates()
        val automation = ProductFilter(category = "Automation")
        assertEquals(setOf("org.new", "org.same", "shiroikuma.jikan"), packages(null, filter = automation))
        assertEquals(
            setOf("org.new", "org.same"), packages(null, filter = automation.copy(repositoryId = 3)),
        )
        assertEquals(
            setOf("org.same"),
            packages(null, filter = automation.copy(repositoryId = 3, state = ProductState.UP_TO_DATE)),
        )
        assertEquals(
            setOf("org.new"), packages(null, installed = true, search = "New", filter = automation),
        )
    }

    @Test
    fun `the counts are what choosing each state would show`() {
        threeStates()
        listOf(
            ProductFilter(),
            ProductFilter(category = "Automation"),
            ProductFilter(repositoryId = 3, state = ProductState.UPDATABLE),
        ).forEach { filter ->
            listOf("", "e").forEach { search ->
                listOf(true, false).forEach { installed ->
                    val counts = Database.ProductAdapter.getStateCounts(
                        installed, false, search, filter, sisterPackages = null,
                    )
                    val shown = ProductState.entries.associateWith {
                        packages(null, search, installed, filter.copy(state = it)).size
                    }
                    assertEquals(shown, counts)
                }
            }
        }
        val sisters = Database.ProductAdapter.getStateCounts(
            false, false, "", ProductFilter(sistersOnly = true), emptySet(),
        )
        assertEquals(listOf(1, 1, 0), sisters.values.toList())
    }

    @Test
    fun `the counts of an empty list are zero`() = assertEquals(
        listOf(0, 0, 0),
        Database.ProductAdapter
            .getStateCounts(false, false, "nothing like it", ProductFilter(), null).values.toList(),
    )

    private fun category(repository: Long, packageName: String, name: String) = insert(
        Schema.Category.name,
        Schema.Category.ROW_REPOSITORY_ID to repository,
        Schema.Category.ROW_PACKAGE_NAME to packageName,
        Schema.Category.ROW_NAME to name,
    )

    private fun packages(
        sisters: Set<String>?,
        search: String = "",
        installed: Boolean = false,
        filter: ProductFilter = ProductFilter(),
    ): Set<String> = Database.ProductAdapter.query(
        installed = installed,
        updates = false,
        searchQuery = search,
        order = SortOrder.NAME,
        signal = null,
        filter = filter,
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

    private fun product(
        repository: Long,
        packageName: String,
        name: String,
        version: Int = 1,
        signature: String = "",
    ) = insert(
        Schema.Product.name,
        Schema.Product.ROW_REPOSITORY_ID to repository,
        Schema.Product.ROW_PACKAGE_NAME to packageName,
        Schema.Product.ROW_NAME to name,
        Schema.Product.ROW_SUMMARY to "",
        Schema.Product.ROW_DESCRIPTION to "",
        Schema.Product.ROW_ADDED to 0,
        Schema.Product.ROW_UPDATED to 0,
        Schema.Product.ROW_VERSION_CODE to version,
        Schema.Product.ROW_SIGNATURES to if (signature.isEmpty()) "" else ".$signature.",
        Schema.Product.ROW_COMPATIBLE to 1,
        Schema.Product.ROW_DATA to ByteArray(0),
        Schema.Product.ROW_DATA_ITEM to ByteArray(0),
    )

    private fun installed(packageName: String, signature: String = "") = insert(
        Schema.Installed.name,
        Schema.Installed.ROW_PACKAGE_NAME to packageName,
        Schema.Installed.ROW_VERSION to "1",
        Schema.Installed.ROW_VERSION_CODE to 1,
        Schema.Installed.ROW_SIGNATURE to signature,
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
