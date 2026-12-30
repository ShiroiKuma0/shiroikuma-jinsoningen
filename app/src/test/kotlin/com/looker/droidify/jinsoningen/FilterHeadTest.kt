package com.looker.droidify.jinsoningen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.DragEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.test.core.app.ApplicationProvider
import com.looker.droidify.R
import com.looker.droidify.databinding.TabsToolbarBinding
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

/**
 * The tabs, the filter head and its fold-under, drawn for real. Set `FILTER_HEAD_PNG` to a
 * directory to look at the pictures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FilterHeadTest {

    private val context = ContextThemeWrapper(
        ApplicationProvider.getApplicationContext<Application>(),
        R.style.Theme_Main_Jinsoningen,
    )
    private val config = JinsoningenUiConfig(context)
    private lateinit var binding: TabsToolbarBinding
    private val head get() = binding.filterHead
    private val chosen = mutableListOf<Pair<String, String?>>()

    @Before
    fun setUp() {
        config.fromJson(JSONObject()) // creates the file
        config.resetFilterOrder()
        config.foldUnderOpen = false
        config.foldUnderWide = false
        JinsoningenUi.get(context).resetToDefaults()
        binding = TabsToolbarBinding.inflate(LayoutInflater.from(context))
        binding.tabs.tabs = listOf(
            JinsoningenTabBar.Tab("Explore", R.drawable.ic_fl_explore, ColorRole.TAB_EXPLORE),
            JinsoningenTabBar.Tab("Installed", R.drawable.ic_fl_check_circle, ColorRole.TAB_INSTALLED),
            JinsoningenTabBar.Tab("Updates", R.drawable.ic_fl_system_update_alt, ColorRole.TAB_UPDATES),
        )
        head.onChoose = { group, chip -> chosen += group to chip }
    }

    private fun model(
        state: String? = null,
        category: String? = null,
        sort: String = "UPDATED",
        sisters: Boolean = false,
        states: Boolean = true,
    ) = FilterModel(
        sistersOnly = sisters,
        groups = listOfNotNull(
            FilterGroup(
                "state", "State", R.drawable.ic_fl_layers, ColorRole.GROUP_STATE,
                listOf(
                    FilterChip("all", "All", R.drawable.ic_fl_grid_view, ColorRole.GROUP_STATE, 6144),
                    FilterChip("not_installed", "Not installed", R.drawable.ic_fl_radio_button_unchecked, ColorRole.NOT_INSTALLED, 6021),
                    FilterChip("up_to_date", "Up to date", R.drawable.ic_fl_check_circle, ColorRole.UP_TO_DATE, 117),
                    FilterChip("updatable", "Update available", R.drawable.ic_fl_system_update_alt, ColorRole.UPDATABLE, 6),
                ),
                state, "all",
            ).takeIf { states },
            FilterGroup(
                "category", "Category", R.drawable.ic_fl_category, ColorRole.GROUP_CATEGORY,
                listOf("AI Chat", "Accessibility", "Action Game", "Alarm Clock", "Automation", "Browser", "Not in the table")
                    .map { name ->
                        JinsoningenCategories.look(name).let { FilterChip(name, name, it.icon, it.kind) }
                    },
                category,
            ),
            FilterGroup(
                "repository", "Repository", R.drawable.ic_fl_dns, ColorRole.GROUP_REPOSITORY,
                listOf("F-Droid", "IzzyOnDroid F-Droid Repo").mapIndexed { id, name ->
                    FilterChip("$id", name, R.drawable.ic_fl_dns, ColorRole.GROUP_REPOSITORY)
                },
            ),
            FilterGroup(
                "sort", "Sort by", R.drawable.ic_fl_sort, ColorRole.GROUP_SORT,
                listOf(
                    FilterChip("UPDATED", "Recently updated", R.drawable.ic_fl_update, ColorRole.GROUP_SORT),
                    FilterChip("ADDED", "What’s new", R.drawable.ic_fl_new_releases, ColorRole.GROUP_SORT),
                    FilterChip("NAME", "Name", R.drawable.ic_fl_sort_by_alpha, ColorRole.GROUP_SORT),
                ),
                sort, "UPDATED",
            ),
        ),
        defaultPins = listOf("state/updatable", "state/up_to_date", "category/Automation", "category/Gone"),
    )

    @Test
    fun `nothing on shows the pins, thin`() {
        head.searchField.setCounts(6144, 6144)
        head.model = model()
        draw("1-folded")
        val row = texts(head)
        assertTrue(row.containsAll(listOf("Update available", "Up to date", "Automation", "6144 / 6144")))
        assertFalse("a pin whose filter is gone is not shown", "Gone" in row)
        assertFalse("All" in row)
        assertFalse("0" in row)
        click(head, "Up to date")
        assertEquals("state" to "up_to_date", chosen.last())
    }

    @Test
    fun `what is on becomes tokens, state first and sort last`() {
        head.searchField.query = "music"
        head.searchField.setCounts(3, 6144)
        head.model = model(state = "not_installed", category = "Automation", sort = "NAME", sisters = true)
        draw("2-on")
        val shown = texts(head)
        assertEquals(
            listOf("Not installed", "Automation", "Name"),
            shown.filter { it in listOf("Not installed", "Automation", "Name", "Up to date") },
        )
        assertTrue(shown.containsAll(listOf("All", "4", "3 / 6144")))
        // The badge's number must differ from the badge itself, also after a repaint by type.
        JinsoningenViewTheme.paintTree(binding.root)
        val badge = all(head).filterIsInstance<TextView>().last { it.text.toString() == "4" }
        assertNotEquals(JinsoningenUi.get(context).role(ColorRole.BADGE_GROUND), badge.currentTextColor)
        all(head).first {
            it.contentDescription == context.getString(R.string.fl_switch_off, "Automation")
        }.performClick()
        assertEquals("category" to null, chosen.last())
    }

    @Test
    fun `the fold-under in both sizes`() {
        head.model = model(state = "not_installed", category = "Automation")
        head.foldUnder.isOpen = true
        draw("3-open")
        val open = texts(head.foldUnder)
        assertEquals("State", open.first())
        assertTrue(open.indexOf("Sort by") > open.indexOf("Repository"))
        assertTrue("All  6144" in open && "Update available  6" in open)
        assertTrue("stays open after a restart", JinsoningenUiConfig(context).foldUnderOpen)

        click(head.foldUnder, "Automation")
        assertEquals("a tap on what is on switches it off", "category" to null, chosen.last())
        click(head.foldUnder, "Browser")
        assertEquals("category" to "Browser", chosen.last())
        click(head.foldUnder, "All  6144")
        assertEquals("state" to null, chosen.last())

        click(head.foldUnder, "All")
        draw("4-all")
        assertTrue("Less" in texts(head.foldUnder))
        assertTrue(JinsoningenUiConfig(context).foldUnderWide)
    }

    @Test
    fun `the fold-under leaves the list its share of the screen`() {
        head.model = model()
        head.foldUnder.isOpen = true
        click(head.foldUnder, "All")
        draw("5-low-screen", height = 700)
        assertTrue(head.foldUnder.height <= (700 - binding.root.height) * 0.8f + 1)
        assertEquals(head.foldUnder.height, head.foldUnder.inset)
        head.foldUnder.isOpen = false
        assertEquals(0, head.foldUnder.inset)
    }

    @Test
    fun `it goes away with the list and comes back with it`() {
        head.model = model()
        head.foldUnder.isOpen = true
        draw("open")
        val under = head.foldUnder
        under.onListScrolled(40, atTop = false)
        assertEquals(-40f, under.translationY)
        under.onListScrolled(100_000, atTop = false)
        assertEquals(-under.height.toFloat(), under.translationY)
        under.onListScrolled(-30, atTop = false)
        assertEquals(30f - under.height, under.translationY)
        under.onListScrolled(0, atTop = true)
        assertEquals(0f, under.translationY)
    }

    @Test
    fun `stored orders keep the fixed ends and let new chips in`() {
        val model = model()
        assertEquals(
            listOf("state", "repository", "category", "sort"),
            model.orderedGroups(listOf("sort", "repository", "gone", "category", "state")).map { it.id },
        )
        assertEquals(
            listOf("all", "updatable", "not_installed", "up_to_date"),
            model.states!!.orderedChips(listOf("updatable", "all")).map { it.id },
        )
    }

    @Test
    fun `order, pins, colours and sizes travel in the export, and reset apart`() {
        // Not the shared one: it may still belong to the application of another test.
        val ui = JinsoningenUiState(context)
        config.filterPins = listOf("category/Browser")
        config.filterGroupOrder = listOf("repository", "category")
        config.setFilterChipOrder("category", listOf("Browser", "AI Chat"))
        ui.updateRole(ColorRole.UPDATABLE, 0xFF123456.toInt())
        ui.updateMeasure(Measure.CHIP_HEIGHT, 4000)
        val exported = JSONObject(config.toJson().toString())

        ui.resetToDefaults()
        assertEquals(0xFFFF8000.toInt(), ui.role(ColorRole.UPDATABLE))
        assertEquals(30f, ui.measure(Measure.CHIP_HEIGHT))
        assertEquals(listOf("category/Browser"), config.filterPins)
        ui.resetFilterOrder()
        assertNull(config.filterPins)
        assertNull(config.filterGroupOrder)
        assertNull(config.filterChipOrder("category"))

        config.fromJson(exported)
        ui.reload()
        assertEquals(0xFF123456.toInt(), ui.role(ColorRole.UPDATABLE))
        assertEquals(40f, ui.measure(Measure.CHIP_HEIGHT))
        assertEquals(listOf("category/Browser"), config.filterPins)
        assertEquals(listOf("Browser", "AI Chat"), config.filterChipOrder("category"))
        config.resetFilterOrder()
        ui.resetToDefaults()
    }

    @Test
    fun `yellow roles follow the accent until they are set`() {
        val ui = JinsoningenUi.get(context)
        assertEquals(0xFFFFFF00.toInt(), ui.role(ColorRole.BASE))
        ui.updateColor(ColorSlot.ACCENT, 0xFF00FFFF.toInt())
        assertEquals(0xFF00FFFF.toInt(), ui.role(ColorRole.BASE))
        ui.resetToDefaults()
    }

    @Test
    fun `segments share the bar and none is too narrow to hit`() {
        assertEquals(listOf(986f, 14f), segmentWidths(listOf(6000, 1), 1000f, 14f))
        assertEquals(listOf(500f, 500f), segmentWidths(listOf(0, 0), 1000f, 14f))
        assertEquals(listOf(5f, 5f), segmentWidths(listOf(9, 1), 10f, 14f))
        assertEquals(1000f, segmentWidths(listOf(6021, 117, 6), 1000f, 14f).sum(), 0.1f)
        assertEquals(emptyList<Float>(), segmentWidths(emptyList(), 1000f, 14f))
    }

    @Test
    fun `the cross empties the text and reports it`() {
        val queries = mutableListOf<String>()
        head.searchField.onQueryChange = { queries += it }
        head.searchField.query = "abc"
        all(head.searchField)
            .first { it.contentDescription == context.getString(R.string.clear_search) }
            .performClick()
        assertEquals(listOf("abc", ""), queries)
    }

    private fun drag(host: View, action: Int, x: Float, y: Float, carried: Any) {
        val event = ReflectionHelpers.callConstructor(DragEvent::class.java)
        ReflectionHelpers.setField(event, "mAction", action)
        ReflectionHelpers.setField(event, "mX", x)
        ReflectionHelpers.setField(event, "mY", y)
        ReflectionHelpers.setField(event, "mLocalState", carried)
        // Not dispatched: the system hands it on only within a window.
        head.drag.onDrag(host, event)
    }

    /** What the head posts at the end of a drag: posting needs an attached view. */
    private fun relayout() {
        head.render()
        draw("dragged")
    }

    private fun chip(label: String) = all(head.foldUnder).filterIsInstance<TextView>()
        .first { it.text.toString() == label }

    /** Carries a chip of the fold-under to [place] in [host] and lets it go there. */
    private fun carry(label: String, group: String, host: View, place: () -> Pair<Float, Float>) {
        val view = chip(label)
        val owner = head.model.group(group)!!
        val carried = head.drag.lift(
            view, FilterDrag.Kind.CHIP, owner, owner.chips.first { it.id == label },
        )
        val from = head.foldUnder.rectOf(view)
        drag(head.foldUnder, DragEvent.ACTION_DRAG_LOCATION, from.exactCenterX(), from.exactCenterY(), carried)
        val (x, y) = place()
        drag(host, DragEvent.ACTION_DRAG_LOCATION, x, y, carried)
        drag(host, DragEvent.ACTION_DRAG_ENDED, x, y, carried)
        relayout()
    }

    @Test
    fun `a carried chip moves within its group, is pinned in the row and taken out again`() {
        head.model = model()
        head.foldUnder.isOpen = true
        relayout()

        carry("AI Chat", "category", head.foldUnder) {
            head.foldUnder.rectOf(chip("Accessibility")).let { it.exactCenterX() to it.exactCenterY() }
        }
        assertEquals(listOf("Accessibility", "AI Chat"), config.filterChipOrder("category")!!.take(2))
        // Over another group nothing changes places.
        carry("AI Chat", "category", head.foldUnder) {
            head.foldUnder.rectOf(chip("Name")).let { it.exactCenterX() to it.exactCenterY() }
        }
        assertEquals(listOf("Accessibility", "AI Chat"), config.filterChipOrder("category")!!.take(2))
        assertNull(config.filterPins)

        carry("AI Chat", "category", head.drag.row) { 200f to 20f }
        assertEquals("category/AI Chat", config.filterPins!!.last())
        val pin = head.drag.pinned.children.first { it.tag == "category/AI Chat" }
        val group = head.model.group("category")!!
        val carried = head.drag.lift(pin, FilterDrag.Kind.PIN, group, group.chips.first())
        drag(head.drag.row, DragEvent.ACTION_DRAG_LOCATION, 200f, 20f, carried)
        drag(head.foldUnder, DragEvent.ACTION_DRAG_LOCATION, 200f, 20f, carried)
        drag(head.foldUnder, DragEvent.ACTION_DRAG_ENDED, 0f, 0f, carried)
        assertFalse("category/AI Chat" in config.filterPins!!)
        assertTrue("a pin without its filter is kept", "category/Gone" in config.filterPins!!)
    }

    @Test
    fun `a carried line changes places, and never with the first or the last`() {
        head.model = model()
        head.foldUnder.isOpen = true
        relayout()
        val lines = head.foldUnder.lines
        fun carryTo(target: String) {
            val group = head.model.group("category")!!
            val carried = head.drag.lift(
                lines.children.first { it.tag == "category" }, FilterDrag.Kind.LINE, group, null,
            )
            drag(head.foldUnder, DragEvent.ACTION_DRAG_LOCATION, 20f, 0f, carried)
            val rect = head.foldUnder.rectOf(lines.children.first { it.tag == target })
            drag(head.foldUnder, DragEvent.ACTION_DRAG_LOCATION, 20f, rect.bottom - 5f, carried)
            drag(head.foldUnder, DragEvent.ACTION_DRAG_ENDED, 0f, 0f, carried)
            relayout()
        }
        carryTo("repository")
        assertEquals(listOf("state", "repository", "category", "sort"), lines.children.map { it.tag }.toList())
        carryTo("sort")
        assertEquals(listOf("state", "repository", "category", "sort"), lines.children.map { it.tag }.toList())
        assertEquals(listOf("repository", "category"), config.filterGroupOrder)
    }

    private fun click(root: View, label: String) = all(root).filterIsInstance<TextView>()
        .first { it.text.toString() == label && it.hasOnClickListeners() }.performClick()

    private fun texts(root: View) = all(root).filterIsInstance<TextView>()
        .filter { it.visibility == View.VISIBLE && (it.parent as View).visibility == View.VISIBLE }
        .map { it.text.toString() }.toList()

    private fun all(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) view.children.toList().forEach { yieldAll(all(it)) }
    }

    /** The head over an empty list, [height] pixels in all, as the screen stacks them. */
    private fun draw(name: String, height: Int = context.resources.displayMetrics.heightPixels) {
        (binding.root.parent as? ViewGroup)?.removeAllViews()
        (head.foldUnder.parent as? ViewGroup)?.removeAllViews()
        val screen = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val list = FrameLayout(context)
        screen.addView(binding.root)
        screen.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        list.addView(head.foldUnder, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        JinsoningenViewTheme.paintTree(screen)
        val width = context.resources.displayMetrics.widthPixels
        repeat(2) {
            screen.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
            )
            screen.layout(0, 0, width, height)
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(JinsoningenUi.get(context).background) }
            .let(screen::draw)
        val directory = System.getenv("FILTER_HEAD_PNG") ?: return
        File(directory, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
