package com.looker.droidify.jinsoningen

import android.app.Application
import android.content.ComponentName
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.children
import androidx.test.core.app.ApplicationProvider
import androidx.viewpager2.widget.ViewPager2
import com.looker.droidify.MainActivity
import com.looker.droidify.R
import com.looker.droidify.database.Database
import com.looker.droidify.database.Database.Schema
import com.looker.droidify.service.DownloadService
import com.looker.droidify.service.SyncService
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The real main screen: search, 族, tabs and back, over a small catalogue. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h800dp-night-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabsScreenTest {

    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Before
    fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        // The services are not what is tested, and Robolectric binds without a component name.
        listOf(SyncService::class.java, DownloadService::class.java).forEach {
            shadowOf(application).declareComponentUnbindable(ComponentName(application, it))
        }
        shadowOf(application).setUnbindServiceCallsOnServiceDisconnected(false)
        Database.init(application)
        val db = Database::class.java.getDeclaredField("db").apply { isAccessible = true }
            .get(Database) as SQLiteDatabase
        listOf(Schema.Product.name, Schema.Installed.name, Schema.Repository.name)
            .forEach { db.delete(it, null, null) }
        db.insertOrThrow(
            Schema.Repository.name, null,
            ContentValues().apply {
                put(Schema.Repository.ROW_ID, 1)
                put(Schema.Repository.ROW_ENABLED, 1)
                put(Schema.Repository.ROW_DELETED, 0)
                put(Schema.Repository.ROW_DATA, "{}".toByteArray())
            },
        )
        listOf("shiroikuma.mise" to "Mise", "org.a.music" to "Music", "org.b.maps" to "Maps")
            .forEach { (packageName, name) ->
                db.insertOrThrow(
                    Schema.Product.name, null,
                    ContentValues().apply {
                        put(Schema.Product.ROW_REPOSITORY_ID, 1)
                        put(Schema.Product.ROW_PACKAGE_NAME, packageName)
                        put(Schema.Product.ROW_NAME, name)
                        put(Schema.Product.ROW_SUMMARY, "")
                        put(Schema.Product.ROW_DESCRIPTION, "")
                        put(Schema.Product.ROW_ADDED, 0)
                        put(Schema.Product.ROW_UPDATED, 0)
                        put(Schema.Product.ROW_VERSION_CODE, 1)
                        put(Schema.Product.ROW_SIGNATURES, "")
                        put(Schema.Product.ROW_COMPATIBLE, 1)
                        put(Schema.Product.ROW_DATA, "{}".toByteArray())
                        put(Schema.Product.ROW_DATA_ITEM, "{}".toByteArray())
                    },
                )
            }
        listOf("shiroikuma.mise", "org.a.music").forEach {
            db.insertOrThrow(
                Schema.Installed.name, null,
                ContentValues().apply {
                    put(Schema.Installed.ROW_PACKAGE_NAME, it)
                    put(Schema.Installed.ROW_VERSION, "1")
                    put(Schema.Installed.ROW_VERSION_CODE, 1)
                    put(Schema.Installed.ROW_SIGNATURE, "")
                },
            )
        }
    }

    @Test
    fun `search, sisters, tabs and back`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val root = activity.window.decorView
        fun input() = all(root).filterIsInstance<JinsoningenSearchField>().first()
            .let { all(it).filterIsInstance<EditText>().first() }
        fun count() = all(root).filterIsInstance<JinsoningenSearchField>().first()
            .let { all(it).filterIsInstance<TextView>().last().text.toString() }
        fun sisters() = all(root)
            .first { it.contentDescription == activity.getString(R.string.sister_apps) }

        until("3 / 3") { count() }
        assertFalse("the field must not take the focus on start", input().hasFocus())
        draw(root, "4-screen")

        input().setText("m")
        until("3 / 3") { count() }
        input().setText("music")
        until("1 / 3") { count() }
        activity.onBackPressedDispatcher.onBackPressed()
        until("3 / 3") { count() }
        assertEquals("", input().text.toString())

        sisters().performClick()
        until("1 / 3") { count() }
        draw(root, "5-sisters")

        // The other tabs are created after the filter was switched on, and must obey it.
        val pager = all(root).filterIsInstance<ViewPager2>().first()
        pager.setCurrentItem(1, false)
        until("1 / 2") { count() }
        sisters().performClick()
        until("2 / 2") { count() }
        pager.setCurrentItem(0, false)
        until("3 / 3") { count() }

        input().setText("maps")
        until("1 / 3") { count() }
        controller.recreate()
        val again = controller.get().window.decorView
        val field = all(again).filterIsInstance<JinsoningenSearchField>().first()
        until("maps 1 / 3") {
            field.query + " " + all(field).filterIsInstance<TextView>().last().text
        }
    }

    private fun until(expected: String, actual: () -> String) {
        repeat(100) {
            shadowOf(Looper.getMainLooper()).idle()
            if (actual() == expected) return
            Thread.sleep(50)
        }
        assertEquals(expected, actual())
    }

    private fun all(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) view.children.toList().forEach { yieldAll(all(it)) }
    }

    private fun draw(view: View, name: String) {
        val directory = System.getenv("FILTER_HEAD_PNG") ?: return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(directory, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
