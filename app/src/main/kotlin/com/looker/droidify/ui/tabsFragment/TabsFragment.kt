package com.looker.droidify.ui.tabsFragment

import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.DrawableRes
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.looker.droidify.R
import com.looker.droidify.database.Database
import com.looker.droidify.databinding.TabsToolbarBinding
import com.looker.droidify.datastore.extension.sortOrderName
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.datastore.model.supportedSortOrders
import com.looker.droidify.jinsoningen.ColorRole
import com.looker.droidify.jinsoningen.FilterChip
import com.looker.droidify.jinsoningen.FilterGroup
import com.looker.droidify.jinsoningen.FilterLook
import com.looker.droidify.jinsoningen.FilterModel
import com.looker.droidify.jinsoningen.JinsoningenCategories
import com.looker.droidify.jinsoningen.JinsoningenMenu
import com.looker.droidify.jinsoningen.JinsoningenTabBar
import com.looker.droidify.jinsoningen.ProductFilter
import com.looker.droidify.jinsoningen.ProductState
import com.looker.droidify.service.Connection
import com.looker.droidify.service.SyncService
import com.looker.droidify.ui.ScreenFragment
import com.looker.droidify.ui.appList.AppListFragment
import com.looker.droidify.utility.common.device.Huawei
import com.looker.droidify.utility.common.sdkAbove
import com.looker.droidify.utility.extension.mainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import com.looker.droidify.R.string as stringRes

@AndroidEntryPoint
class TabsFragment : ScreenFragment() {

    enum class BackAction {
        ProductAll,
        ClearSearch,
        None,
    }

    private var _tabsBinding: TabsToolbarBinding? = null
    private val tabsBinding get() = _tabsBinding!!

    private val viewModel: TabsViewModel by viewModels()

    companion object {
        private const val STATE_SEARCH_QUERY = "searchQuery"
    }

    // shiroikuma fork: what the filter head shows, kept to redraw it.
    private var currentSortOrder: SortOrder = SortOrder.UPDATED
    private val foundCounts = mutableMapOf<AppListFragment.Source, Int>()

    private val currentSource: AppListFragment.Source
        get() = AppListFragment.Source.entries[viewPager?.currentItem ?: 0]

    private var syncRepositoriesMenuItem: MenuItem? = null
    private var viewPager: ViewPager2? = null
    private var onBackPressedCallback: OnBackPressedCallback? = null

    /** Read by the pages as they are created — see [AppListFragment.onViewCreated]. */
    internal var searchQuery = ""
        private set
    internal val foldUnderInset: Int get() = _tabsBinding?.filterHead?.foldUnder?.inset ?: 0
    internal fun filterFor(source: AppListFragment.Source): ProductFilter =
        viewModel.filter.value.on(source)

    private var pendingSearchQuery: String? = null

    private val syncConnection = Connection(
        serviceClass = SyncService::class.java,
        onBind = { _, _ ->
            viewPager?.let {
                val source = AppListFragment.Source.entries[it.currentItem]
                updateUpdateNotificationBlocker(source)
            }
        },
    )

    private var needSelectUpdates = false

