package com.looker.droidify.compose.jinsoningen.share

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.core.content.IntentCompat
import com.looker.droidify.compose.jinsoningen.DrawnDialogTest
import com.looker.droidify.compose.jinsoningen.SkColorPicker
import com.looker.droidify.jinsoningen.JinsoningenUi
import com.looker.droidify.jinsoningen.JinsoningenUiConfig
import java.time.Duration
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer

/** The share dialog, drawn for real, over a handful of made-up apps. */
class ShareDialogTest : DrawnDialogTest() {

    private val address = "https://f-droid.org/packages/org.example/"

    @Before
    fun setUp() {
        val names = listOf("Mail", "Notes", "Browser", "Chat with a name that is much too long for one line of a narrow pill") +
            (1..24).map { "Reader %02d".format(it) }
        names.forEachIndexed { i, name -> install("org.example.app$i", name, Intent.ACTION_SEND) }
        SkShareStore.open(activity.get())
        // The state lives as long as the process, its settings only as long as one test.
        val nothing = listOf(JinsoningenUiConfig.SHARE_ORDER, JinsoningenUiConfig.SHARE_HIDDEN, JinsoningenUiConfig.SHARE_LINKS, JinsoningenUiConfig.SHARE_EDITS)
        JinsoningenUi.get(activity.get()).updateShareTexts(nothing.associateWith { "" })
        show { SkShareHost() }
    }

    private fun install(id: String, name: String, vararg actions: String, marks: Bundle? = null) {
        val app = ApplicationInfo().apply { packageName = id; nonLocalizedLabel = name; flags = ApplicationInfo.FLAG_INSTALLED }
        val at = ComponentName(id, "$id.Share")
        val window = ActivityInfo().apply {
            packageName = id; this.name = at.className; nonLocalizedLabel = name; exported = true; applicationInfo = app; metaData = marks
        }
        val packages = shadowOf(activity.get().packageManager)
        packages.installPackage(PackageInfo().apply { packageName = id; applicationInfo = app })
        packages.addOrUpdateActivity(window)
        actions.forEach { action ->
            packages.addIntentFilterForActivity(at, IntentFilter(action).apply { addCategory(Intent.CATEGORY_DEFAULT); addDataType("text/plain") })
        }
    }

