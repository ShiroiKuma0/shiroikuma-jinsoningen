# CLAUDE.md — guide for Claude Code in this repo

**shiroikuma-jinsoningen** — 白い熊's fork of [Droid-ify](https://github.com/Droid-ify/client), a fast,
material-design F-Droid client (Kotlin, Jetpack Compose + View/ViewBinding hybrid, Hilt, Room; no
native code). Renamed to `shiroikuma.jinsoningen` / **白い熊 人造人間** so it installs side-by-side
with upstream.

This repo (`ShiroiKuma0/shiroikuma-jinsoningen`) is a real GitHub fork of `Droid-ify/client`. We track
upstream **release tags** on `main` and layer our customizations on `custom`.

## Sync, commit and release

The global skills “up”, “c” and “p” do this repository’s upstream sync, commit and release, with
its facts in `~/.claude/skills/up/repos/shiroikuma-jinsoningen.md`. `CHANGELOG-shiroikuma.md` is the
exhaustive record of what the fork adds.

## Fork workflow — READ THIS FIRST

### Git remotes & branches

- `origin` → `git@github.com:ShiroiKuma0/shiroikuma-jinsoningen` (push here).
- `upstream` → `https://github.com/Droid-ify/client` (fetch only; its push URL is `DISABLED`).
- `main` — mirrors the latest upstream **release tag**, no fork work. Named `main` to match
  upstream's own branch name (白い熊, 2026-08-04).
- `custom` — all our work, and the GitHub default branch so the repo page lands on the fork.

**Upstream tracking: release TAGS, not the branch tip** (白い熊, 2026-08-04). Droid-ify tags every
release (`v0.7.4`, `v0.7.3`, …) and `main` keeps moving between them — at fork time `main` was
already 90 commits past `v0.7.4`. We base on the newest tag, so the upstream version literal
actually moves when we sync and every base is a state upstream itself called finished. Because the
base version therefore always changes on a sync, the global **`/git-versioning`** skill does **not**
apply here — we use the plain `+NNN` versionName.

### Our customizations (install identity + build)

