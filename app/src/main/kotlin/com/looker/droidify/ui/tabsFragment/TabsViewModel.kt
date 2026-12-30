package com.looker.droidify.ui.tabsFragment

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looker.droidify.database.Database
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.jinsoningen.JinsoningenSisterApps
import com.looker.droidify.jinsoningen.ProductFilter
import com.looker.droidify.jinsoningen.ProductState
import com.looker.droidify.ui.appList.AppListFragment
import com.looker.droidify.ui.tabsFragment.TabsFragment.BackAction
import com.looker.droidify.utility.common.extension.asStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel
class TabsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // shiroikuma fork: every filter of the lists, all of which can be on together. Kept here for
    // the pages to read at once, and in the saved state for a restart.
    private val _filter = MutableStateFlow(
        ProductFilter(
            state = savedStateHandle.get<String>(STATE_PRODUCT_STATE)?.let(ProductState::valueOf),
            category = savedStateHandle[STATE_CATEGORY],
            repositoryId = savedStateHandle[STATE_REPOSITORY],
            sistersOnly = savedStateHandle[STATE_SISTERS_ONLY] ?: false,
        ),
    )
    val filter: StateFlow<ProductFilter> = _filter.asStateFlow()

    /** The list that is open. */
    val source = MutableStateFlow(AppListFragment.Source.AVAILABLE)

    val searchQuery = MutableStateFlow("")

    val sortOrder = settingsRepository
        .get { sortOrder }
        .asStateFlow(SortOrder.UPDATED)

    val allowHomeScreenSwiping = settingsRepository
        .get { homeScreenSwiping }
        .asStateFlow(false)

    /** What the category and repository groups offer. A choice that is gone is taken back. */
    val sections: StateFlow<Sections> = combine(
        Database.CategoryAdapter.getAllStream(),
        Database.RepositoryAdapter.getEnabledStream(),
    ) { categories, repos ->
        updateFilter { filter ->
            filter.copy(
                category = filter.category?.takeIf { it in categories },
                repositoryId = filter.repositoryId?.takeIf { id -> repos.any { it.id == id } },
            )
        }
        Sections(categories.sorted(), repos.map { it.id to it.name })
    }.catch { it.printStackTrace() }
        .asStateFlow(Sections())

    data class Sections(
        val categories: List<String> = emptyList(),
        val repositories: List<Pair<Long, String>> = emptyList(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val totals: StateFlow<Database.ProductAdapter.Totals?> = settingsRepository
        .get { ignoreSignature }
        .flatMapLatest { Database.ProductAdapter.getTotalsStream(it) }
        .catch { it.printStackTrace() }
        .asStateFlow(null)

    /** How many apps of the open list are in each state, whichever of them is chosen. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val stateCounts: StateFlow<Map<ProductState, Int>> = combine(
        source,
        searchQuery,
        filter.map { it.copy(state = null) }.distinctUntilChanged(),
        settingsRepository.get { ignoreSignature },
    ) { source, query, filter, ignoreSignature ->
        Database.ProductAdapter.getStateCountsStream(
            installed = source != AppListFragment.Source.AVAILABLE,
            skipSignatureCheck = ignoreSignature,
            searchQuery = query,
            filter = filter,
            sisterPackages = {
                if (filter.sistersOnly) JinsoningenSisterApps.installed(context) else null
            },
        )
    }.flatMapLatest { it }
        .catch { it.printStackTrace() }
        .asStateFlow(emptyMap())

    val backAction = combine(
        filter,
        source,
        searchQuery,
    ) { filter, source, searchQuery ->
        when {
            filter.on(source).copy(sistersOnly = false).narrows -> BackAction.ProductAll
            searchQuery.isNotEmpty() -> BackAction.ClearSearch
            else -> BackAction.None
        }
    }.asStateFlow(BackAction.None)

    fun updateFilter(change: (ProductFilter) -> ProductFilter) {
        val filter = _filter.updateAndGet(change)
        savedStateHandle[STATE_PRODUCT_STATE] = filter.state?.name
        savedStateHandle[STATE_CATEGORY] = filter.category
        savedStateHandle[STATE_REPOSITORY] = filter.repositoryId
        savedStateHandle[STATE_SISTERS_ONLY] = filter.sistersOnly
    }

    fun setSortOrder(sortOrder: SortOrder) {
        viewModelScope.launch {
            settingsRepository.setSortOrder(sortOrder)
        }
    }

    suspend fun resetPrivacyFetchTimestamps() {
        settingsRepository.clearRbLogLastModified()
        settingsRepository.clearDownloadStatsLastModified()
    }

    companion object {
        private const val STATE_PRODUCT_STATE = "productState"
        private const val STATE_CATEGORY = "category"
        private const val STATE_REPOSITORY = "repository"
        private const val STATE_SISTERS_ONLY = "sistersOnly"
    }
}

/** The states a list has apps in; none where they are all alike. */
internal val AppListFragment.Source.states: List<ProductState>
    get() = when (this) {
        AppListFragment.Source.AVAILABLE -> ProductState.entries
        AppListFragment.Source.INSTALLED -> listOf(ProductState.UP_TO_DATE, ProductState.UPDATABLE)
        AppListFragment.Source.UPDATES -> emptyList()
    }

/** As it narrows that list: a state chosen on another tab counts only where it exists. */
internal fun ProductFilter.on(source: AppListFragment.Source): ProductFilter =
    copy(state = state?.takeIf { it in source.states })