    private val productFragments: Sequence<AppListFragment>
        get() = if (host == null) {
            emptySequence()
        } else {
            childFragmentManager.fragments.asSequence().mapNotNull { it as? AppListFragment }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _tabsBinding = TabsToolbarBinding.inflate(layoutInflater)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        syncConnection.bind(requireContext())

        mainActivity.onToolbarCreated(toolbar)
        toolbar.title = getString(stringRes.application_name)

        toolbar.menu.apply {
            if (!Huawei.isHuaweiEmui) {
                sdkAbove(Build.VERSION_CODES.P) {
                    setGroupDividerEnabled(true)
                }
            }

            syncRepositoriesMenuItem = add(0, R.id.toolbar_sync, 0, stringRes.sync_repositories)
                .setIcon(toolbarIcon(R.drawable.ic_sync, ColorRole.MENU_SYNC))
                .setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_ALWAYS)
                .setOnMenuItemClickListener {
                    syncRepositories()
                    true
                }

            // shiroikuma fork: Settings is a real toolbar cog rather than an overflow entry, so
            // it can carry a long-press. Tap = Settings; long-press = straight to the
            // 白い熊 人造人間 UI page (wired below, once the toolbar has inflated its views).
            add(1, R.id.toolbar_settings, 0, stringRes.settings)
                .setIcon(toolbarIcon(R.drawable.ic_settings, ColorRole.MENU_VIEW))
                .setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_ALWAYS)
                .setOnMenuItemClickListener {
                    view.post { mainActivity.navigatePreferences() }
                    true
                }
        }

        toolbar.post {
            toolbar.findViewById<View>(R.id.toolbar_sync)?.setOnLongClickListener { view ->
                Toast.makeText(view.context, stringRes.sync_repositories, Toast.LENGTH_SHORT).show()
                Database.RepositoryAdapter.getAll().forEach {
                    if (it.lastModified.isNotEmpty() || it.entityTag.isNotEmpty()) {
                        Database.RepositoryAdapter.put(it.copy(lastModified = "", entityTag = ""))
                    }
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.resetPrivacyFetchTimestamps()
                    syncConnection.binder?.sync(SyncService.SyncRequest.FORCE)
                }
                true
            }
            // shiroikuma fork: long-pressing the cog skips Settings and opens the
            // 白い熊 人造人間 UI page directly.
            toolbar.findViewById<View>(R.id.toolbar_settings)?.setOnLongClickListener {
                view.post { mainActivity.navigateJinsoningenUi() }
                true
            }
        }

        searchQuery = savedInstanceState?.getString(STATE_SEARCH_QUERY).orEmpty()
        setSearchQuery(searchQuery)

        fragmentBinding.toolbarExtra.addView(tabsBinding.root)
        val head = tabsBinding.filterHead
        head.searchField.query = searchQuery
        head.searchField.onQueryChange = { query ->
            if (query != searchQuery) setSearchQuery(query)
        }
        head.searchField.onMore = ::showMenu
        head.onSisters = { on -> viewModel.updateFilter { it.copy(sistersOnly = on) } }
        head.onChoose = ::choose
        head.onClearAll = {
            viewModel.updateFilter { ProductFilter() }
            viewModel.setSortOrder(SortOrder.UPDATED)
        }
        head.onOpenUiPage = { view.post { mainActivity.navigateJinsoningenUi() } }

        val content = fragmentBinding.fragmentContent

        viewPager = ViewPager2(content.context).apply {
            id = R.id.fragment_pager
            adapter = object : FragmentStateAdapter(this@TabsFragment) {
                override fun getItemCount(): Int = AppListFragment.Source.entries.size
                override fun createFragment(position: Int): Fragment = AppListFragment(
                    source = AppListFragment.Source.entries[position],
                ).also { it.setSearchQuery(searchQuery) }
            }
            content.addView(this)
            registerOnPageChangeCallback(pageChangeCallback)
            offscreenPageLimit = 1
        }

        tabsBinding.tabs.tabs = AppListFragment.Source.entries.map { source ->
            JinsoningenTabBar.Tab(getString(source.titleResId), source.tabIcon, source.tabColor)
        }
        tabsBinding.tabs.onSelect = { viewPager?.currentItem = it }

        // The fold-under lies over the top of the lists, which keep room for it and take it along.
        content.addView(
            head.foldUnder,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ),
        )
        head.foldUnder.onInset = { inset -> productFragments.forEach { it.setTopInset(inset) } }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                launch {
                    viewModel.sections.collect { updateHead() }
                }
                launch {
                    viewModel.sortOrder.collect {
                        currentSortOrder = it
                        updateHead()
                    }
                }
                launch {
                    viewModel.filter.collect {
                        updateHead()
                        productFragments.forEach { page -> page.setFilter(filterFor(page.source)) }
                    }
                }
                launch {
                    viewModel.stateCounts.collect { updateHead() }
                }
                launch {
                    viewModel.totals.collect { updateCounts() }
                }
                launch {
                    viewModel.allowHomeScreenSwiping.collect {
                        viewPager?.isUserInputEnabled = it
                    }
                }
                launch {
                    viewModel.backAction.collect {
                        onBackPressedCallback?.isEnabled = it != BackAction.None
                    }
                }
                launch {
                    SyncService.syncState.collect {
                        when (it) {
                            is SyncService.State.Connecting -> {
                                tabsBinding.syncState.isVisible = true
                                tabsBinding.syncState.isIndeterminate = true
                            }

                            SyncService.State.Finish -> {
                                tabsBinding.syncState.isGone = true
                            }

                            is SyncService.State.Syncing -> {
                                tabsBinding.syncState.isVisible = true
                                tabsBinding.syncState.setProgressCompat(it.progress, true)
                            }
                        }
                    }
                }
            }
        }

        onBackPressedCallback = object : OnBackPressedCallback(enabled = false) {
            override fun handleOnBackPressed() {
                performOnBackPressed()
            }
        }
        onBackPressedCallback?.let {
            mainActivity.onBackPressedDispatcher.addCallback(
                viewLifecycleOwner,
                it,
            )
        }
    }

    override fun onResume() {
        super.onResume()

        val psq = pendingSearchQuery
        if (psq != null) {
            activateSearch(psq)
            pendingSearchQuery = null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        syncRepositoriesMenuItem = null
        viewPager = null

        syncConnection.unbind(requireContext())

        _tabsBinding = null
        onBackPressedCallback = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString(STATE_SEARCH_QUERY, searchQuery)
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)

        if (needSelectUpdates) {
            // don't clear the flag here - let selectUpdatesInternal / pageChangeCallback manage it
            selectUpdatesInternal(false)
        }
    }

    private fun performOnBackPressed() {
        when (viewModel.backAction.value) {
            BackAction.ProductAll -> {
                viewModel.updateFilter { ProductFilter(sistersOnly = it.sistersOnly) }
            }

            BackAction.ClearSearch -> {
                _tabsBinding?.filterHead?.searchField?.query = ""
            }

            BackAction.None -> {
                // should never be called
            }
        }
    }

    internal fun selectUpdates() = selectUpdatesInternal(true)

    /** The sync button, and a list pulled down. */
    internal fun syncRepositories() {
        syncConnection.binder?.sync(SyncService.SyncRequest.MANUAL)
    }

    internal fun updateAll() {
        lifecycleScope.launch { syncConnection.binder?.updateAllApps() }
    }

    private fun updateUpdateNotificationBlocker(activeSource: AppListFragment.Source) {
        val blockerFragment = if (activeSource == AppListFragment.Source.UPDATES) {
            productFragments.find { it.source == activeSource }
        } else {
            null
        }
        syncConnection.binder?.setUpdateNotificationBlocker(blockerFragment)
    }

    private fun selectUpdatesInternal(allowSmooth: Boolean) {
        if (view != null) {
            val viewPager = viewPager
            viewPager?.setCurrentItem(
                AppListFragment.Source.UPDATES.ordinal,
                allowSmooth && viewPager.isLaidOut,
            )
        } else {
            needSelectUpdates = true
        }
    }

    private fun toolbarIcon(@DrawableRes icon: Int, color: ColorRole) =
        FilterLook(toolbar.context).run { icon(icon, color(color)) }

    /** shiroikuma fork: the ⋮ of the search field. */
    private fun showMenu(anchor: View) {
        val items = listOf(
            JinsoningenMenu.Item(
                label = getString(stringRes.favourites),
                icon = R.drawable.ic_fl_favorite,
                color = ColorRole.MENU_VIEW,
                opens = true,
                onClick = { view?.post { mainActivity.navigateFavourites() } },
            ),
            JinsoningenMenu.Item(
                label = getString(stringRes.repositories),
                icon = R.drawable.ic_fl_dns,
                color = ColorRole.MENU_VIEW,
                opens = true,
                onClick = { view?.post { mainActivity.navigateRepositories() } },
            ),
        )
        JinsoningenMenu(anchor.context, items).show(anchor)
    }

    private fun choose(group: String, chip: String?) {
        when (group) {
            FilterGroup.STATE -> viewModel.updateFilter { filter ->
                filter.copy(state = ProductState.entries.firstOrNull { it.chipId == chip })
            }

            GROUP_CATEGORY -> viewModel.updateFilter { it.copy(category = chip) }
            GROUP_REPOSITORY -> viewModel.updateFilter { it.copy(repositoryId = chip?.toLong()) }
            FilterGroup.SORT -> viewModel.setSortOrder(
                SortOrder.entries.firstOrNull { it.name == chip } ?: SortOrder.UPDATED,
            )
        }
    }

    /** shiroikuma fork: the filter head shows what is on, and in its fold-under what there is. */
    private fun updateHead() {
        val head = _tabsBinding?.filterHead ?: return
        val filter = filterFor(currentSource)
        val sections = viewModel.sections.value
        head.model = FilterModel(
            sistersOnly = filter.sistersOnly,
            groups = listOfNotNull(
                stateGroup(filter),
                categoryGroup(sections.categories, filter),
                repositoryGroup(sections.repositories, filter),
                sortGroup(),
            ),
            defaultPins = listOf(
                FilterModel.pin(FilterGroup.STATE, ProductState.UPDATABLE.chipId),
                FilterModel.pin(FilterGroup.STATE, ProductState.UP_TO_DATE.chipId),
                FilterModel.pin(GROUP_CATEGORY, "Automation"),
            ),
        )
    }

    private fun stateGroup(filter: ProductFilter): FilterGroup? {
        val states = currentSource.states.ifEmpty { return null }
        val counts = viewModel.stateCounts.value
        val all = FilterChip(
            id = FilterGroup.ALL,
            label = getString(stringRes.filter_all),
            icon = R.drawable.ic_fl_grid_view,
            color = ColorRole.GROUP_STATE,
            count = counts.values.sum(),
        )
        return FilterGroup(
            id = FilterGroup.STATE,
            label = getString(stringRes.fl_group_state),
            icon = R.drawable.ic_fl_layers,
            color = ColorRole.GROUP_STATE,
            chips = listOf(all) + states.map { state ->
                FilterChip(
                    id = state.chipId,
                    label = getString(state.label),
                    icon = state.icon,
                    color = state.color,
                    count = counts[state] ?: 0,
                )
            },
            chosen = filter.state?.chipId,
            default = FilterGroup.ALL,
        )
    }

    private fun categoryGroup(categories: List<String>, filter: ProductFilter): FilterGroup? {
        if (categories.isEmpty()) return null
        return FilterGroup(
            id = GROUP_CATEGORY,
            label = getString(stringRes.fl_group_category),
            icon = R.drawable.ic_fl_category,
            color = ColorRole.GROUP_CATEGORY,
            chips = categories.map { name ->
                val look = JinsoningenCategories.look(name)
                FilterChip(id = name, label = name, icon = look.icon, color = look.kind)
            },
            chosen = filter.category,
        )
    }

    /** With a single repository there is nothing to choose. */
    private fun repositoryGroup(
        repositories: List<Pair<Long, String>>,
        filter: ProductFilter,
    ): FilterGroup? {
        if (repositories.size < 2 && filter.repositoryId == null) return null
        return FilterGroup(
            id = GROUP_REPOSITORY,
            label = getString(stringRes.repository),
            icon = R.drawable.ic_fl_dns,
            color = ColorRole.GROUP_REPOSITORY,
            chips = repositories.map { (id, name) ->
                FilterChip(
                    id = id.toString(),
                    label = name,
                    icon = R.drawable.ic_fl_dns,
                    color = ColorRole.GROUP_REPOSITORY,
                )
            },
            chosen = filter.repositoryId?.toString(),
        )
    }

    private fun sortGroup() = FilterGroup(
        id = FilterGroup.SORT,
        label = getString(stringRes.fl_group_sort),
        icon = R.drawable.ic_fl_sort,
        color = ColorRole.GROUP_SORT,
        chips = supportedSortOrders().map { order ->
            FilterChip(
                id = order.name,
                label = requireContext().sortOrderName(order),
                icon = when (order) {
                    SortOrder.ADDED -> R.drawable.ic_fl_new_releases
                    SortOrder.NAME -> R.drawable.ic_fl_sort_by_alpha
                    else -> R.drawable.ic_fl_update
                },
                color = ColorRole.GROUP_SORT,
            )
        },
        chosen = currentSortOrder.name,
        default = SortOrder.UPDATED.name,
    )

    internal fun onListScrolled(source: AppListFragment.Source, dy: Int, atTop: Boolean) {
        if (source == currentSource) {
            _tabsBinding?.filterHead?.foldUnder?.onListScrolled(dy, atTop)
        }
    }

    internal fun onListLoaded(source: AppListFragment.Source, found: Int) {
        foundCounts[source] = found
        updateCounts()
    }

    private fun updateCounts() {
        val source = currentSource
        val total = viewModel.totals.value?.let {
            when (source) {
                AppListFragment.Source.AVAILABLE -> it.available
                AppListFragment.Source.INSTALLED -> it.installed
                AppListFragment.Source.UPDATES -> it.updates
            }
        }
        _tabsBinding?.filterHead?.searchField?.setCounts(foundCounts[source], total)
    }

    fun activateSearch(query: String?) {
        if (query.isNullOrBlank()) return

        if (isResumed) {
            _tabsBinding?.filterHead?.searchField?.query = query
        } else {
            pendingSearchQuery = query
        }
    }

    private fun setSearchQuery(query: String?) {
        val newSearchQuery = query.orEmpty()
        searchQuery = newSearchQuery
        viewModel.searchQuery.value = newSearchQuery
        productFragments.forEach { it.setSearchQuery(newSearchQuery) }
    }

    private val pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            val source = AppListFragment.Source.entries[position]
            updateUpdateNotificationBlocker(source)
            syncRepositoriesMenuItem!!.setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_ALWAYS)
            viewModel.source.value = source
            _tabsBinding?.tabs?.selected = position
            _tabsBinding?.filterHead?.foldUnder?.comeBack()
            updateHead()
            updateCounts()
        }

        override fun onPageScrollStateChanged(state: Int) {
            val source = AppListFragment.Source.entries[viewPager!!.currentItem]
            if (state == ViewPager2.SCROLL_STATE_IDLE) {
                // onPageSelected can be called earlier than fragments created
                updateUpdateNotificationBlocker(source)
            }
        }
    }
}