| What | Value | Where |
| --- | --- | --- |
| applicationId | `shiroikuma.jinsoningen` | `app/build.gradle.kts` → `defaultConfig` |
| namespace (R/BuildConfig pkg) | `com.looker.droidify` (**never rename**) | `app/build.gradle.kts` |
| App label | `白い熊 人造人間` | `application_name` in `app/src/main/res/values/strings.xml` |
| App icon | black-yellow traced line-art (yellow `#FFFF00` on black) | `design/…icon.svg` → `drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `values/ic_launcher_background.xml`, `mipmap-*/`, `ic_launcher-playstore.png` |
| Version tail | `versionName = "<upstream>+NNN"`, `versionCode = FORK_VERSION_CODE` | `app/build.gradle.kts` fork blocks |
| `BuildConfig.VERSION_NAME` | our fork version (`<upstream>+NNN`) — AGP generates it from `defaultConfig.versionName`, so no `buildConfigField` of our own since `v0.7.8` | `app/build.gradle.kts` → `defaultConfig`; read by `di/NetworkModule.kt` |
| Signing | gitignored `keystore.properties` → `~/.android-keystores/shiroikuma-jinsoningen.jks` (alias `jinsoningen`) | `app/build.gradle.kts` |
| House theme | `Theme.Main.Jinsoningen` for every theme choice except Light | `values/jinsoningen_theme.xml`, `datastore/extension/Preferences.kt` |
| Toolbar cog | tap → Settings, long-press → the UI page | `ui/tabsFragment/TabsFragment.kt`, `drawable/ic_settings.xml`, `values/ids.xml` |
| De-branding | our name + our GitHub links everywhere user-visible | `values/strings.xml`, `SettingsScreen.kt`, `NetworkModule.kt` (User-Agent), `settings.gradle.kts` |

### Versioning & APK naming

- The upstream base lives in `app/build.gradle.kts` as upstream's own `versionName = "0.7.8"` and
  `versionCode = 780` literals in `defaultConfig` (a plain literal since `v0.7.8`; before that a
  `val latestVersionName` above `android { }`). Our fork lines sit **immediately after** them and
  multiply/append, so a rebase brings the new base in automatically. **Never hand-edit those two
  literals.** The Settings version row reads the installed package's `versionName` (upstream, `v0.7.8`),
  which is ours too.
- `BUILD_NUMBER` (in `gradle.properties`) is our per-build counter `N`:
  `versionName = "<upstream name>+<N zero-padded to 3>"` (e.g. `0.7.8+002`).
  `FORK_VERSION_CODE` (same file) is the plain `versionCode` of the next build, one higher with
  every build and never computed from anything (`7800002`).
  The `buildFork` task bumps both after every successful build. The counter restarts at `+000` on
  every new upstream base, done by the “up” skill, so `+N` always reads as "our Nth build on this
  upstream base".
- APK: `shiroikuma-jinsoningen_<versionName>.apk`, copied to `~/tmp/`. **No ABI suffix** — the app has
  no native code, so the APK is universal. The versionName contains no `_`, so the
  `shiroikuma-jinsoningen_*.apk` globs in `/adb-push` and `/scp` still resolve.

### Build commands

```bash
# Our build: signed release → ~/tmp + bump BUILD_NUMBER (use this)
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/home/shiroikuma/android-sdk ./gradlew buildFork < /dev/null
# Release APK only (no copy / no bump)
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/home/shiroikuma/android-sdk ./gradlew :app:assembleRelease
# Tests — note the task is testDebugUnitTest; there is no release variant of it
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/home/shiroikuma/android-sdk ./gradlew :app:testDebugUnitTest
```

The `debug` build type is upstream's (`.debug` applicationId suffix) — we build and ship `release`
only. Upstream's third type, `alpha`, was removed in `v0.7.5`; don't be surprised by its absence.

### Toolchain

- Gradle **runs** on JDK 21 (`/usr/lib/jvm/java-21-openjdk-amd64`); the host default `java` is older,
  so always set `JAVA_HOME`. **There is no toolchain declaration any more** — upstream deleted the
  `java { toolchain { 17, JETBRAINS } }` block and the `foojay-resolver` plugin in `v0.7.7`, so the
  build simply compiles on whatever JDK Gradle runs on. `JAVA_HOME` is therefore no longer merely how
  Gradle starts; it is what the code is compiled with. `compileOptions` still targets Java 17.
- Android SDK at `~/android-sdk` via the gitignored `local.properties`; `compileSdk 37.1`
  (`release(37) { minorApiLevel = 1 }`, `v0.7.8`), `minSdk 23`. Gradle wrapper 9.7.1, configuration
  cache **on**.
- Release is minified + resource-shrunk (`isMinifyEnabled` / `isShrinkResources`) — that is upstream's
  setting; leave it. If a Compose/Hilt/Room class disappears at runtime, the fix is a keep rule in
  `app/proguard.pro`, not turning minification off.

## Our subsystems (fork-only code)

| Where | What |
| --- | --- |
| `jinsoningen/JinsoningenUiConfig.kt` | SharedPreferences store for every UI knob, seeded to the house black-yellow; `toJson`/`fromJson`; the recent-colour ring. `resetToDefaults()` deliberately **keeps** the export dir and swatches |
| `jinsoningen/JinsoningenUiState.kt` | observable mirror; writes land in prefs AND Compose state, so edits repaint live. Derives `ColorScheme`/`Shapes`/`Typography`, holds `houseThemeActive`, and fires the change listener the legacy Views need |
| `jinsoningen/JinsoningenFonts.kt` | `.ttf`/`.otf` import into app storage + family/Typeface resolution |
| `jinsoningen/JinsoningenBackup.kt` | the category ZIP. `writeZip(context, categories, out, onProgress, isCancelled)` is the ONE export implementation; atomic `.part`-then-rename on both destinations |
| `jinsoningen/JinsoningenViewTheme.kt` | the house look for the LEGACY View screens — the attr→knob mapping, the tinting inflater, `paintTree`, `refreshTree`, `applyTypography` |
| `jinsoningen/JinsoningenFilterHead.kt` | the app list's search field, filter row, fold-under (`foldUnder`, laid over the top of the lists by `TabsFragment`; the lists keep `inset` as top padding) and `FilterDrag`. All are `JinsoningenThemed`: `paintTree` and `applyTypography` hand them the repaint and do not descend into them |
| `jinsoningen/JinsoningenFilterStyle.kt` | every colour (`ColorRole`) and size (`Measure`, in hundredths) of the filters, tabs and menus. The keys are stored: never rename one. The UI page's “Filters” section lists them all by itself |
| `jinsoningen/JinsoningenFilterModel.kt`, `JinsoningenProductFilter.kt` | what the head shows (groups, chips, pins, stored orders) and what the query narrows by; `TabsFragment` builds the one from the other |
| `jinsoningen/JinsoningenCategories.kt` | icon and kind (colour) of every category; a new upstream category falls back to the plain icon until it is added here |
| `jinsoningen/JinsoningenShareBar.kt`, `JinsoningenTabBar.kt` | the share bar under the search field, and the house tab bar |
| `jinsoningen/JinsoningenListFrame.kt` | the frame around the list of each tab: pull to refresh, and the one place that settles whether a touch belongs to the list or to the pager |
| `jinsoningen/JinsoningenMenu.kt`, `compose/jinsoningen/JinsoningenDropdownMenu.kt` | the pill menu for the Views and for Compose. A new menu uses one of them |
| `jinsoningen/JinsoningenSisterApps.kt` | which installed apps 族 lets through (the contract meta-data); the product query adds the `shiroikuma.` prefix for apps that are not installed |
| `jinsoningen/automation/` | the 保存復元 contract **v2** — `AutomationAuth` (switch default ON, token opt-in, both checks in `refuse()`), `StateExportReceiver` (exported, 3 actions) + `StateExportService` (foreground `dataSync`), and the data door: `AutomationProvider` (exported, `describe`/`export`/`import`/`cancel`) + `AutomationCallers` (exact name, uid, pinned cert) + `AutomationJobs` + `AutomationDataService` (foreground `specialUse`) |
| `compose/jinsoningen/JinsoningenUiScreen.kt` | the 白い熊 人造人間 UI page, in kxkb's grammar |
| `compose/jinsoningen/JinsoningenDialogs.kt` | RGBA colour picker with recent swatches, font picker (each font in its own glyphs), the Export/Import panel, the result dialog |
| `compose/jinsoningen/files/` | the one file dialog of the house (theme skill, “File dialog”), ported from 白い熊 走査 with its `Sk…` names kept, so that a later change there can be compared. `SkFileChoice.kt` is the only way in: `rememberDirectoryChoice`, `rememberJsonSaveChoice`, `rememberFileChoice`; nothing else may open a picker. `SkUi.kt` maps its roles to our knobs and to the Light theme. `SkTagNames.kt` is 書類管理's and is changed there first |
| `compose/jinsoningen/share/` | the one share dialog of the house (theme skill, “Share dialog”), ported like `files/`: `SkShare.kt` from 白い熊 空中線 (links and text), the rest from 白い熊 走査. `SkShare.open(context, intent)` is the only way to share; `SkShareHost` in `MainActivity` draws it. Its arrangement lies with the UI knobs (`share_*`), so it is exported |
| `compose/jinsoningen/SkColorPicker.kt` | the one colour picker, of the UI page and of a share pill |
| `compose/jinsoningen/JinsoningenAlertDialog.kt` | drop-in `AlertDialog` with the house yellow border |
| `ui/jinsoningen/JinsoningenUiFragment.kt` | the `ComposeView` host, mirroring upstream's own `SettingsFragment` |
| `design/` | the icon's source SVG — every raster is generated from it |

### How the theming actually reaches the app

An Android theme is **resource-backed**, so arbitrary runtime knob values can never become theme
attributes. The house look therefore arrives four ways, and all four read
`JinsoningenUiState.houseThemeActive` so **Light stays a real escape hatch**:

1. **`Theme.Main.Jinsoningen`** (`values/jinsoningen_theme.xml`) — the static floor. It inherits
   `Theme.Main.Amoled`, so upstream's widget styles and text appearances still come through; only
   the colours are ours.
2. **`Configuration.getThemeRes`** (`datastore/extension/Preferences.kt`) returns it for every
   choice except Light. Upstream's own resolution is preserved verbatim as `stockThemeRes` and is
   what the light outcomes still use.
3. **The tinting `LayoutInflater.Factory2`** installed by `JinsoningenViewTheme.install(activity)`,
   plus a per-fragment `paintTree` in `MainActivity`'s `FragmentLifecycleCallbacks`.
4. **`Context.getColorFromAttr`** (patched) answers from `JinsoningenViewTheme.attrColor`, which
   redirects every colour the legacy Kotlin resolves.

On a knob change the UI state fires its listener, and `MainActivity` calls
`JinsoningenViewTheme.refreshTree(main_content)`.

## Things that will bite you if you don't know them

- **`MainActivity.setTheme` runs AFTER the manifest theme.** Styling `MainTheme` in
  `base_theme.xml` reaches nothing on the main screen — upstream re-applies its own
  `Theme.Main.*` at runtime from the settings flow. The fork diverts `getThemeRes` instead.
- **Material You is a runtime overlay now, and the house theme must skip it** (`v0.7.8`). Upstream's
  `MainActivity.applyTheme` lays `ThemeOverlay.Material3.DynamicColors.*` over whatever `setTheme`
  applied when dynamic colours are on; the `Theme.Main.Dynamic*` styles are empty aliases. Our
  `applyTheme` returns before the overlay whenever `houseThemeActive` — otherwise the wallpaper's
  accent paints over the black-yellow knobs. Light + dynamic still gets upstream's overlay, so the
  escape hatch is upstream's real Material You.
- **`activity.delegate.createView` returns null for anything AppCompat does not substitute.**
  The tinting inflater therefore sees `TextView`/`Button`/… but never `MaterialToolbar`,
  `TabLayout`, `MaterialCardView` or a plain `ViewGroup`. Those are covered by the per-fragment
  `paintTree`, not by the inflater. Do not "fix" the inflater by creating views yourself — that
  loses AppCompat's substitution.
- **`JinsoningenViewTheme.install()` MUST be called before `super.onCreate`.** A `Factory2` can
  only be set once per `LayoutInflater`, and AppCompat installs its own in there.
- **`applyTypography()` must never touch colour.** That constraint is the only reason it is safe to
  run over adapter-built rows on attach. A blanket repaint there would flatten the deliberate
  distinctions adapters draw (an "installed" chip against a plain row).
- **Adapters that build views in code** (`AppDetailAdapter`, `CustomButtonsAdapter`, the app-list
  header, `ScreenshotsAdapter`, the `TabsFragment` section title) colour themselves in the
  view-holder constructor via `getColorFromAttr` — so their colours are knob-correct **when built**.
  To refresh them, `refreshTree` detaches and re-attaches the adapter; `notifyDataSetChanged()`
  alone re-binds the holders it already has and never re-runs `onCreateViewHolder`.
- **`paintTree`'s `when` is ordered, and two arms are load-bearing.** `ExtendedFloatingActionButton`
  must precede `MaterialButton` (it *is* one), and `FloatingActionButton` — a plain FAB, which
  shares none of that hierarchy — must precede `ImageView`, which matches it and would consume it
  while re-tinting only the icon, leaving Material's stock background. Adding a branch means
  choosing its position, not appending it.
- **The Update-all button is upstream's again; only its *state* is ours** (v0.7.7). The FAB in
  `recycler_view_with_fab.xml` is `update_all`, not `scroll_up`, and carries its label, icon and
  initial visibility in the XML. The tap goes `startUpdateAll()` →
  `(parentFragment as? TabsFragment)?.updateAll()` — `AppListViewModel` no longer holds a
  `syncConnection`. What is still ours on that class is the download/install progress
  (`installStates`, `downloadState`, `downloadConnection`), which has nothing to do with syncing.
- **The fast scrollbar does not follow the knobs.** Upstream's `RecyclerFastScroller` (v0.7.7) reads
  `android:fastScrollThumbDrawable` from the theme, and that drawable resolves `?attr/colorPrimary` /
  `?attr/colorOutline` at inflation. `Theme.Main.Jinsoningen` supplies the house yellow, so it looks
  right — but it is **static**, outside `paintTree` and outside `attrColor`, so a live colour change
  reaches it only on restart. Making it live means painting the drawable, not adding a `paintTree` arm.
- **`JinsoningenUiState` writers are `updateX()`, not `setX()`** — the properties' generated setters
  already own the `setX` JVM signature, and a clash is a compile error.
- **The UI state is a process-wide singleton** (`JinsoningenUi.get`), because the legacy Fragment
  shell and each `ComposeView` must read and write the same live state. Anything registering a
  change listener on it must unregister in `onDestroy` or it leaks the Activity.
- **The adaptive icon fills the 72×72 safe zone**, it does not sit inside it. An inset adaptive icon
  renders visibly smaller than every neighbour in a launcher or file list. The design SVG frames the
  same path data differently (~78 % of the square) for the unmasked rasters.
- **Shizuku: ours declares a different permission.** 白い熊 雫 (`shiroikuma.shizuku`) installs beside
  stock Shizuku, so it cannot define `moe.shizuku.manager.permission.API_V23` (duplicate-permission
  install failure) and declares `af.shizuku.plus.permission.API_V23` instead. Upstream resolved
  Shizuku only by that stock permission and a hardcoded package, so it could never find ours —
  `InstallerPermission.kt` now asks by package first. Our `AndroidManifest.xml` declares the
  **Plus** permission; the stock one is merged in by the Shizuku API library, so the built APK
  carries both — verify with `aapt2 dump permissions <apk> | grep shizuku` rather than by reading
  the manifest, which shows only one.
- **A dialog needs a border here.** On a black ground a borderless dialog has no edge and reads as
  text floating over the page beneath it. Use the drop-in `AlertDialog` from
  `compose/jinsoningen/` — a screen adopts it by changing one import — and `@style/Theme.Alert` for
  the legacy `MaterialAlertDialog`s.
- **A jump of the fast scroller reports `dy = 0` to scroll listeners.** `RecyclerFastScroller.onJump`
  tells the fold-under how far the list went; without it the panel would stay over the rows.
- **`MainActivity` handles folding and turning itself** (`configChanges` in the manifest), so that an
  open dialog stays. A screen that measures by the width must follow `onConfigurationChanged`.
- **The access to all files is asked for in one place**, `SkAccessAtStart` in `MainActivity`, after
  the notification request. A file action never asks: without the access it uses Android's picker.
- **The backup directory has two forms**: `file://` from our own dialog, `content://…/tree/…` from
  Android's picker. Use `JinsoningenBackup.writeToDirectory`, never `writeToTree` directly.
