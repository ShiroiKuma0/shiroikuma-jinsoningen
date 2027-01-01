package com.looker.droidify.compose.jinsoningen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import com.looker.droidify.compose.theme.DroidifyTheme
import com.looker.droidify.jinsoningen.JinsoningenUi
import java.io.File
import java.time.Duration
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Draws a dialog for real, without a phone, and taps in it. Set `FILE_DIALOG_PNG` to a directory to
 * look at the pictures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class DrawnDialogTest {

    protected lateinit var activity: ActivityController<ComponentActivity>

    @Before
    fun openScreen() {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    }

    @After
    fun closeScreen() {
        // Compose's main dispatcher lives as long as the process: work still queued when Robolectric
        // resets the looper would leave it waiting for ever, and the next test without a list.
        activity.get().setContent { }
        repeat(5) {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            Thread.sleep(10)
        }
        activity.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
    }

    protected fun show(house: Boolean = true, content: @Composable () -> Unit) {
        JinsoningenUi.get(activity.get()).updateHouseThemeActive(house)
        activity.get().setContent { DroidifyTheme(content = content) }
        settle()
    }

    /** A lazy list is laid out only when it is drawn, which Robolectric does not do by itself. */
    protected fun settle() = repeat(4) {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
        if (open.isNotEmpty()) window.draw(Canvas(speck))
        Thread.sleep(5)
    }

    private val speck = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

    /** The disk is read on other threads, so real time has to pass as well. */
    protected fun await(what: String, ready: () -> Boolean) {
        val end = System.nanoTime() + Duration.ofSeconds(5).toNanos()
        while (!ready()) {
            check(System.nanoTime() < end) { "$what; shown: ${nodes().flatMap { it.words() }}" }
            settle()
        }
    }

    protected fun views(view: View): List<View> =
        listOf(view) + ((view as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { views(g.getChildAt(it)) } }.orEmpty())

    private val open get() = ShadowDialog.getShownDialogs().filter { it.isShowing }

    protected val isOpen: Boolean get() = open.isNotEmpty()

    /** Of the dialog in front. */
    protected val window: View get() = open.last().window!!.decorView

    protected fun nodes(): List<SemanticsNode> = views(window).filterIsInstance<RootForTest>()
        .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }

    protected fun SemanticsNode.words(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    protected fun SemanticsNode.canBeTapped() =
        SemanticsActions.OnClick in config && SemanticsProperties.Disabled !in config

    protected fun shows(word: String) = nodes().any { word in it.words() }

    protected fun tap(word: String) {
        fun node() = nodes().lastOrNull { word in it.words() && it.canBeTapped() }
        await("no $word to tap") { node() != null }
        node()!!.config[SemanticsActions.OnClick].action!!.invoke()
        settle()
    }

    protected fun write(text: String) {
        fun node() = nodes().firstOrNull { SemanticsActions.SetText in it.config }
        await("no field") { node() != null }
        node()!!.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text))
        settle()
    }

    protected fun picture(name: String) {
        val view = window
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val directory = System.getenv("FILE_DIALOG_PNG") ?: return
        File(directory, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