// shiroikuma fork: how the tabs and the states look. The ids are stored with the pins and the order
// of the chips: never rename one.

private const val GROUP_CATEGORY = "category"
private const val GROUP_REPOSITORY = "repository"

private val AppListFragment.Source.tabIcon: Int
    get() = when (this) {
        AppListFragment.Source.AVAILABLE -> R.drawable.ic_fl_explore
        AppListFragment.Source.INSTALLED -> R.drawable.ic_fl_check_circle
        AppListFragment.Source.UPDATES -> R.drawable.ic_fl_system_update_alt
    }

private val AppListFragment.Source.tabColor: ColorRole
    get() = when (this) {
        AppListFragment.Source.AVAILABLE -> ColorRole.TAB_EXPLORE
        AppListFragment.Source.INSTALLED -> ColorRole.TAB_INSTALLED
        AppListFragment.Source.UPDATES -> ColorRole.TAB_UPDATES
    }

private val ProductState.chipId: String get() = name.lowercase()

private val ProductState.label: Int
    get() = when (this) {
        ProductState.NOT_INSTALLED -> stringRes.fl_state_not_installed
        ProductState.UP_TO_DATE -> stringRes.fl_state_up_to_date
        ProductState.UPDATABLE -> stringRes.fl_state_updatable
    }

private val ProductState.icon: Int
    get() = when (this) {
        ProductState.NOT_INSTALLED -> R.drawable.ic_fl_radio_button_unchecked
        ProductState.UP_TO_DATE -> R.drawable.ic_fl_check_circle
        ProductState.UPDATABLE -> R.drawable.ic_fl_system_update_alt
    }

private val ProductState.color: ColorRole
    get() = when (this) {
        ProductState.NOT_INSTALLED -> ColorRole.NOT_INSTALLED
        ProductState.UP_TO_DATE -> ColorRole.UP_TO_DATE
        ProductState.UPDATABLE -> ColorRole.UPDATABLE
    }