- **A Compose test must empty its content and idle the looper before it ends** (`FileDialogTest`):
  otherwise Compose's main dispatcher stays stuck and the next test of the class never updates.
- **A test that opens `MainActivity` must destroy it.** One left open is laid out again during the
  next test and fails there with “The component was not created”.
- **Each test class runs in its own process** (`forkEvery = 1`). Upstream's `RepositoryUpdater`,
  started by any test that uses the real application, outlives it and deletes rows from the
  database of the next test: tests then failed now and then with a product missing.
- **`testReleaseUnitTest` does not exist**; the unit-test task is `:app:testDebugUnitTest`.
- **The fork runs no CI, and that takes two layers** (白い熊, 2026-08-04). Upstream's five workflows
  are deleted from `custom`, *and* all five are `disabled_manually` on GitHub. Neither layer alone
  is enough: `main` still mirrors the upstream tag with its workflows intact and is pushed on every
  sync, so only the server-side disable keeps `Unit tests` quiet there. They were removed because
  the release build and both release notifiers fired on every tag we push and failed instantly —
  the fork holds none of upstream's secrets (`KEY_BASE64`, `MASTODON_TOKEN`, `TELEGRAM_BOT_TOKEN`),
  so each release sent three failure mails. We build and sign locally with `buildFork`.
  **A rebase will conflict here**: when upstream edits one of those files `/up`
  reports `deleted by us / modified by them` — resolve with `git rm <file>`, never by restoring it.
  Re-enabling one takes both the `.yml` back and `gh workflow enable "<name>"`.

