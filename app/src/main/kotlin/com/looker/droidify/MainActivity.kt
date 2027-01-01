package com.looker.droidify

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.WindowCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import com.google.android.material.R as MaterialR
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import com.looker.droidify.compose.jinsoningen.files.SkAccessAtStart
import com.looker.droidify.compose.jinsoningen.files.startedByHand
import com.looker.droidify.compose.jinsoningen.share.SkShareHost
import com.looker.droidify.compose.theme.DroidifyTheme
import com.looker.droidify.database.CursorOwner
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.extension.getThemeRes
import com.looker.droidify.datastore.extension.isAmoledTheme
import com.looker.droidify.datastore.extension.isDarkTheme
import com.looker.droidify.datastore.extension.isLightTheme
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.datastore.get
import com.looker.droidify.ui.appDetail.AppDetailFragment
import com.looker.droidify.ui.favourites.FavouritesFragment
import com.looker.droidify.ui.repository.EditRepositoryFragment
import com.looker.droidify.ui.repository.RepositoriesFragment
import com.looker.droidify.ui.repository.RepositoryFragment
import com.looker.droidify.jinsoningen.JinsoningenUi
import com.looker.droidify.jinsoningen.JinsoningenViewTheme
import com.looker.droidify.ui.jinsoningen.JinsoningenUiFragment
import com.looker.droidify.ui.settings.SettingsFragment
import com.looker.droidify.ui.tabsFragment.TabsFragment
import com.looker.droidify.utility.common.DeeplinkType
import com.looker.droidify.utility.common.SdkCheck
import com.looker.droidify.utility.common.deeplinkType
import com.looker.droidify.utility.common.extension.homeAsUp
import com.looker.droidify.utility.common.extension.inputManager
import com.looker.droidify.utility.common.requestNotificationPermission
import com.looker.droidify.utility.getParcelableArrayListCompat
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.parcelize.Parcelize

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    companion object {
        private const val STATE_FRAGMENT_STACK = "fragmentStack"
        const val ACTION_UPDATES = "${BuildConfig.APPLICATION_ID}.intent.action.UPDATES"

        /** shiroikuma fork: whether this process has shown the main screen already. */
        private var shown = false
    }

    /** shiroikuma fork: one question at a time — the access to all files after the notifications. */
    private var notificationsSettled by mutableStateOf(false)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            notificationsSettled = true
        }

    @Parcelize
    private class FragmentStackItem(
        val className: String,
        val arguments: Bundle?,
        val savedState: Fragment.SavedState?,
    ) : Parcelable

    lateinit var cursorOwner: CursorOwner
        private set

    private var onBackPressedCallback: OnBackPressedCallback? = null

    private val fragmentStack = mutableListOf<FragmentStackItem>()

    private val currentFragment: Fragment?
        get() {
            supportFragmentManager.executePendingTransactions()
            return supportFragmentManager.findFragmentById(R.id.main_content)
        }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface CustomUserRepositoryInjector {
        fun settingsRepository(): SettingsRepository
    }

    private fun collectChange() {
        val hiltEntryPoint =
            EntryPointAccessors.fromApplication(this, CustomUserRepositoryInjector::class.java)
        val newSettings = hiltEntryPoint.settingsRepository().get { theme to dynamicTheme }
        runBlocking {
            val (theme, dynamicTheme) = newSettings.first()
            applyTheme(theme, dynamicTheme)
        }
        lifecycleScope.launch {
            newSettings.drop(1).collect { (theme, dynamicTheme) ->
                applyTheme(theme, dynamicTheme)
                recreate()
            }
        }
    }

    /**
     * shiroikuma fork: refreshes the on-screen legacy hierarchy after any knob write. Posted to
     * the view, so a slider being dragged coalesces onto the next frame rather than rebuilding a
     * list on every pixel of travel.
     */
    private val uiChangeListener: () -> Unit = {
        findViewById<View>(R.id.main_content)?.let { root ->
            root.removeCallbacks(refreshRunnable)
            root.post(refreshRunnable)
        }
    }

    private val refreshRunnable = Runnable {
        findViewById<View>(R.id.main_content)?.let(JinsoningenViewTheme::refreshTree)
    }

    /**
     * shiroikuma fork: applying the theme also publishes **which** look is in force, so the parts
     * of the house styling that live outside the theme — the Compose theme, the View tinter and
     * the patched attribute lookup — stand down when 白い熊 has picked Light. Without this the
     * picker would set a light style and the tinter would immediately paint it black again.
     *
     * Upstream's Material You overlay (v0.7.8) is applied only on top of its own light style. Under
     * the house theme it would lay the wallpaper's accent over the black-yellow knobs, so it is
     * skipped there; the dark and AMOLED branches below are upstream's verbatim and only the light
     * one is reachable.
     */
    private fun applyTheme(theme: Theme, dynamicTheme: Boolean) {
        val configuration = resources.configuration
        val houseTheme = !configuration.isLightTheme(theme)
        JinsoningenUi.get(this).updateHouseThemeActive(houseTheme)
        setTheme(configuration.getThemeRes(theme, dynamicTheme))
        if (houseTheme || !SdkCheck.isSnowCake || !dynamicTheme) return
        val overlay = if (configuration.isDarkTheme(theme)) {
            MaterialR.style.ThemeOverlay_Material3_DynamicColors_Dark
        } else {
            MaterialR.style.ThemeOverlay_Material3_DynamicColors_Light
        }
        this.theme.applyStyle(overlay, true)
        if (configuration.isAmoledTheme(theme)) {
            this.theme.applyStyle(R.style.ThemeOverlay_Main_Amoled, true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        collectChange()
        // shiroikuma fork: the tinting inflater MUST go on before super.onCreate — a Factory2 can
        // only be set once per LayoutInflater, and AppCompat installs its own in there. From this
        // point every view inflated in this Activity, RecyclerView rows and dialogs included,
        // comes out already wearing the 白い熊 人造人間 knobs.
        JinsoningenViewTheme.install(this)
        super.onCreate(savedInstanceState)
        JinsoningenViewTheme.applyWindow(this)
        val rootView = FrameLayout(this).apply { id = R.id.main_content }
        addContentView(
            rootView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        var asksForNotifications = false
        requestNotificationPermission(
            request = {
                asksForNotifications = true
                notificationPermission.launch(it)
            },
        )
        if (!asksForNotifications) notificationsSettled = true
        addHouseDialogs(
            startedByHand = startedByHand(
                anew = savedInstanceState != null,
                firstInProcess = !shown,
                action = intent?.action,
            ),
        )
        shown = true

        supportFragmentManager.addFragmentOnAttachListener { _, _ ->
            hideKeyboard()
        }

        // shiroikuma fork: apply the live knobs over every legacy screen once its hierarchy
        // exists. The tinting inflater only sees views AppCompat substitutes (TextView, Button,
        // …) — Material widgets and plain ViewGroups are created by the default inflater and come
        // back null from delegate.createView, so they never reach it. Those still come out
        // black-yellow from Theme.Main.Jinsoningen; this pass is what puts the *current* knob
        // values on them.
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentViewCreated(
                    fm: FragmentManager,
                    f: Fragment,
                    v: View,
                    savedInstanceState: Bundle?,
                ) {
                    JinsoningenViewTheme.paintTree(v)
                }
            },
            true,
        )

        // shiroikuma fork: a knob change has to reach the legacy screens too. They cannot observe
        // Compose state, so the UI state fires a plain listener and the visible hierarchy is
        // refreshed from here — repainted, and its RecyclerViews rebuilt so the adapters that
        // build their views in code resolve the new colours in their own constructors.
        JinsoningenUi.get(this).addChangeListener(uiChangeListener)

        if (savedInstanceState == null) {
            cursorOwner = CursorOwner()
            supportFragmentManager.commit {
                add(cursorOwner, CursorOwner::class.java.name)
            }
        } else {
            cursorOwner =
                supportFragmentManager.findFragmentByTag(CursorOwner::class.java.name) as CursorOwner
        }

        savedInstanceState?.getParcelableArrayListCompat<FragmentStackItem>(STATE_FRAGMENT_STACK)
            ?.let { fragmentStack += it }
        if (savedInstanceState == null) {
            replaceFragment(TabsFragment(), null)
            if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0) {
                handleIntent(intent)
            }
        }

        @Suppress("DEPRECATION")
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) {
            window.statusBarColor = resources.getColor(android.R.color.transparent, theme)
            window.navigationBarColor = resources.getColor(android.R.color.transparent, theme)
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }

        backHandler()
    }

    /**
     * shiroikuma fork: the dialogs that belong to no one screen — the share dialog, and the request
     * for the access to all files. The view itself is empty and takes no touch.
     */
    private fun addHouseDialogs(startedByHand: Boolean) {
        val host = ComposeView(this).apply {
            setContent {
                DroidifyTheme {
                    SkShareHost()
                    if (startedByHand && notificationsSettled) SkAccessAtStart()
                }
            }
        }
        addContentView(host, ViewGroup.LayoutParams(0, 0))
    }

    /**
     * shiroikuma fork: folding, unfolding and turning make no new Activity (see the manifest), so
     * that an open dialog stays with everything entered. What the lists measured by the old width
     * is measured again.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        uiChangeListener()
    }

    override fun onDestroy() {
        super.onDestroy()
        // shiroikuma fork: the UI state is a process-wide singleton, so an Activity that leaves
        // without unregistering leaks itself through the listener set.
        JinsoningenUi.get(this).removeChangeListener(uiChangeListener)
        findViewById<View>(R.id.main_content)?.removeCallbacks(refreshRunnable)
        onBackPressedCallback = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(STATE_FRAGMENT_STACK, ArrayList(fragmentStack))
    }

    private fun backHandler() {
        if (onBackPressedCallback == null) {
            onBackPressedCallback = object : OnBackPressedCallback(enabled = false) {
                override fun handleOnBackPressed() {
                    hideKeyboard()
                    popFragment()
                }
            }
            onBackPressedDispatcher.addCallback(
                this,
                onBackPressedCallback!!,
            )
        }
        onBackPressedCallback?.isEnabled = fragmentStack.isNotEmpty()
    }

    private fun replaceFragment(fragment: Fragment, open: Boolean?) {
        if (open != null) {
            currentFragment?.view?.translationZ =
                (if (open) Int.MIN_VALUE else Int.MAX_VALUE).toFloat()
        }
        supportFragmentManager.commit {
            if (open != null) {
                setCustomAnimations(
                    if (open) R.animator.slide_in else 0,
                    if (open) R.animator.slide_in_keep else R.animator.slide_out,
                )
            }
            setReorderingAllowed(true)
            replace(R.id.main_content, fragment)
        }
    }

    private fun pushFragment(fragment: Fragment) {
        currentFragment?.let {
            fragmentStack.add(
                FragmentStackItem(
                    it::class.java.name,
                    it.arguments,
                    supportFragmentManager.saveFragmentInstanceState(it),
                ),
            )
        }
        replaceFragment(fragment, true)
        backHandler()
    }

    private fun popFragment(): Boolean {
        return fragmentStack.isNotEmpty() && run {
            val stackItem = fragmentStack.removeAt(fragmentStack.size - 1)
            val fragment = Class.forName(stackItem.className).newInstance() as Fragment
            stackItem.arguments?.let(fragment::setArguments)
            stackItem.savedState?.let(fragment::setInitialSavedState)
            replaceFragment(fragment, false)
            backHandler()
            true
        }
    }

    private fun hideKeyboard() {
        inputManager?.hideSoftInputFromWindow((currentFocus ?: window.decorView).windowToken, 0)
    }

    internal fun onToolbarCreated(toolbar: Toolbar) {
        if (fragmentStack.isNotEmpty()) {
            toolbar.navigationIcon = toolbar.context.homeAsUp
            toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_UPDATES -> {
                navigateToTabsFragment()
                val tabsFragment = currentFragment as TabsFragment
                tabsFragment.selectUpdates()
                backHandler()
            }

            Intent.ACTION_VIEW -> {
                when (val deeplink = intent.deeplinkType()) {
                    is DeeplinkType.AppDetail -> {
                        val fragment = currentFragment
                        if (fragment !is AppDetailFragment) {
                            navigateProduct(deeplink.packageName, deeplink.repoAddress)
                        }
                    }

                    is DeeplinkType.AppSearch -> {
                        doSearchInTabsFragment(deeplink.query)
                    }

                    is DeeplinkType.AddRepository -> {
                        navigateAddRepository(repoAddress = deeplink.address)
                    }

                    null -> {}
                }
            }

            Intent.ACTION_SHOW_APP_INFO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val packageName = intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)

                    if (packageName != null && currentFragment !is AppDetailFragment) {
                        navigateProduct(packageName)
                    }
                }
            }
        }
    }

    private fun navigateToTabsFragment() {
        if (currentFragment !is TabsFragment) {
            fragmentStack.clear()
            replaceFragment(TabsFragment(), true)
        }
    }

    fun doSearchInTabsFragment(query: String) {
        navigateToTabsFragment()
        val tabsFragment = currentFragment as TabsFragment
        tabsFragment.activateSearch(query)
    }

    fun navigateFavourites() = pushFragment(FavouritesFragment())
    fun navigateProduct(packageName: String, repoAddress: String? = null) =
        pushFragment(AppDetailFragment(packageName, repoAddress))

    fun navigateRepositories() = pushFragment(RepositoriesFragment())
    fun navigatePreferences() = pushFragment(SettingsFragment.newInstance())

    /** shiroikuma fork: the 白い熊 人造人間 UI page — from Settings, or a long-press on the cog. */
    fun navigateJinsoningenUi() = pushFragment(JinsoningenUiFragment.newInstance())
    fun navigateAddRepository(repoAddress: String? = null) =
        pushFragment(EditRepositoryFragment(null, repoAddress))

    fun navigateRepository(repositoryId: Long) =
        pushFragment(RepositoryFragment(repositoryId))

    fun navigateEditRepository(repositoryId: Long) =
        pushFragment(EditRepositoryFragment(repositoryId, null))
}
