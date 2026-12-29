package com.looker.droidify.ui.tabsFragment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looker.droidify.database.Database
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.model.ProductItem
import com.looker.droidify.ui.tabsFragment.TabsFragment.BackAction
import com.looker.droidify.utility.common.extension.asStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@HiltViewModel
class TabsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val currentSection =
        savedStateHandle.getStateFlow<ProductItem.Section>(STATE_SECTION, ProductItem.Section.All)

    val sortOrder = settingsRepository
        .get { sortOrder }
        .asStateFlow(SortOrder.UPDATED)

    val allowHomeScreenSwiping = settingsRepository
        .get { homeScreenSwiping }
        .asStateFlow(false)

    val sections = combine(
        Database.CategoryAdapter.getAllStream(),
        Database.RepositoryAdapter.getEnabledStream(),
    ) { categories, repos ->
        if (repos.isEmpty()) setSection(ProductItem.Section.All)
        buildList {
            add(ProductItem.Section.All)
            categories.sorted().mapTo(this, ProductItem.Section::Category)
            repos.mapTo(this) { ProductItem.Section.Repository(it.id, it.name) }
        }
    }.catch { it.printStackTrace() }
        .asStateFlow(emptyList())

    // shiroikuma fork: the 族 filter, and the totals the search field shows beside what is found.
    val sistersOnly = savedStateHandle.getStateFlow(STATE_SISTERS_ONLY, false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val totals: StateFlow<Database.ProductAdapter.Totals?> = settingsRepository
        .get { ignoreSignature }
        .flatMapLatest { Database.ProductAdapter.getTotalsStream(it) }
        .catch { it.printStackTrace() }
        .asStateFlow(null)

    val hasSearchText = MutableStateFlow(false)

    val showSections = MutableStateFlow(false)

    val backAction = combine(
        currentSection,
        hasSearchText,
        showSections,
    ) { currentSection, hasSearchText, showSections ->
        when {
            currentSection != ProductItem.Section.All -> BackAction.ProductAll
            hasSearchText -> BackAction.ClearSearch
            showSections -> BackAction.HideSections
            else -> BackAction.None
        }
    }.asStateFlow(BackAction.None)

    fun setSection(section: ProductItem.Section) {
        savedStateHandle[STATE_SECTION] = section
    }

    fun setSistersOnly(sistersOnly: Boolean) {
        savedStateHandle[STATE_SISTERS_ONLY] = sistersOnly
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
        private const val STATE_SECTION = "section"
        private const val STATE_SISTERS_ONLY = "sistersOnly"
    }
}