## Export / Import and the 保存復元 contract

- Filenames follow the **mandatory family convention** —
  `shiroikuma-jinsoningen_<yyyy-MM-dd_HH-mm-ss>.zip`, no version and no suffix — because every
  sister app backs up into one directory. `.part` files are never treated as the latest backup.
- Categories: `ui`, `settings`, `repositories`, `custom_buttons`, `fonts` — all on by default.
  Settings restore goes through upstream's own `SettingsRepository.import`, so its merge semantics
  stay upstream's; repositories serialise through upstream's Jackson helpers with ids stripped.
- The panel is the **Kōjiki sheet format** with the **ArcaneChat button bar**; the directory box and
  the UI page's summary row are **red until a directory is set**.
- On success the result dialog closes the whole chain (dialog → panel → UI page); failures leave
  the panel open. Import offers "Restart now" / "Later".
- The contract itself is `~/git/shiroikuma-jiyusagyoban/sister-app-contract-backup-automation-hand-off.md`.
  Re-read it before touching `jinsoningen/automation/` — every constraint there is hard-won
  (the receiver must not run the export, the reply must be a fresh broadcast, `items` absent means
  our default set, `current` is the position not the finished count, cancel must delete the `.part`).
- **v2 (2026-09-04) added the data door and made the token opt-in.** `import` exists ONLY on the
  provider and never gets a broadcast action — the receiver is exported with no permission, so an
  import there would let any app on the phone wipe this one. The caller check is exact name + uid +
  pinned certificate, **never a prefix**; the payload is a caller-supplied `ParcelFileDescriptor`,
  `dup()`ed before it leaves `call()` and closed in a `finally`. A token sent to us while
  `automation_require_token` is off is **ignored, never an error**.