    private fun share() {
        SkShare.open(activity.get(), Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, address))
        await("the apps") { isOpen && shows("Browser") }
    }

    private fun menuOf(name: String) {
        nodes().first { name in it.words() && SemanticsActions.OnLongClick in it.config }
            .config[SemanticsActions.OnLongClick].action!!.invoke()
        settle()
    }

    private fun started(): Intent = shadowOf(activity.get()).nextStartedActivity

    @Test
    fun theAppsStandByNameAndATapHandsTheLinkOver() {
        share()
        picture("share")
        val found = SkShareTargets.of(activity.get(), SkShare.request!!.send, 28).map { it.label }
        assertEquals(found.sorted(), found)
        tap("Browser")
        val sent = started()
        assertEquals("org.example.app2", sent.component!!.packageName)
        assertEquals(address, sent.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(isOpen)
    }

    @Test
    fun aPillHeldWithAStillFingerOpensItsMenuAndSendsNothing() {
        // Frames at a steady pace: a held pill asks for one after the other, and would get them endlessly.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        share()
        val at = nodes().first { "Browser" in it.words() }.boundsInWindow.center
        val down = SystemClock.uptimeMillis()
        fun touch(action: Int) = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, at.x, at.y, 0)
            .let { window.dispatchTouchEvent(it); it.recycle() }
        touch(MotionEvent.ACTION_DOWN)
        // Compose measures a long press by the real clock.
        val end = System.nanoTime() + 800_000_000
        while (System.nanoTime() < end) settle()
        touch(MotionEvent.ACTION_UP)
        settle()
        assertTrue(shows("Edit…"))
        assertNull(shadowOf(activity.get()).nextStartedActivity)
        picture("share-menu")
    }

    @Test
    fun anAppIsMovedHiddenAndBroughtBack() {
        share()
        menuOf("Mail")
        tap("Move to the top")
        assertEquals("org.example.app0/org.example.app0.Share", SkShareTargets.order.first())
        menuOf("Mail")
        tap("Hide this app here")
        await("gone") { !shows("Mail") }
        assertEquals(1, SkShareTargets.hidden.size)
        SkShareTargets.hide(SkShareTargets.hidden.single(), false)
        assertTrue(SkShareTargets.hidden.isEmpty())
    }

    @Test
    fun aPillIsEditedAndTheEditTravelsInTheExport() {
        share()
        menuOf("Browser")
        tap("Edit…")
        write("The web")
        tap("Icon 5")
        tap("Colour 1")
        tap("Colour the frame too")
        picture("share-editor")
        tap("Save")
        await("the new name") { shows("The web") }
        picture("share-edited")
        val edit = SkShareTargets.edits.values.single()
        assertEquals(SkShareEdit("The web", "movie", null, SK_SHARE_COLORS[0], frame = true, text = false), edit)
        val config = JinsoningenUiConfig(activity.get())
        config.shareTexts = JinsoningenUi.get(activity.get()).shareTexts
        val exported = config.toJson().toString()
        config.shareTexts = mapOf(JinsoningenUiConfig.SHARE_EDITS to "")
        config.fromJson(JSONObject(exported))
        config.resetToDefaults()
        SkShareStore.storeTexts(config.shareTexts)
        assertEquals(edit, SkShareTargets.edits.values.single())
    }

    @Test
    fun aLinkGoesToADirectTargetAsItIsOrAsASmallPage() {
        val marks = Bundle().apply { putBoolean("shiroikuma.share.TEXT", true) }
        install("shiroikuma.takes.text", "Takes text", "shiroikuma.action.SEND_TO_DESTINATION", marks = marks)
        val context = activity.get()
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, address)
        val link = SkShareLink("shiroikuma.takes.text", "chat-7", "Chat")
        assertTrue(SkShareTargets.save(null, link, null))
        assertFalse(SkShareTargets.save(null, link, null))
        SkShareTargets.send(context, send, SkShareTargets.target(context, link, 28))
        val sent = started()
        assertEquals("shiroikuma.action.SEND_TO_DESTINATION", sent.action)
        assertEquals("chat-7", sent.getStringExtra("shiroikuma.extra.SHARE_DESTINATION"))
        assertEquals(address, sent.getStringExtra(Intent.EXTRA_TEXT))
        assertNull(IntentCompat.getParcelableExtra(sent, Intent.EXTRA_STREAM, android.net.Uri::class.java))
    }

    @Test
    fun theColourPickerShowsThePillAndFollowsTheNumber() {
        var picked = 0
        show {
            SkColorPicker("Colour", SK_SHARE_COLORS[0], alpha = false, swatches = SK_SHARE_COLORS, onCancel = {}) { picked = it }
        }
        write("#12AB34")
        picture("colour")
        tap("OK")
        assertEquals(0xFF12AB34.toInt(), picked)
    }

    @Test
    @Config(qualifiers = "ja-w336dp-h748dp-xxhdpi")
    fun foldedInJapaneseNothingIsSqueezed() {
        share()
        picture("share-ja")
        menuOf("Browser")
        tap("編集…")
        picture("share-editor-ja")
        assertTrue(shows("保存"))
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp-xhdpi")
    fun unfoldedThereAreTwoColumns() {
        share()
        picture("share-wide")
        tap("Browser")
    }

    @Test
    fun anEditedDestinationKeepsItsPlace() {
        assertEquals(listOf("a", "new", "c"), SkShareTargets.moved(listOf("a", "old", "c"), "old", "new"))
        assertEquals(listOf("a", "new"), SkShareTargets.moved(listOf("new", "a", "old"), "old", "new"))
        assertEquals(listOf("new", "a", "b"), SkShareTargets.moved(listOf("a", "new", "b"), null, "new"))
        // "x" and "y" do not take what is shared now: "x" stays first, "y" behind the one it followed.
        assertEquals(
            listOf("x", "c", "a", "y", "b"),
            SkShareTargets.merged(listOf("x", "a", "y", "b", "c"), listOf("c", "a", "b")),
        )
    }
}
