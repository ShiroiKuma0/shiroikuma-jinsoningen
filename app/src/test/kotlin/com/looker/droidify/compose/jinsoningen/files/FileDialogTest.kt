package com.looker.droidify.compose.jinsoningen.files

import android.app.AppOpsManager
import android.app.Application
import android.os.Environment
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ApplicationProvider
import com.looker.droidify.compose.jinsoningen.DrawnDialogTest
import com.looker.droidify.jinsoningen.JinsoningenBackup
import java.io.File
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowEnvironment

/** The file dialog, drawn for real. */
class FileDialogTest : DrawnDialogTest() {

    private lateinit var root: File
    private var picked: Triple<File, List<String>, Boolean>? = null
    private var dismissed = false

    @Before
    fun setUp() {
        root = Environment.getExternalStorageDirectory()
        listOf(
            "Backups/shiroikuma-jinsoningen_2026-12-30_10-00-00.zip", "Backups/notes.txt",
            "Books/Banzuke (Sato) -- [227] (2019) 相撲.pdf", "Books/deep/Keiko -- [06] (2021) 相撲 歴史.pdf",
            "Books/deep/plain.jpg", "a font with a rather long name that needs two lines to be read.ttf",
            "repositories.json", "settings.json", ".hidden.json",
        ).forEach { File(root, it).apply { parentFile!!.mkdirs(); writeText("x".repeat(3000)) } }
    }

    @After
    fun tearDown() {
        root.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun dialog(mode: SkFileMode, kind: SkFileKind? = null, house: Boolean = true) = show(house) {
        SkFileDialog(
            mode = mode,
            start = root,
            what = "Backup directory",
            kind = kind,
            name = "settings.json",
            onDismiss = { dismissed = true },
        ) { directory, names, replace -> picked = Triple(directory, names, replace) }
    }.also { await("the list") { nodes().any { "Backups" in it.words() } } }

    @Test
    fun aDirectoryIsEnteredAndTaken() {
        dialog(SkFileMode.DIRECTORY)
        picture("directory")
        assertFalse(shows(".hidden.json"))
        tap("Backups")
        await("inside") { nodes().any { "notes.txt" in it.words() } }
        tap("Use this directory")
        assertEquals(File(root, "Backups"), picked!!.first)
    }

    @Test
    fun onlyAFileOfTheKindIsMarkedAndHandedOver() {
        dialog(SkFileMode.OPEN, SkFileKind.SETTINGS)
        val font = nodes().single { n -> n.words().any { it.startsWith("a font") } }
        assertFalse(font.canBeTapped())
        assertFalse(nodes().single { "Open" in it.words() }.canBeTapped())
        tap("settings.json")
        picture("open")
        tap("Open")
        assertEquals(root to listOf("settings.json"), picked!!.first to picked!!.second)
    }

    @Test
    fun aFileThatIsThereIsReplacedOnlyOnASecondWord() {
        dialog(SkFileMode.SAVE)
        picture("save")
        tap("Save")
        assertEquals(null, picked)
        picture("replace")
        tap("Replace")
        assertTrue(picked!!.third)
    }

    @Test
    fun aSearchFindsTagsInTheDirectoriesBelow() {
        dialog(SkFileMode.OPEN, SkFileKind.BACKUP)
        tap("Search by name")
        write("-- 相撲")
        await("found") { shows("Search results") }
        assertTrue(nodes().any { n -> n.words().any { it.startsWith("Keiko") } })
        picture("search")
        tap("How to search")
        picture("how")
    }

    @Test
    fun theToolsAndThePlacesOpenTheirMenus() {
        dialog(SkFileMode.DIRECTORY)
        tap("How the list looks")
        picture("look")
        tap("Tiles")
        picture("tiles")
        nodes().first { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Storages and directories used last" }
            .config[SemanticsActions.OnClick].action!!.invoke()
        settle()
        assertTrue(shows("Type a path"))
        picture("places")
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp-xhdpi")
    fun unfoldedTheRowsStandInColumns() {
        dialog(SkFileMode.OPEN, SkFileKind.FONT)
        picture("wide")
    }

    @Test
    @Config(qualifiers = "ja-w336dp-h748dp-xxhdpi")
    fun foldedInJapaneseNothingIsSqueezed() {
        dialog(SkFileMode.DIRECTORY)
        assertTrue(shows("このディレクトリを使う"))
        picture("folded-ja")
    }

    @Test
    fun underTheLightThemeItIsLight() {
        dialog(SkFileMode.DIRECTORY, house = false)
        picture("light")
    }

    @Test
    fun aBackupIsWrittenToARealPath() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val directory = android.net.Uri.fromFile(File(root, "Backups"))
        val before = JinsoningenBackup.newestBackup(context, directory)!!.first
        assertEquals("shiroikuma-jinsoningen_2026-12-30_10-00-00.zip", before)
        val name = JinsoningenBackup.writeToDirectory(context, directory, byteArrayOf(1, 2))
        val file = File(root, "Backups/$name")
        assertArrayEquals(byteArrayOf(1, 2), file.readBytes())
        file.setLastModified(System.currentTimeMillis() + 60_000)
        assertEquals(name, JinsoningenBackup.newestBackup(context, directory)!!.first)
        assertTrue(File(root, "Backups").list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun theAccessIsAskedForAndCanBePutOff() {
        ShadowEnvironment.addExternalDir("shared")
        val context = activity.get()
        shadowOf(context.getSystemService(AppOpsManager::class.java)).setMode(
            "android:manage_external_storage", context.applicationInfo.uid, context.packageName, AppOpsManager.MODE_ERRORED,
        )
        show { SkAccessAtStart() }
        picture("access")
        tap("Not now")
        assertFalse(isOpen)
    }

    @Test
    fun theAccessIsAskedForOnlyAtAStartByHand() {
        val main = "android.intent.action.MAIN"
        val view = "android.intent.action.VIEW"
        assertTrue(startedByHand(anew = false, firstInProcess = true, action = main))
        assertFalse(startedByHand(anew = false, firstInProcess = true, action = view))
        // From the recent apps, after the process has ended.
        assertTrue(startedByHand(anew = true, firstInProcess = true, action = view))
        assertFalse(startedByHand(anew = true, firstInProcess = false, action = main))
    }

    @Test
    fun aJsonFileKeepsOneEnding() {
        assertEquals("a.json", jsonName("a"))
        assertEquals("a.JSON", jsonName("a.JSON"))
    }
}
