package com.looker.droidify.jinsoningen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.test.core.app.ApplicationProvider
import com.looker.droidify.R
import com.looker.droidify.databinding.TabsToolbarBinding
import com.looker.droidify.jinsoningen.JinsoningenFilterRow.State
import com.looker.droidify.jinsoningen.JinsoningenFilterRow.Token
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The search field and the filter row, drawn for real. Set `FILTER_HEAD_PNG` to a directory to
 * look at the pictures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FilterHeadTest {

    private val context = ContextThemeWrapper(
        ApplicationProvider.getApplicationContext<Application>(),
        R.style.Theme_Main_Jinsoningen,
    )
    private val binding = TabsToolbarBinding.inflate(LayoutInflater.from(context)).apply {
        listOf("Explore", "Installed", "Updates").forEach { tabs.addTab(tabs.newTab().setText(it)) }
    }

    @Test
    fun `nothing on`() {
        binding.searchField.setCounts(412, 412)
        binding.filterRow.state = State(baseLabel = "All apps", canUnfold = true)
        draw("1-nothing-on")
        assertTrue("All apps" in texts())
    }

    @Test
    fun `everything on`() {
        var cleared = ""
        binding.searchField.query = "music"
        binding.searchField.setCounts(3, 412)
        binding.filterRow.state = State(
            sistersOnly = true,
            tokens = listOf(
                Token("Automation", { cleared = "category" }),
                Token("Name", { cleared = "sort" }),
            ),
            canUnfold = true,
            unfolded = true,
        )
        draw("2-everything-on")
        assertTrue(texts().containsAll(listOf("Automation", "Name", "All", "3", "3 / 412")))
        // The badge's number must differ from the badge itself, also after a repaint by type.
        JinsoningenViewTheme.paintTree(binding.root)
        val badge = all(binding.root).filterIsInstance<TextView>().last { it.text.toString() == "3" }
        assertNotEquals(
            JinsoningenUi.get(context).accentColor,
            badge.currentTextColor,
        )
        val crosses = all(binding.filterRow)
            .filter { it.contentDescription == context.getString(R.string.clear_filter) }.toList()
        assertEquals(2, crosses.size)
        crosses[1].performClick()
        assertEquals("sort", cleared)
    }

    @Test
    fun `one filter on another tab`() {
        binding.searchField.setCounts(12, 80)
        binding.filterRow.state = State(sistersOnly = true)
        draw("3-installed-tab")
        assertTrue("All" !in texts())
    }

    @Test
    fun `the cross empties the text and reports it`() {
        val queries = mutableListOf<String>()
        binding.searchField.onQueryChange = { queries += it }
        binding.searchField.query = "abc"
        all(binding.searchField)
            .first { it.contentDescription == context.getString(R.string.clear_search) }
            .performClick()
        assertEquals(listOf("abc", ""), queries)
    }

    private fun texts() = all(binding.root).filterIsInstance<TextView>()
        .filter { it.visibility == View.VISIBLE && (it.parent as View).visibility == View.VISIBLE }
        .map { it.text.toString() }.toList()

    private fun all(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) view.children.forEach { yieldAll(all(it)) }
    }

    private fun draw(name: String) {
        JinsoningenViewTheme.paintTree(binding.root)
        val width = context.resources.displayMetrics.widthPixels
        binding.root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        binding.root.layout(0, 0, width, binding.root.measuredHeight)
        val bitmap = Bitmap.createBitmap(width, binding.root.height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(JinsoningenUi.get(context).background) }
            .let(binding.root::draw)
        val directory = System.getenv("FILTER_HEAD_PNG") ?: return
        File(directory, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