## Architecture (upstream Droid-ify)

Single `:app` module, `com.looker.droidify` namespace, Hilt DI throughout. The UI is **mid-migration**:
newer screens are Compose (`compose/`), older ones are Fragments + ViewBinding (`ui/`). Both are live —
when de-branding or theming, check both trees.

**`MainActivity` (Fragments) is the launcher activity.** `MainComposeActivity` exists but is **not in
the manifest** — it is upstream's work-in-progress migration and is unreachable. `SettingsFragment`
is a `ComposeView` hosting the Compose `SettingsScreen`, so that screen *is* live; `AppListScreen`
is not.

| Area | Where |
| --- | --- |
| Compose screens (settings, repo detail, app detail, app list) | `app/src/main/kotlin/com/looker/droidify/compose/` |
| Legacy Fragment/ViewBinding UI — the live shell | `app/src/main/kotlin/com/looker/droidify/ui/` |
| Repository sync + index parsing (V1/V2) | `sync/`, `index/` |
| Room DB + legacy SQLite | `data/local/`, `database/` |
| Installers (session, root, Shizuku, legacy) | `installer/` |
| Networking (OkHttp, User-Agent) | `network/`, `di/NetworkModule.kt` |
| Settings storage (DataStore proto) | `datastore/` |
| Deep links | `utility/common/Deeplinks.kt` |

