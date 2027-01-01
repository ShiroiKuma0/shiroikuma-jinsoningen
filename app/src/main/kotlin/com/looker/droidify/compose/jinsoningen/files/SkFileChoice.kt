/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: the ways the app asks for a place on the disk.
 * After 白い熊 走査, sk/SkFileChoice.kt.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.compose.jinsoningen.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.looker.droidify.R
import java.io.File
import java.io.FileOutputStream

// A file to save, a file to open, a directory: each shows the app's own dialog ([SkFileDialog]) where
// the app may see all files, and Android's picker where that is refused. What is handed over is an
// address in the one or the other form ([SkFiles]). Nothing else in the app may open a picker.

private const val MIME_JSON = "application/json"

/** The kinds of file the app opens. An empty ending: a name without one. */
enum class SkFileKind(
    @param:StringRes val label: Int,
    val endings: Set<String>,
    val mimes: Array<String>,
) {
    BACKUP(
        R.string.sk_files_kind_backup,
        setOf("zip"),
        arrayOf("application/zip", "application/octet-stream", "*/*"),
    ),
    FONT(
        R.string.sk_files_kind_font,
        setOf("ttf", "otf"),
        arrayOf("font/*", "application/octet-stream", "*/*"),
    ),
    ORG(R.string.sk_files_kind_org, setOf("org"), arrayOf("*/*")),
    PICTURE(
        R.string.sk_files_kind_picture,
        setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif"),
        arrayOf("image/*"),
    ),
    SETTINGS(R.string.sk_files_kind_settings, setOf("json", ""), arrayOf("*/*")),
    REPOSITORIES(R.string.sk_files_kind_repositories, setOf("json", ""), arrayOf("*/*")),
    CUSTOM_BUTTONS(R.string.sk_files_kind_custom_buttons, setOf("json", ""), arrayOf("*/*")),
}

/**
 * Asks for a directory, from [start] on, else from where the dialog was used last; [what] says what
 * it is for. The address is a real path ("file://") or a tree of Android's picker.
 */
@Composable
fun rememberDirectoryChoice(
    what: String,
    start: () -> Uri? = { null },
    onPicked: (Uri) -> Unit,
): () -> Unit {
    var open by remember { mutableStateOf(false) }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) onPicked(it)
    }
    val ask = accessTo(
        own = { open = true },
        system = { runCatching { system.launch(SkFiles.begin(start())) } },
    )
    if (open) {
        SkFileDialog(
            mode = SkFileMode.DIRECTORY,
            start = SkFiles.directory(start()),
            what = what,
            onDismiss = { open = false },
        ) { directory, _, _ ->
            open = false
            onPicked(Uri.fromFile(directory))
        }
    }
    return ask
}

/**
 * Asks where a JSON file is saved, and under which name; [what] says what it is. The file that is
 * handed over can be written: one that cannot is reported here, and nothing is handed over.
 */
@Composable
fun rememberJsonSaveChoice(what: String, name: String, onPicked: (Uri) -> Unit): () -> Unit {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_JSON)) {
        if (it != null) onPicked(it)
    }
    val ask = accessTo(
        own = { open = true },
        system = { runCatching { system.launch(name) } },
    )
    if (open) {
        SkFileDialog(
            mode = SkFileMode.SAVE,
            start = null,
            what = what,
            name = jsonName(name),
            writes = { listOf(jsonName(it)) },
            onDismiss = { open = false },
        ) { directory, names, _ ->
            open = false
            val file = File(directory, jsonName(names.first()))
            if (canWrite(file)) {
                onPicked(Uri.fromFile(file))
            } else {
                Toast.makeText(context, R.string.sk_files_save_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    return ask
}

/** [name] with the ending the app looks for when it opens the file again. */
internal fun jsonName(name: String): String =
    if (name.endsWith(".json", ignoreCase = true)) name else "$name.json"

/** Appending nothing makes the file, or leaves the one that is there as it is. */
private fun canWrite(file: File): Boolean =
    runCatching { FileOutputStream(file, true).close() }.isSuccess

/** Asks for one file of the [kind], from where the dialog was used last. */
@Composable
fun rememberFileChoice(kind: SkFileKind, onPicked: (Uri) -> Unit): () -> Unit {
    var open by remember { mutableStateOf(false) }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) onPicked(it)
    }
    val ask = accessTo(
        own = { open = true },
        system = { runCatching { system.launch(kind.mimes) } },
    )
    if (open) {
        SkFileDialog(
            mode = SkFileMode.OPEN,
            start = null,
            kind = kind,
            onDismiss = { open = false },
        ) { directory, names, _ ->
            open = false
            onPicked(Uri.fromFile(File(directory, names.first())))
        }
    }
    return ask
}

/**
 * The way to the app's own dialog ([own]), or to Android's picker ([system]) where the access to all
 * files is missing. It was asked for when the app was started ([SkAccessAtStart]), so not again here.
 */
private fun accessTo(own: () -> Unit, system: () -> Unit): () -> Unit =
    { if (SkFiles.allowed) own() else system() }

/**
 * Whether 白い熊 opened the app: not another app or a notification, and not a screen that is only made
 * [anew] while the app runs.
 */
internal fun startedByHand(anew: Boolean, firstInProcess: Boolean, action: String?): Boolean =
    if (anew) firstInProcess else action == Intent.ACTION_MAIN

/**
 * Asks for the access to all files where the app does not have it (白い熊, 2026-12-31, for all apps):
 * once a start by hand, and again at the next one. Put off, the app goes on with Android's picker.
 */
@Composable
internal fun SkAccessAtStart() {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(SkFiles.askable && !SkFiles.allowed) }
    if (!asking) return
    val openPage = rememberAccessPage { asking = false }
    SkDialog(
        onDismiss = { asking = false },
        wide = true,
        title = stringResource(R.string.sk_files_access),
        icon = Icons.Rounded.Folder,
        iconTint = SkUi.color(SkRole.FILE_DIRECTORY),
        buttons = {
            SkPill(stringResource(R.string.sk_files_access_later)) { asking = false }
            SkPill(stringResource(R.string.sk_files_access_yes), main = true, opens = true) {
                if (!openPage(context)) asking = false
            }
        },
    ) { Text(stringResource(R.string.sk_files_access_why)) }
}

/**
 * Opens the system's page of the access and tells, once the app is in front again, whether it was
 * given. The page's own answer is not waited for: it says nothing, and may come before the page is
 * even seen.
 */
@Composable
internal fun rememberAccessPage(onBack: (Boolean) -> Unit): (Context) -> Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val tell by rememberUpdatedState(onBack)
    // The page was asked for; the app has left the front since.
    val away = remember { booleanArrayOf(false, false) }
    DisposableEffect(lifecycle) {
        val watch = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && away[0]) away[1] = true
            if (event == Lifecycle.Event.ON_RESUME && away[0] && away[1]) {
                away.fill(false)
                tell(SkFiles.allowed)
            }
        }
        lifecycle.addObserver(watch)
        onDispose { lifecycle.removeObserver(watch) }
    }
    return { context ->
        away[0] = true
        away[1] = false
        SkFiles.openSettings(context).also { if (!it) away.fill(false) }
    }
}
