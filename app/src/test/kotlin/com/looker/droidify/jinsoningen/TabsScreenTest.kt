package com.looker.droidify.jinsoningen

import android.app.Application
import android.content.ComponentName
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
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
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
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
        listOf(
            Schema.Product.name, Schema.Installed.name, Schema.Repository.name, Schema.Category.name,
        )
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
        close(controller)
    }

    @Test
    fun `the fold-under filters, makes room, scrolls away and serves every tab`() {
        val db = Database::class.java.getDeclaredField("db").apply { isAccessible = true }
            .get(Database) as SQLiteDatabase
        listOf("org.a.music" to "Audiobook", "org.b.maps" to "Navigation").forEach { (app, category) ->
            db.insertOrThrow(
                Schema.Category.name, null,
                ContentValues().apply {
                    put(Schema.Category.ROW_REPOSITORY_ID, 1)
                    put(Schema.Category.ROW_PACKAGE_NAME, app)
                    put(Schema.Category.ROW_NAME, category)
                },
            )
        }
        repeat(40) { index ->
            db.execSQL(
                "INSERT INTO ${Schema.Product.name} SELECT ${Schema.Product.ROW_REPOSITORY_ID}, " +
                    db.query(Schema.Product.name, null, null, null, null, null, null).use { cursor ->
                        cursor.columnNames.drop(1).joinToString {
                            if (it == Schema.Product.ROW_PACKAGE_NAME) "'org.more.app$index'" else it
                        }
                    } + " FROM ${Schema.Product.name} WHERE ${Schema.Product.ROW_PACKAGE_NAME} = 'org.b.maps'",
            )
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val root = activity.window.decorView
        val head = all(root).filterIsInstance<JinsoningenFilterHead>().first()
        val under = head.foldUnder
        fun count() = all(head.searchField).filterIsInstance<TextView>().last().text.toString()
        fun list() = all(root).filterIsInstance<RecyclerView>().first { it.id == R.id.recycler_view }
        fun tap(label: String) = all(under).filterIsInstance<TextView>()
            .first { it.text.toString().startsWith(label) && it.hasOnClickListeners() }.performClick()
        until("43 / 43") { count() }

        all(head).first { it.contentDescription == activity.getString(R.string.fl_fold_button) }
            .performClick()
        until("true") { (under.inset > 0 && list().paddingTop == under.inset).toString() }
        until("true") { (list().getChildAt(0).top == under.height).toString() }
        until("Audiobook") { all(under).filterIsInstance<TextView>().map { it.text.toString() }.firstOrNull { it == "Audiobook" }.orEmpty() }
        draw(root, "6-open")

        list().scrollBy(0, 5000)
        assertEquals(-under.height.toFloat(), under.translationY)
        draw(root, "7-scrolled-away")
        list().scrollBy(0, -60)
        assertEquals(60f - under.height, under.translationY)
        list().scrollBy(0, -100_000)
        assertEquals(0f, under.translationY)

        // The fast scroller jumps, and the fold-under goes with it.
        fun drag(action: Int, y: Float) = MotionEvent
            .obtain(0, 0, action, list().width - 4f, y, 0)
            .let { list().dispatchTouchEvent(it); it.recycle(); shadowOf(Looper.getMainLooper()).idle() }
        drag(MotionEvent.ACTION_DOWN, 10f)
        assertEquals("a touch at the top moves nothing", 0f, under.translationY)
        drag(MotionEvent.ACTION_MOVE, list().height / 2f)
        assertEquals(-under.height.toFloat(), under.translationY)
        drag(MotionEvent.ACTION_MOVE, 0f)
        drag(MotionEvent.ACTION_UP, 0f)
        assertEquals(0f, under.translationY)
        assertEquals(under.height, list().getChildAt(0).top)

        tap("Up to date")
        until("2 / 43") { count() }
        tap("Audiobook")
        until("1 / 43") { count() }
        draw(root, "8-two-filters")
        val pager = all(root).filterIsInstance<ViewPager2>().first()
        pager.setCurrentItem(1, false)
        until("1 / 2") { count() }
        assertFalse(all(under).filterIsInstance<TextView>().any { it.text.startsWith("Not installed") })
        pager.setCurrentItem(2, false)
        until("0 / 0") { count() }
        assertFalse(all(under).filterIsInstance<TextView>().any { it.text.toString() == "State" })
        pager.setCurrentItem(0, false)
        // Back takes the filters off and leaves the fold-under open.
        activity.onBackPressedDispatcher.onBackPressed()
        until("43 / 43") { count() }
        assertTrue(under.isOpen)
        head.foldUnder.isOpen = false
        until("0") { list().paddingTop.toString() }
        close(controller)
    }

    @Test
    fun `a pull refreshes, and only a sideways finger changes the tab`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val root = controller.get().window.decorView
        val pager = all(root).filterIsInstance<ViewPager2>().first()
        val search = all(root).filterIsInstance<JinsoningenSearchField>().first()
        fun count() = all(search).filterIsInstance<TextView>().last().text.toString()
        until("3 / 3") { count() }
        val place = IntArray(2)
        fun frame() = all(pager).filterIsInstance<JinsoningenListFrame>().first {
            it.getLocationInWindow(place)
            place[0] == 0
        }

        /** A finger from the middle of the window, in a few large steps, as a fast one comes. */
        fun swipe(x: Float, y: Float, steps: Int = 6) {
            val start = SystemClock.uptimeMillis()
            val fromX = root.width / 2f
            val fromY = root.height / 2f
            fun touch(action: Int, part: Float, at: Long) = MotionEvent
                .obtain(start, start + at, action, fromX + x * part, fromY + y * part, 0)
                .let { root.dispatchTouchEvent(it); it.recycle() }
            touch(MotionEvent.ACTION_DOWN, 0f, 0)
            (1..steps).forEach { touch(MotionEvent.ACTION_MOVE, it / steps.toFloat(), it * 16L) }
            if (y > 0) draw(root, "9-pull-${pager.currentItem}")
            touch(MotionEvent.ACTION_UP, 1f, steps * 16L + 16)
            shadowOf(Looper.getMainLooper()).idle()
        }

        // The list with apps, and the empty one of the updates.
        listOf(0, 2).forEach { tab ->
            pager.setCurrentItem(tab, false)
            until("true") { (frame().width > 0 && pager.scrollState == ViewPager2.SCROLL_STATE_IDLE).toString() }
            listOf(0f, 300f, -300f, 450f, -450f).forEach { aside ->
                swipe(aside, 600f)
                assertTrue("tab $tab, $aside aside: refreshes", frame().isRefreshing)
                assertEquals("tab $tab, $aside aside: stays", tab, pager.currentItem)
                frame().reported()
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
                assertFalse(frame().isRefreshing)
            }
            swipe(0f, -400f)
            assertFalse("upwards refreshes nothing", frame().isRefreshing)
        }

        // Nothing reports in: the circle goes by itself.
        swipe(0f, 600f)
        assertTrue(frame().isRefreshing)
        // Without a real screen the animation of the circle never ends; its end starts the refresh.
        all(frame()).filterIsInstance<ImageView>().first { it.parent === frame() }.let { circle ->
            circle.javaClass.getMethod("onAnimationEnd").apply { isAccessible = true }.invoke(circle)
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
        assertTrue("waits for the synchronisation", frame().isRefreshing)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        assertFalse(frame().isRefreshing)

        // Sideways, and a little down with it, still changes the tab.
        swipe(600f, 120f)
        until("1") { pager.currentItem.toString() }
        close(controller)
    }

    /** An activity left open would be drawn again during the next test, without its application. */
    private fun close(controller: ActivityController<MainActivity>) {
        controller.pause().stop().destroy()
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