**`droidify.app` is functional infrastructure, not branding** (白い熊, 2026-08-04). It is both the
incoming deep-link host and the base of the shareable app links the app builds
(`https://droidify.app/app/?id=…`). We own no replacement domain, so it stays — same call
shiroikuma-mise made for Aurora's dispenser URL. Nothing user-visible reads "Droid-ify" because of it.
The bundled F-Droid repository addresses, IzzyOnDroid endpoints and the `com.looker.droidify` package
name are likewise working parts, not name badges. The **FoxyDroid credit** in Settings stays too —
third-party attribution, not upstream's own branding.

## Hard rules

- **Build proactively** after any coherent code change — never ask "shall I build?" — and deliver via
  the global `/after-build` skill. Delivery goes to exactly ONE target.
- **Never rename the `com.looker.droidify` namespace.** Only `applicationId` differs; renaming would
  make every rebase a mass-conflict.
- `keystore.properties`, `*.jks` and `local.properties` are gitignored — never commit them.
- **Never run `adb` inside the sandbox** — always `dangerouslyDisableSandbox: true`, or `adb devices`
  reports no device. Disconnect wireless adb at the end of every delivery batch.
- **Never delete an APK from the phone.** Push the new one and leave every earlier one in
  `/sdcard/tmp/`.
