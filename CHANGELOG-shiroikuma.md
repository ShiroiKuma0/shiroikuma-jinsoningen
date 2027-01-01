# Changelog — 白い熊 人造人間

Everything this fork adds on top of stock [Droid-ify](https://github.com/Droid-ify/client).
Upstream's own changelog lives in `metadata/en-US/changelogs/`.

## 0.7.9+005 — 2027-01-01

### 白い熊 人造人間

- A list pulled down at its top synchronises the repositories, on all three tabs and also where the list is empty. It does the same as a tap on the sync button. The circle comes out under the open filters and goes when the bar under the search field takes over.
- A pull that drifts to the side no longer changes the tab. The tab changes only when the finger goes at least twice as far sideways as up or down.
- The app has the one file dialog of the house built in. It replaces Android’s picker in all nine places: import and export of the settings, the repositories and the custom buttons, the import of a font, the backup directory and the import of a backup.
- It has three forms (save, open, choose a directory), five looks of the list, four orders, hidden files on request, and the places menu with the storages, the directories used last and a path to type.
- Its search covers the open directory and everything below it, by name, by tags or by regular expression, with help, tag suggestions and the house filters above the results.
- A file that is there is replaced only after a second question, and a place that cannot be written to is reported.
- The backup directory may now be a real path. One chosen earlier with Android’s picker goes on working, also for the automation export.
- The UI page has a new section “File dialog” with the access and the tag list, and its colours are a group of their own under “Filters”. All texts are in Japanese too.
- Tests draw the dialog and cover its forms, the search, and a backup written to a real path.
- The app has its own share dialog in place of Android’s sheet, where the link of an app is shared. Every app that takes the link is a pill with its icon, in two columns on the unfolded screen. Held and moved, a pill finds its place, which is kept; held and let go, it shows its menu.
- “Add…”, always the last pill, adds a place inside another app, such as a chat, as a pill of its own, and brings hidden apps back. Such a place gets the link as it is where its app takes that, otherwise as a small page.
- Every pill can be edited: its name, its icon (one of 25, the icon of any app or any picture), its colour, and with two switches the frame and the text in that colour.
- The order, the hidden apps, the added places and the edits travel in the export. The UI page has a new section “Share dialog” with the reset of the arrangement; its colours are a group under “Filters”. Restoring the defaults keeps the arrangement.
- The UI page and the share dialog have one colour picker: a preview that stays in sight, the colours chosen before, sliders, and the number of the colour to read or to write.
- The file dialog needs the access to all files, which is asked for when the app is started by hand and does not have it. “Not now” goes on with Android’s picker, and the next start asks again. There is no second question before a file is chosen.
- Folding, unfolding or turning the phone closes no dialog any more; what was entered stays.
- In the file dialog, opened filters take the room of its head instead of the list’s; a filter held with a still finger explains itself and is not switched; “Name” sets the tags of a search aside and “Tags” brings them back.
- Tests draw the share dialog and cover sending, holding, moving, hiding, editing, the export and the direct targets.

## 0.7.9+002 — 2026-12-30

### 白い熊 人造人間

- The app list has the full house filter look. Under the search field a share bar shows how many apps are not installed, up to date or have an update; a tap chooses that state, a second tap shows all again.
- The fold button opens all filters in place: State with counts, Category, Repository and Sort by. In the small size each group is one line that scrolls; “All” wraps every chip into view. The panel stays open until it is folded, also after a restart, scrolls away with the list and comes back when the list is scrolled up.
- State, category and repository can be combined, and they apply to all three tabs; before, a category applied to Explore only and excluded a repository. Installed offers two states, Updates none.
- Every category has its icon and a colour by kind: light blue for words and talk, green for system and control, heavy blue for the net, orange for play and media, yellow for everyday tools.
- The row shows what is on as tokens, or, with nothing on, the pinned filters: Update available, Up to date and Automation to begin with. Holding a chip and dragging it rearranges it within its group, carries it up into the row to pin it, or back down to take it out; a group’s name drags its whole line. Held and let go, a chip explains itself.
- The tabs are the house tab bar with icons and stand above the search field, so that the share bar is directly under it.
- The sort icon left the title bar, since the order is among the filters. Favourites and Repositories moved into the ⋮ of the search field. Synchronise is green, the Settings cog yellow; their long-presses are unchanged.
- Back takes the filters off first, then empties the search, and leaves 族 and the open panel alone.
- The menus are in the house look: the ⋮ of the search field and the custom buttons’ menu have outlined rows with coloured icons.
- The UI page has a new section “Filters” with every colour and size of the search field, bar, chips, panel, tabs and menus, and a “Reset filter order” row. All of it, the order and the pins included, travels in the export; restoring the defaults keeps the order and the pins.
- The whole UI page, its pickers and the Export / Import panel are translated into Japanese; they were English only. They say “directory” throughout.
- The fast scroller counts the room the open panel takes, and takes the panel along when it jumps.
- Tests cover the state, category and repository query with its counts, the bar, the panel in both sizes, dragging and pinning, the export of the new settings, and the main screen with filters on every tab.

### Upstream Droid-ify v0.7.9

Rebased onto upstream **`v0.7.9`** (the previous base was `v0.7.8`). The build counter restarts at `+001`; the version code goes on rising.

What the sync brings, and what it meets in our fork:

- Installation moved into its own screen, `InstallActivity`, which is not kept in the history. The fork’s theming still starts before the main screen is created.
- Installs on Android 11 and below and other installation issues fixed; the Shizuku permission listener is removed after its answer and on cancel. The fork’s own Shizuku package check is kept.
- “Delete APK on install” is on by default for every installer type, and the Settings import accepts any file type. The fork’s Settings page keeps its own labels and backup names.
- Crashes fixed on Android 6 (serialization), Android 13 (a system bug) and in the background service timeout; sync can be cancelled, and a repository disabled mid-sync no longer crashes.
- Download state is observed in the view lifecycle, and the app detail title is hidden when the page is at its top.
- Translations updated across many languages; the en-SHAW locale no longer overrides en and en-US.
- Upstream’s CI workflows, including the new `notify.yml`, stay off on `custom`, as before.

Upstream’s own notes for this release, verbatim:

# Fixes
- Improved installer security
- Session install on Android 11 and below [(#10)](https://codeberg.org/droidify/client/pulls/10)
- Other installation issues [(#13)](https://codeberg.org/droidify/client/pulls/13)
- APK file permission on Android 6.x
- Release file name checked before install
- Signature mismatch now counted as invalid
- Background service timeout crash
- Android 13 system bug crash
- Network calls cleanup faster [(#14)](https://codeberg.org/droidify/client/pulls/14)
- Repo sync can be cancelled without freezing
- Settings import accepts any file MIME type
- en-SHAW no longer overrides en/en-US
- Download state observed correctly
- Unknown cache files no longer deleted

# Changes
- App detail title hidden when at top.
- Delete APK on install is now enabled by default, unless you modified it previously
- Improved performance across the app

## 0.7.8+004 — 2026-12-30

Built on upstream **`v0.7.8`**, the same base as `0.7.8+001`; nothing new from upstream.

### 白い熊 人造人間

- The search field is always visible, above the tabs, instead of behind a magnifier icon. It shows how many apps are found and how many the tab holds; its ✕ empties the text only.
- 族, the round button at the left of the filter row, shows only the sister apps on all three tabs: every app whose package starts with `shiroikuma.`, and every installed app that declares the family’s automation contract. Holding it explains it.
- The app list’s filter row uses the house filter look: the chosen category and a sort order other than the default are tokens with a 3 dp frame and their own ✕, and the unfiltered list a thin “All apps” chip.
- “✕ All” appears once two or more filters are on and clears them together; the search text stays.
- The fold button at the right opens the category list as before, and its badge counts the filters that are on.
- The search text now also reaches the Updates tab when that tab is opened after the text was typed.
- The description of the UI page's row in Settings is translated into Japanese; it was the last string without a translation. “Clear filter” is reworded there to match the new row.
- The version code is a plain number that rises by one with every build (`7800004`), no longer computed from upstream's code, and a build refuses to overwrite an existing APK.
- The fork has its first unit tests: the 族 query and the totals, the search field and filter row, and the main screen driven through search, 族, the tabs and back.
- Not yet: the fold-under with its groups, drag, pins and two sizes, and the “Filters” section on the UI page.

## 0.7.8+001 — 2026-09-13

Built on upstream **`v0.7.8`** (the previous base was `v0.7.7`). A sync release with no new fork
feature. Upstream's own notes list four fixes; the one that mattered here was the Material You
rewrite, which rebuilt the exact function the fork's theme diversion lives in.

### Upstream Droid-ify v0.7.8

- **Material You is a runtime overlay now.** The three `Theme.Main.Dynamic*` styles lose their ~90
  hand-mapped `system_accent` / `system_neutral` colours and become empty aliases of the plain
  styles; instead `MainActivity.applyTheme` lays Material's own
  `ThemeOverlay.Material3.DynamicColors.{Light,Dark}` over whatever `setTheme` applied, plus a new
  `ThemeOverlay.Main.Amoled` for the black variants. Dynamic colours follow the wallpaper again on
  Android 12+ instead of a stale mapping. `getThemeRes` is rewritten around new `isNightMode`,
  `isDarkTheme` and `isAmoledTheme` helpers.
- **A repository import restores the state you had.** `importRepos` used to skip every address it
  already knew; it now updates an existing repository's enabled flag and authentication from the
  import, and clears `lastModified` / `entityTag` when the enabled flag flips so the next sync
  refetches. This changes what a 保存復元 restore of the `repositories` category does on a phone
  that already has the repositories — it re-applies their state rather than leaving them as found.
- **A scanned repository QR code opens the add-repository form**, pre-filled. Upstream fixed this
  with `mainActivity.navigateAddRepository(repoAddress = content)` — the very call the fork's
  `0.7.6+001` patch used, so that patch is upstream's now and drops out of the fork's history.
- **The root installer no longer deletes the APK it just installed** (the `DELETE_COMMAND` /
  `utilBox` path is gone).
- **Plurals carry their number** — `%d day(s)` / `%d hour(s)` in every language, with
  `toDisplayString` using `pluralStringResource(res, n, n)`, so sync-interval labels read
  "2 hours" rather than a bare noun. Applied to all ~45 translations with `sed`.
- **The version comes from the package now.** `val latestVersionName` is gone — `versionName` is a
  plain literal in `defaultConfig` — the `buildConfigField VERSION_NAME` block is deleted, and the
  Settings version row reads `packageManager.getPackageInfoCompat().versionName`.
- **Toolchain:** compileSdk 37.1 (`release(37) { minorApiLevel = 1 }`), AGP 9.3.1 → 9.4.0, Kotlin
  2.3.10 → 2.4.20 (with `-Xcontext-parameters` dropped, context parameters being stable now), and
  fifteen library bumps — Material 1.14.0, AppCompat 1.8.0, core 1.19.0, Fragment 1.9.0, Lifecycle
  2.11.0, Coil 3.6.2, OkHttp 5.5.0, Hilt 2.60.1, Jackson 2.22.2, coroutines and serialization
  1.11.0, sqlite 2.7.0, WorkManager 2.11.2, JUnit 6.1.3, mockk 1.14.11.
- Refactors that change nothing visible: `bundleOf` → explicit `Bundle()` in four fragments,
  `stringResource` instead of `context.getString` in `ReleaseItem`, `preferences.edit {}`,
  `Locale.forLanguageTag`, deprecation cleanups, and five unused resources removed (the old
  `settings_page` / `enum_type` / `switch_type` layouts, `ic_apk_install`, `ic_language`).
- **Upstream is moving to Codeberg.** The README now calls GitHub a mirror of
  `codeberg.org/droidify/client`; releases stay on GitHub "until the migration finishes", so the
  fork's `upstream` remote is unchanged for now. The two release notifiers are merged into one
  `notify.yml`, and `release_build.yml` attaches the store changelog. Nine Weblate commits and a
  README/banner redesign round it out.

### 白い熊 人造人間

- **The house theme must skip the overlay.** Upstream's new `applyTheme(theme, dynamicTheme)` has
  the exact name and signature of the fork's, and with dynamic colours on it would lay the
  wallpaper's accent straight over the black-yellow knobs. The merged function publishes
  `houseThemeActive`, applies the theme, and returns before the overlay whenever the house theme is
  active; Light + dynamic keeps upstream's overlay, so the Light escape hatch is now upstream's real
  Material You rather than the old hand-mapped one. `isLightTheme` is defined as `!isDarkTheme`,
  upstream's own helper, and `stockThemeRes` is upstream's new body.
- **`BuildConfig.VERSION_NAME` needs no fork block any more.** The fork used to mirror upstream's
  `buildConfigField` with its own value; with that block gone, AGP's generated constant comes from
  `defaultConfig.versionName`, which the fork tail already sets to `0.7.8+001`. The User-Agent
  (`shiroikuma-jinsoningen/0.7.8+001-release`) and the Settings version row both read our version
  without a line of fork code.
- **The Settings version row** keeps our title and GitHub link over upstream's package-info value.
- **The new `notify.yml` is removed** along with the modified `release_build.yml`. GitHub registers
  workflows from the default branch, which is `custom`, so with the directory gone nothing is
  listed and nothing can fire on a release — the server-side disable of old is no longer even a
  thing to maintain.

### Packaging

- `versionName` `0.7.8+001`, `versionCode` `7800001` (`780 × 10000 + 1`) — the build counter resets
  to `001` on every upstream sync.
- Built against compileSdk 37.1 on AGP 9.4.0 / Kotlin 2.4.20, Gradle 9.7.1 on JDK 21.

### Known limitation

The fast scrollbar's thumb still reads the static theme (see `0.7.7+001`); nothing in this release
changes that.

## 0.7.7+001 — 2026-09-05

Built on upstream **`v0.7.7`** (the previous base was `v0.7.6`). A sync release with no new fork
feature — but not a quiet one either: upstream rewrote the exact code the fork's "Update all" work
sat on, so that patch had to be ported rather than replayed.

### Upstream Droid-ify v0.7.7

- **A scrollbar replaces the scroll-up FAB.** A new hand-written `RecyclerFastScroller` draws a
  draggable thumb on every list, and the floating "scroll to top" button is deleted. The FAB slot in
  the layout is now the Update-all button and nothing else — it was renamed `scroll_up` → `update_all`
  and carries its label, icon and initial visibility in the XML rather than being dressed at runtime.
- **The sync-service binding leaves the app-list fragments.** `AppListViewModel` loses its
  `syncConnection` and its `updateAll()`; the tap now travels to a new `TabsFragment.updateAll()`
  through `parentFragment`. One binder for the three tabs instead of one per tab.
- **A memory leak on the home screen is fixed.** `TabsFragment` registered a `ViewTreeObserver`
  global-layout listener that captured the fragment and was never removed, so every visit to the home
  screen leaked one. It is now an `addOnLayoutChangeListener`, which dies with the view.
- **Custom buttons gain `{{source_code}}`**, so a button's URL template can interpolate the app's
  source-code link. The editor also loses its show-more toggle — the template chips are now a single
  horizontally scrolling row — and drops the hand-placed spacers for a spaced column.
- **Screenshots are no longer reversed in RTL locales**, and `Product.Screenshot.url()` stops
  returning a tinted placeholder for a video: it returns the real path and no longer needs a
  `Context`.
- **`UnarchiveWorker` finishes.** It waited on `downloadState.last()` — a flow that never completes —
  so an unarchive job hung forever; it now waits for `first { it isComplete packageName }`.
- `getParcelable*` compat helpers replace the deprecated calls, and the transparent status and
  navigation bars are gated to Android 11–14 (Android 15 does it itself).
- Build housekeeping: the JVM toolchain pinning is removed along with the `foojay-resolver` plugin,
  the Gradle wrapper moves 9.6.1 → 9.7.1, and LeakCanary is enabled for `debug`.
- Weblate updates across fifteen locales, with six dead ones deleted (Sinhala, Javanese, Lojban, both
  Kurdish variants, Tamazight). Japanese gains the QR-scanner strings from the previous cycle.
- Repository governance that never reaches this fork: a code of conduct, a rewritten contributing
  guide, redesigned issue templates, and a release PAT in upstream's own CI.

### 白い熊 人造人間

- **The per-row progress plumbing survives untouched.** `installStates`, `downloadState` and
  `downloadConnection` are about downloads and installs, not about syncing, so they stay on
  `AppListViewModel` even though upstream stripped that class of its service connection.
- **The routing moved to upstream's.** `startUpdateAll()` now calls
  `(parentFragment as? TabsFragment)?.updateAll()` instead of the ViewModel method upstream deleted,
  and still arms the eight-second hold that makes the button say "Updating…" before the first
  download reports in.
- **The patch shrank.** With the label, icon and alpha now set in the layout, the fork's runtime code
  sets only what it actually varies — the button's text and its enabled state — and `updateFabState()`
  reads `_binding.updateAll` after the rename. Following upstream's structure here rather than forcing
  the old diff means less to conflict on the next sync.

### Packaging

- `versionName` `0.7.7+001`, `versionCode` `7700001` (`770 × 10000 + 1`) — the build counter resets to
  `001` on every upstream sync.
- Built on Gradle 9.7.1. With upstream's toolchain block gone the build no longer provisions a
  JetBrains JDK 17; it compiles on whatever JDK Gradle runs on, which here is JDK 21.

### Known limitation

The new scrollbar's thumb is a drawable resolving `?attr/colorPrimary` and `?attr/colorOutline`
against the theme, so it inherits the house yellow from `Theme.Main.Jinsoningen` — but it reads the
**static** theme, not the live UI-page knobs, so a colour change does not reach it until the app
restarts. Every other legacy surface repaints immediately.

## 0.7.6+008 — 2026-09-05

Built on upstream **`v0.7.6`**, same base as `0.7.6+005`. No upstream change and no new feature:
this release fixes a crash in the automation path that only ever fired when nobody was watching.

### A refused foreground start no longer kills the app

- **A broadcast is a background start on API 31+.** Without a foreground-start allowance —
  which comes from *recent interaction* — `startForegroundService` throws
  `ForegroundServiceStartNotAllowedException`, and an exception escaping `onReceive` kills the
  process. Opening the app and running a backup by hand always worked; the unattended batch, and a
  restore onto a clean phone, crashed. **The failure was inversely correlated with how closely
  anyone was watching**, which is why it survived a rollout.
- **There are four such sites, not one**: the receiver's `startForegroundService`, the §1 service's
  own `startForeground`, the provider's start of the data service, and the §2a service's own
  `startForeground`. **Each service is its own site** — guarding the thing that starts it does not
  cover it.
- The §2a service's was the worst of them. It already had a `try`/`finally` that closed the
  descriptor, which **reads as a guard and is not one**, and by the time it runs the provider has
  already answered `OK:<job_id>` — so dying there left the caller waiting on a job that no longer
  existed.
- **Catching alone would not have been enough.** It converts the crash into a *silent* no-export:
  the caller waits out its whole timeout and reports "no response", which is indistinguishable from
  an app that never implemented the contract. Every site now replies.
- Each service reads its reply address **before** the call that can fail, and still goes foreground
  **before any early return** — so the rule that the platform requires the notification and the rule
  that a refusal must have somewhere to answer both hold at once.

### The refusal says whether it can be repaired

- The reply is the keyed `ERROR:no-foreground-start` **only when a battery-optimisation exemption
  would genuinely fix it** — the platform's own refusal *and* `!isIgnoringBatteryOptimizations`.
  A caller keys on that string to offer a 「電池最適化を除外」 button.
- **A refused foreground start is not single-cause** the way a missing All-Files grant is: it can
  also be a missing `FOREGROUND_SERVICE` permission, or — on EMUI — アプリ起動管理 set to 自動管理,
  which no app can change for itself. Emitting the key unconditionally would earn a button that
  cannot fix the fault, and a row offering a button that changes nothing is worse than one naming
  the exception. So the condition is a predicate the code evaluates, not a rule to remember.
- Every other failure keeps a descriptive line, carrying the exception's class name when its message
  is null (`ERROR:null` reads as our bug rather than the platform's), with newlines flattened —
  `result` is **one line**, and `LIST_CATEGORIES` answers are newline-delimited, so an unflattened
  platform message would corrupt a caller's parse rather than merely read badly.

### Not verified end to end

Both batch runs against this code returned `ERROR:no-storage-access` in about 3.5 seconds with no
crashes — the app refuses earlier, because it has not been granted All-Files-Access and the contract
requires a declaring app to answer with that key rather than quietly writing somewhere else. So the
four guards ship **neither verified nor contradicted**: nothing in those runs reached them. Granting
the storage permission and retrying is what will exercise them.

## 0.7.6+005 — 2026-09-04

Built on upstream **`v0.7.6`**, same base as `0.7.6+001`. No upstream change: this release is the
fork's implementation of the **保存復元 automation contract v2**, which turns the headless export
into something 白い熊 応用管理 can restore onto a wiped phone.

### The gate opens, and the token becomes opt-in

- **`automation_enabled` now defaults to ON, and a new `automation_require_token` defaults to OFF.**
  v1 shipped the app closed: a caller needed 白い熊 to flip a switch and paste a 48-character secret.
  A pasted secret cannot survive a wipe, and the case this family now exists to serve is restoring
  apps *and their data* onto a clean phone where nothing has been configured. There is nothing to
  turn on and nothing to paste any more.
- **A token sent to this app while it is not asking for one is IGNORED, never refused.** Tokens live
  in task arguments that outlive the setting they were pasted for; refusing them would turn "白い熊
  turned a switch off" into "half the batch mysteriously fails".
- **Both checks live in one function**, `AutomationAuth.refuse()`, returning either null or the exact
  `ERROR:` line — so no receiver, provider or service can order them differently and let "automation
  disabled" and "bad token" drift apart.
- **The three gate writes are `commit()`, never `apply()`, because this gate fails OPEN.** With the
  default flipped to true, a write that never reaches disk does not fall back to "off" — it falls
  back to **ON**. 応用管理 force-stops an app with `SIGKILL` the instant it replies to an import,
  which is exactly where a queued write is lost, and turning an app off is the action most likely to
  be running near a force-stop. The token write is the worst of the three to lose: a copy already
  pasted elsewhere silently stops matching.
- The UI page's Export / Import section now carries three rows — the master switch, "Use
  authorization token?", and the token itself, **shown only while it is being asked for**. A
  48-character secret sitting under an off switch invites pasting it somewhere it will do nothing.

### The data door — a provider, a verified caller, and a file descriptor

- **A `ContentProvider` at `shiroikuma.jinsoningen.automation`**, exported with no permission,
  answering `describe` / `export` / `import` / `cancel`. It exists because **a broadcast cannot tell
  you who sent it** — v1's answer to that was the shared secret, and the secret is what a wipe
  destroys — and because a caller must draw a list row per app *before* any export exists, which a
  broadcast round trip is the wrong shape for.
- **`import` exists only here and never gets a broadcast action.** An import overwrites this app's
  data, and the receiver is exported with no permission — an import there would let any app on the
  phone wipe any sister app.
- **The caller is checked three ways**: an **exact package name** from a two-entry map, the **uid**
  the kernel reports for it, and a **pinned SHA-256 of its signing certificate**. Never a prefix: a
  package name is not a namespace anyone owns, so any sideloaded app may call itself
  `shiroikuma.evil` — and since the caller supplies the destination, a prefix check would have been
  strictly weaker than the token it replaced. The certificate pin closes the case that matters most
  on a clean phone, where the absent caller's name is a name anyone can take.
- **The payload moves through a `ParcelFileDescriptor` the caller opens** — not a path, not a URI.
  The caller renames its staging directory on commit and encrypts and checksums per file it knows
  about, so a file dropped in from outside would be renamed out from under it, sit in plaintext
  inside an encrypted backup, and go unverified. The descriptor is `dup()`ed before it leaves the
  binder call and closed in a `finally` on every path, including the one where the foreground start
  is refused.
- **A refusal is returned, never thrown** — an exception across a binder reaches the caller as a
  `RuntimeException` carrying our stack trace.
- **`describe` answers a header JSON outside the archive** — app id, version, `format`,
  `min_format_readable`, `requires_launch_first: false`, and what the backup contains — so
  compatibility is judged before megabytes are streamed into an app that would reject them. It reads
  only `PackageManager` and an enum, so it never touches the DI graph.
- **Manifest `<meta-data>`** (`contract=2`, `format=1`, `min_format=1`) lets a caller decide whether
  this app is backupable **without waking it**, which matters because a frozen app cannot be asked
  anything. `<queries>` names both callers: without it the reply's `setPackage()` fails **silently**
  on Android 11+, and reading a caller's certificate needs package visibility too.

### Export and import, off the broadcast window

- The work runs in a **`specialUse` foreground service** with a partial wakelock, streaming the ZIP
  straight into the caller's descriptor and counting bytes as it writes — the caller owns the file
  and it may be an anonymous pipe that could never be stat'ed.
- **`startForeground` now precedes every early return**, including the ones that turn straight round
  and stop. Once `startForegroundService` has been called the platform requires the notification
  whatever the service then decides, and enforces it by killing the process — so a caller retrying
  with a stale job id was **fatal to the app it was retrying against**.
- **One `handedOff` flag, not a guard per failure**: the descriptor is drained from the handover map
  and closed unless the coroutine took it, because a refused foreground start is only one of several
  ways to leave that window.
- **Import spools the descriptor to a cache file rather than a byte array**, deleted in a `finally`.
  Reading the whole archive before touching anything is the guarantee — a partial read would import
  half an archive — but an archive of ours is as large as the imported fonts inside it, so the bound
  belongs on disk. `JinsoningenBackup` gained stream-**factory** forms of `categoriesIn` and
  `restore`: the ZIP is read twice, once to see what it carries and once to apply it, so a spooled
  import must reopen rather than rewind a descriptor it does not own.
- **The automation import writes the UI knobs synchronously.** The force-stop that protects an import
  would equally discard an `apply()` still in flight, and the `ui` category is the entire house look
  — the restore would have reported success and come back with none of it. The Export / Import panel
  keeps the async write on purpose: it restores on the **main** dispatcher, where a blocking write
  does not belong, and its "Restart now" is an orderly shutdown that flushes the queue. Every other
  category was already durable on return.
- **Progress reaches the data door too**, with the job id as the correlation id, through **one**
  sender shared with the batch path — two copies is how the category `item` extra ends up on one path
  and not the other.

## 0.7.6+001 — 2026-08-24

Built on upstream **`v0.7.6`** (the previous base was `v0.7.5`). A sync release, but not a silent
one: upstream's headline feature shipped with its success path unfinished, and its new button
arrived outside the fork's theming, so both are fixed here.

### Upstream Droid-ify v0.7.6

- **Add a repository by scanning a QR code.** The repository screen gains a second, smaller button
  above "Add repository" that opens a camera scanner. This pulls in QuickieFOSS — a camera-based,
  ML-free QR decoder — so the app now requests the **camera permission**, which it never did before.
  The permission is only ever exercised by opening the scanner.
- **Repository icons are shown.** Each row in the repository list fetches the repo's own
  `icons/icon.png`, sent with that repository's credentials, instead of leaving the icon blank.
- **Cache cleanup actually runs.** The cleanup schedule was subscribed in a way that skipped its
  first value, so on a fresh install nothing was ever cleaned up until the interval setting was
  changed by hand. Cleanup also moved off a raw thread onto a coroutine.
- **A failed download no longer leaves its partial file behind** when the server answers with an
  HTTP error, so a retry starts clean.
- **Repository rows sit flush** with the rest of the app — the 12 dp side margin is gone — and a
  disabled repository shows a plain state chip rather than a cancel cross.
- `UnarchiveWorker` logged under `CleanUpWorker`'s tag, so its messages were filed under the wrong
  worker.
- Weblate updates across seven locales. Japanese is untouched this cycle.
- Housekeeping with no user-visible effect: AGP 9.3.1, core-library desugaring turned back on (the
  scanner needs it), the FAB inset helper takes a size rather than a boolean, and upstream replaced
  its own `update.sh` release script with `release.sh`.

### 白い熊 人造人間

- **A scanned QR code now actually opens the add-repository editor.** Upstream built the editor
  fragment on a successful scan and then threw it away without ever showing it, so scanning a valid
  repository address did nothing — no editor, no error, no feedback. Every other outcome (cancel,
  denied permission, unreadable code, empty content) was wired up correctly, which is what made the
  feature look finished. The scan result is now handed to the same navigation the "Add repository"
  button uses, with the scanned address pre-filled.
- **The scanner button takes the house look.** The theming pass covered extended FABs, but a plain
  FAB is a different class hierarchy entirely and nothing in the app had used one before, so
  upstream's new scanner button turned up in Material's stock colours on our black ground. A plain
  FAB standing beside an extended one is the secondary action, so it now takes the outlined
  treatment the fork already gives secondary buttons — a surface ground with the accent on the icon
  — instead of competing with the primary button for attention.

### Packaging

- `versionName` `0.7.6+001`, `versionCode` `7600001` (`760 × 10000 + 1`) — the build counter resets
  to `001` on every upstream sync.
- The APK now carries `android.permission.CAMERA`, merged in by the QuickieFOSS library rather than
  declared by us.
- Built with AGP 9.3.1, upstream's bump.

### Known limitation

The scanner screen itself belongs to the QuickieFOSS library and is its own Activity, so it sits
outside the fork's theming and keeps the library's own appearance. It is almost entirely camera
preview, so there is little chrome to clash.

## 0.7.5+001 — 2026-08-16

Built on upstream **`v0.7.5`** (the previous base was `v0.7.4`). This is a sync release: it carries
upstream's new work and the fork's own patches re-landed on top of it. No fork feature changed.

### Upstream Droid-ify v0.7.5

- **Networking moved from Ktor to plain OkHttp.** `KtorDownloader` became `OkHttpDownloader`, the
  header builders became okhttp's own `Headers`, and image loading switched to Coil's OkHttp
  fetcher. One less layer under every download, sync and icon fetch; behaviour is unchanged.
- **Installs are more reliable.** The installer used to be one long-lived instance closed after each
  job, which could leave the queue wedged after a settings change; each job now builds its own and
  catches its own failures, so one bad install marks that package failed instead of jamming
  everything behind it.
- **Sync failure notifications name the status code** — "Invalid server response: HTTP 404" rather
  than a bare "Invalid server response".
- **The download-stats worker no longer busy-waits**, which was burning CPU on the first launch
  after an install.
- **Metadata is parsed to the F-Droid server spec**, so fields that were being dropped now survive;
  the dead `flattrID` property is gone.
- **The install button's width matches the header** it sits under on the app page.
- New **Kurdish (Kurmanji)** translation, plus 76 Weblate updates across 20 locales — the Japanese
  strings in particular got a large rework.
- Housekeeping with no user-visible effect: the `alpha` build type is gone, core-library desugaring
  and `kotlinx-datetime` are dropped, `BootReceiver` moved out of the `Application` class, sync
  scheduling moved into `SyncService`, and an allocation pass went over the tab, repo-edit and
  app-detail code.

### 白い熊 人造人間

- **Our User-Agent survived the OkHttp rewrite.** Upstream replaced the whole HTTP-client provider,
  so the identity had to move from Ktor's `UserAgent` plugin into the new request interceptor; the
  app still identifies itself as `shiroikuma-jinsoningen/<version>`, never as Droid-ify.
- **Our bordered dialogs survived the icon-library removal.** Upstream dropped Compose's
  `material-icons-extended` for local vector drawables, rewriting the exact import blocks where the
  repo-detail and custom-button screens pull in our yellow-edged `AlertDialog`. Both changes are
  kept — the icons are upstream's new drawables, the dialogs are still ours.
- **The app-list title still reads from `application_name`**, so the Compose list header says
  白い熊 人造人間 rather than the upstream name it was reverted to.
- Upstream deleted two of its own CI workflows this release; the fork's removal of all five stands,
  and the fork still builds and signs locally rather than in CI.

### Packaging

- `versionName` `0.7.5+001`, `versionCode` `7500001` (`750 × 10000 + 1`) — the build counter resets
  to `001` on every upstream sync.
- Built with AGP 9.3.0 on Gradle 9.6.1, both upstream's bump.
- Upstream removed its `docs/` directory, so the README's build notes no longer point at it.

## 0.7.4+011 — 2026-08-06

### "Update all" reports what it is doing

- The button was never dead: a tap enqueued the downloads and the installs ran. Nothing on screen
  said so, though — the rows carry no download state, there is no snackbar, and the button itself
  never changed — so the only feedback was a notification, and a row that vanished tens of seconds
  later. It read as a dead button.
- **The button answers the tap.** It switches to "アップデート中…" immediately, before the settings
  read and the database query that precede the first download, and is disabled while work is in
  flight — a second tap used to re-queue everything mid-flight. It holds that state for eight
  seconds on the strength of the tap alone; real queue state takes over as soon as there is any,
  and holds until the last install finishes.
- **Every row carries its own state**, in the summary line with a slim bar along the bottom edge of
  the card: download queued → connecting → downloading, `4.2 MB / 12.0 MB` against a determinate
  bar → install queued → installing. Going idle restores the row's own summary. The list adapter is
  shared, so the Explore and Installed tabs show it too. Every row string is upstream's own and
  already translated; only the button's "Updating…" is new.
- `AppListProgress` folds the download queue and the install queue into one state. `awaitingInstall`
  covers the seam between them: a finished download leaves `DownloadService.State.Success` standing
  while the file waits for `InstallManager` to claim it, and during an "update all" that wait lasts
  as long as the install ahead of it — the row would otherwise look idle at exactly the moment it
  sits between two queues. A package leaves the set the moment the installer reports any state of
  its own, so a failed install — whose entry `SessionInstallerReceiver` removes again — cannot
  strand a row on "queued".
- Progress is reported per read, far faster than a list can usefully repaint, so the download state
  is sampled at 200 ms and rows rebind through a RecyclerView payload: a tick touches the status
  line and the bar, never the icon load.
- Material refuses to switch a **visible** progress indicator into indeterminate mode, and every
  download→install transition asks for exactly that; the row hides the bar across the switch.
- The bar is painted by the fork's own paint routine, called on the leaf: AppCompat substitutes no
  progress indicator, so the tinting inflater never sees one. Under Light it keeps stock colours.

## 0.7.4+010 — 2026-08-04

### Imported fonts reach the last screens that were missing them

- Several adapters build their views **in code** rather than inflating them —
  `AppDetailAdapter`, `CustomButtonsAdapter`, the app-list header, the screenshot strip, the section
  title — so they never pass the tinting inflater. Their *colours* were always right (they resolve
  them in the view-holder constructor through the patched `getColorFromAttr`); their **typeface was
  not**, so an imported font skipped them entirely, on every path.
- `applyTypography()` sets typeface, slant and letter spacing and **never colour**. That constraint
  is what makes it safe to run over adapter-built rows at any moment: it cannot undo a distinction
  an adapter drew, which is why a blanket repaint was the wrong tool. It is hooked to each
  RecyclerView's child-attach, so rows take the font as they scroll into view.
- **Knob changes now reach live legacy screens.** The UI state fires a plain change listener — the
  legacy Views cannot observe Compose state — and `MainActivity` repaints the visible hierarchy and
  rebuilds its RecyclerViews from it, carrying scroll position across. Detaching and re-attaching
  the adapter is what forces `onCreateViewHolder` to run again; `notifyDataSetChanged()` alone
  re-binds the holders it already has. The refresh is posted, so dragging a slider coalesces onto
  the next frame instead of rebuilding a list per pixel, and it is unregistered in `onDestroy`
  because the UI state is a process-wide singleton.

## 0.7.4+009 — 2026-08-04

### The Light theme is a real escape hatch

- **Light means upstream's light, dark means the house black-yellow.** Picking Light in
  Settings › Theme now hands back Droid-ify's own light style untouched. `SYSTEM` and
  `SYSTEM_BLACK` follow the system honestly — light in day mode, the house theme in night mode —
  and `DARK` / `AMOLED` are always the house theme.
- Diverting the theme resolution alone would not have worked: the house look lives in four places,
  and the View tinter would have repainted a light theme black a moment after the picker set it.
  All four now read one live flag, published by `MainActivity` from the same settings flow that
  calls `setTheme`:
  - `getThemeRes` returns upstream's `Theme_Main_{Light,DynamicLight}`;
  - `Context.getColorFromAttr` answers nothing, so every lookup falls through to the stock theme;
  - the tinting inflater, the per-fragment paint and the window background all no-op;
  - `DroidifyTheme` defaults `useHouseTheme` off, so the Compose screens use upstream's schemes.
- Under Light the UI page's knobs are still stored but nothing reads them, so the **Colours**
  section says so plainly instead of leaving the sliders looking dead — dim text, not a warning
  colour. Switching back to Dark or Amoled restores every setting exactly as it was.

## 0.7.4+008 — 2026-08-04

The first published build. Base: upstream release tag `v0.7.4` (`versionCode` 740).

### Major features

- **The 白い熊 人造人間 UI page** — every colour, font and size on one page, reachable from Settings
  or by **long-pressing the toolbar cog** on the main screen (which opens it directly, skipping
  Settings). Sections: Export / Import · Colours (Surfaces · Text · Accents and lines) · Typography
  (Body · Headings · Secondary lines · Spacing) · Shape and borders · Icons · Density · Reset.
- **Live theming.** Every write lands in SharedPreferences *and* in Compose state, so dragging a
  slider repaints the app underneath the page. Each group ends in a preview, and the page is themed
  by the values it edits.
- **RGBA colour picker** with four channel sliders over a live preview drawn on the real app
  background (so alpha reads honestly), above a one-click row of the colours picked before — seeded
  with the house palette so it is useful on a fresh install.
- **Imported fonts.** Any `.ttf`/`.otf` is copied into app storage and offered app-wide; the picker
  draws **every candidate in its own glyphs**, with a Remove action per imported file. Built-ins
  (system, sans, serif, monospace, cursive) sit above them.
- **Sliders that reach zero.** Border thickness, divider thickness, corner roundness and letter
  spacing all treat 0 as "draw nothing", not "fall back to the Material default".
- **Export / Import** — a category ZIP covering the UI knobs, app settings, repositories, custom
  app-detail buttons and imported fonts, written to a settable SAF folder.
- **The 保存復元 automation contract**, so 白い熊 自由作業盤 can back this app up headlessly.

### Export / Import

- Filenames follow the family convention — `shiroikuma-jinsoningen_<yyyy-MM-dd_HH-mm-ss>.zip`, no
  version and no suffix — because every sister app backs up into one directory.
- **Atomic writes**: a `.part` document first, renamed only once the archive is complete and deleted
  on any failure, so a killed export never leaves something indistinguishable from a real backup.
- The panel is the Kōjiki sheet format: one bordered rounded box inset from the screen edges, a
  centred bold title over a dim intro, the backup folder as its own bordered box, a bold **Select
  all** over the checklist between thin dividers.
- The chosen folder is **queried for the newest backup when the panel opens**, and its name and
  timestamp shown; `.part` files are never mistaken for the latest backup.
- **Red until set**: the folder box and the UI page's own summary row both read in the warning
  colour while no backup directory is configured, and in the accent colour once it is.
- **ArcaneChat button bar** — Cancel alone on the left, Import and Export grouped right, all fully
  round pills (black fill, yellow stroke, yellow text).
- Result dialogs carry a yellow border; failures carry the warning colour instead. A **successful**
  export closes the info dialog, the panel beneath it and the UI page; a successful import does the
  same on "Later", or relaunches the app on "Restart now". Failures — "Export failed…", "No
  categories selected." — leave the panel open so they can be corrected.
- Import **merges per key** and skips categories the archive does not carry. Settings are restored
  through upstream's own `SettingsRepository.import`, so its merge semantics (favourites unioned
  rather than replaced) stay upstream's.

### 保存復元 automation contract

- Three token-gated actions on **one exported receiver**: `EXPORT_STATE`, `LIST_CATEGORIES`,
  `CANCEL_EXPORT`. No `android:permission` — the caller cannot hold one, so the token is the gate.
- The receiver does **no work**: it checks the switch and token, answers `LIST_CATEGORIES` inline,
  and hands `EXPORT_STATE` to a `dataSync` **foreground service**. A manifest receiver that overruns
  the broadcast window gets the app ANR'd and killed mid-write.
- `items` absent means **our default set**, not everything. Unknown ids are rejected up front, where
  the error is still cheap to report.
- **Progress with real counts**, never a percentage — `区分 3/5 — …` — carrying the category `id` so
  the caller's panel can move its highlight, with the position (not the finished count) as `current`.
- Exactly **one terminal reply**, guarded by an `AtomicBoolean`, sent as a fresh broadcast with
  `FLAG_INCLUDE_STOPPED_PACKAGES` — never a Binder, which EMUI will not carry reliably.
- `ERROR:no-storage-access` is returned from an explicit `isExternalStorageManager()` check *before*
  touching an absolute `path`, rather than discovered by failing halfway.
- **Cancel** sets a volatile flag the writer checks at each category boundary, deletes the `.part`, and
  replies `ERROR:cancelled`. It sends no reply of its own, and is a silent no-op when nothing is
  running or the `reply_id` is for another run.
- A partial wakelock guards longer exports (EMUI dozes the CPU with the screen off), always released
  in a `finally`. The in-progress guard is a process-local `AtomicBoolean` — never persisted, so a
  crash cannot wedge the app.
- The switch defaults **off**; the 24-byte SecureRandom hex token is minted lazily, compared
  constant-time, and lives in its own preferences file so it can never travel inside a backup ZIP.
- Both rows sit **inside the Export / Import section** — a backup feature lives where backup lives,
  and every sister app looks the same. Tap the token to copy it; Regenerate is on the right.

### UI & theming

- **House black-yellow by default** — black background and surfaces, pure `#FFFF00` text, borders,
  dividers and icons, dimmed yellow for secondary lines, and a distinct warning colour.
- The Compose screens derive their `ColorScheme`, `Typography` and `Shapes` from the knobs.
- The **legacy View screens** are covered three ways, since an Android theme is resource-backed and
  cannot carry runtime values:
  - `Theme.Main.Jinsoningen` is the floor. It inherits `Theme.Main.Amoled`, so upstream's widget
    styles and text appearances still come through; only the colours are ours.
  - A tinting `LayoutInflater.Factory2` on `MainActivity`, plus a per-fragment paint in
    `onFragmentViewCreated`, applies the **current** knob values — toolbars, tabs, cards, buttons,
    switches, text fields, progress bars, dividers, icon tints, and the font family, weight, slant
    and letter spacing.
  - `Context.getColorFromAttr` answers from the knob mapping, redirecting every colour the legacy
    Kotlin resolves; the two `MaterialColors.getColor` call sites route through the same mapping.
- **Every theme choice resolves to the house theme.** `MainActivity` calls `setTheme()` at runtime,
  *after* the manifest theme — so without this the whole View shell kept Droid-ify's green palette.
  Upstream's light/dark/amoled/dynamic resolution is preserved verbatim as `stockThemeRes`.
- **Dialogs get a yellow edge.** A drop-in `AlertDialog` with Material's signature carries it, so a
  call site adopts it by changing one import; adopted by the installer/theme/sort pickers, the
  delete-repository prompt, the custom-button list and editor, and the text-input prompts. The
  legacy `MaterialAlertDialog`s get the same edge once, through `@style/Theme.Alert`.
- **Tight rows.** Row padding defaults to 4 dp, with generous spacing only between top-level groups.

### Icon & branding

- **Black-yellow traced launcher icon** — upstream's droid-head-and-download-arrow redrawn as
  stroke-only line-art, `#FFFF00` on `#000000`, at upstream's own stroke ratios (dome stroke 29 % of
  its radius, arrow 0.76 of the dome, antennae at 45°) so the silhouette still reads as the same app.
  `design/shiroikuma-jinsoningen-icon.svg` is the source; the adaptive foreground, monochrome layer,
  all nine mipmaps, the play-store icon and the metadata icon are generated from it.
- The adaptive foreground **fills the 72×72 safe zone** rather than sitting inside it — an inset icon
  renders visibly smaller than its neighbours in a launcher or file list.
- **De-branded**: the app label, the app-list title, the Settings credits row and its source link,
  the HTTP User-Agent, the settings/repo backup filenames, `BuildConfig.VERSION_NAME` and the Gradle
  project name are all ours. The FoxyDroid credit is kept — third-party attribution, not upstream's
  own branding.
- Kept as **infrastructure, not branding**: the `droidify.app` deep-link host and share links,
  bundled repository addresses, and the IzzyOnDroid endpoints.

### Integrations & behaviour

- **Shizuku prefers 白い熊 雫.** The installer resolves `shiroikuma.shizuku` first, then whichever
  package declares the stock client permission, then `moe.shizuku.privileged.api`. Ours installs
  beside stock Shizuku and therefore cannot define the stock permission (duplicate-permission
  install failure), declaring `af.shizuku.plus.permission.API_V23` instead — which the app now also
  requests, so our Shizuku can grant it.
- **Settings' red battery-optimisation banner removed.** It was alarmist for what is a preference.
  The prompt stays reachable as a quiet **Background access** row in the UI page beside the
  automation switch, which re-reads its state on resume (the system prompt returns no result).
- **A real settings cog** on the main toolbar, replacing the icon-less overflow entry — tap for
  Settings, long-press for the UI page.

### Packaging

- `applicationId` `shiroikuma.jinsoningen`; code namespace `com.looker.droidify` left untouched so
  rebases stay small. App label `白い熊 人造人間`.
- Fork versioning: `versionName = "<upstream>+<NNN>"` and `versionCode = <upstream code> * 10000 + N`,
  both derived from upstream's own literals so a rebase brings the new base in automatically.
  `BUILD_NUMBER` bumps per build and resets to 1 on every upstream sync.
- Release signed from a gitignored `keystore.properties`; the `buildFork` task assembles, copies the
  APK to `~/tmp/` and bumps the counter.
- Upstream tracked by **release tag** (`main` mirrors `v0.7.4`), with all work on `custom`.
- `CLAUDE.md` plus `build-apk` and `upstream-new-version` skills; the latter presents a
  proceed-gated table of upstream's changes before anything is rebased.