- Distinguish **branding** from **infrastructure** when de-branding: the app name, the source-code
  link, the HTTP User-Agent and any "about this app" text are ours; repository addresses, the
  `droidify.app` deep-link host, index endpoints and installer integrations are Droid-ify's working
  parts and stay.
- **Nothing alarmist.** Upstream's red battery-optimisation banner was removed (白い熊, 2026-08-04);
  the prompt lives on as a quiet **Background access** row in the UI page. Reserve `warnColor` for
  things that genuinely warrant it — an unset backup directory, a failed export.

## Releases so far

Tags carry no leading `v` and the counter is zero-padded. The `+NNN` counter restarts at `+000` on
every new upstream base, so the base changes down this table.

| Tag | Base | What it added |
| --- | --- | --- |
| `0.7.4+008` | `v0.7.4` | first published build — the UI page, Export/Import, the automation contract, the legacy-View theming, the icon, de-branding, dialog borders, the Shizuku preference |
| `0.7.4+009` | `v0.7.4` | the Light theme as a real escape hatch |
| `0.7.4+010` | `v0.7.4` | imported fonts reach code-built adapter views; knob changes refresh live legacy screens |
| `0.7.4+011` | `v0.7.4` | "Update all" answers the tap, and every list row shows its own download/install progress |
| `0.7.5+001` | `v0.7.5` | sync release, no fork feature change — upstream's Ktor→OkHttp migration (our User-Agent re-landed in the new interceptor), installer reliability, status codes in sync-failure notifications, the Compose icons library dropped (our bordered dialogs kept) |
| `0.7.6+001` | `v0.7.6` | upstream's QR-code repository scanner and repo icons, plus two fork fixes on top: upstream's scan-success path was a no-op, and its new plain FAB needed a `paintTree` branch to take the house look |
| `0.7.6+005` | `v0.7.6` | the 保存復元 automation contract v2 — the data door (`AutomationProvider` import), the switch on by default and the token opt-in |
| `0.7.6+008` | `v0.7.6` | every foreground-service start guarded, and a refused one answered instead of crashing the process |
| `0.7.7+001` | `v0.7.7` | sync release, no fork feature change — upstream's scrollbar replacing the scroll-up FAB, the home-screen memory leak, `{{source_code}}` for custom buttons, the RTL screenshot fix; our "Update all" work ported onto upstream's rewritten routing (the tap now goes through `TabsFragment`) |
| `0.7.8+001` | `v0.7.8` | sync release, no fork feature change — upstream's Material You rewrite (a runtime overlay the house theme now skips), repository import that restores enabled/auth state, the QR-scan fix landing upstream's way, the root installer keeping its APK, numbered plurals, compileSdk 37.1 / Kotlin 2.4.20; our `VERSION_NAME` block retired in favour of AGP's generated constant |
| `0.7.8+004` | `v0.7.8` | the search field always visible with found / total, 族 (sister apps only) on all three tabs, the house filter row with tokens, “✕ All” and the fold button; the plain `FORK_VERSION_CODE`; the fork's first unit tests |
| `0.7.9+002` | `v0.7.9` | upstream’s installer rework and fixes; the full filter look (share bar, tokens and pins, the fold-under in two sizes, dragging), the house tab bar above the search field, the pill menus, the “Filters” section on the UI page, and that page in Japanese |
| `0.7.9+005` | `v0.7.9` | the house file dialog and share dialog (with the editor of its pills), the access to all files asked for at the start, dialogs that stay open while folding, pull to refresh, and tabs that change only for a clearly sideways finger |

## Commit convention — no Claude attribution

Do **not** add any `Co-Authored-By: Claude …` trailer, nor a "🤖 Generated with Claude Code" /
Anthropic-attribution line, to commit messages or PR bodies in this repo. End the message at the
last line of the body. This overrides the harness default. (Global rule: `~/.claude/CLAUDE.md`.)
