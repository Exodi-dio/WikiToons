package app.wikitoons.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wikitoons.BuildConfig
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.data.AppUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class AppTab { HOME, SEARCH, LIBRARY, SETTINGS }

internal data class AppUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedSeries: Series? = null,
    val selectedCategory: String? = null,
    val selectedSettingsSection: SettingsSection? = null,
    val showAdultCategory: Boolean = true,
    val home: List<Series> = emptyList(),
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val adultCatalog: List<Series> = emptyList(),
    val adultLoading: Boolean = false,
    val adultError: String? = null,
    val query: String = "",
    val searchResults: List<Series> = emptyList(),
    val searchLoading: Boolean = false,
    val searchError: String? = null,
    val library: List<Series> = emptyList(),
    val libraryColumns: Int = 3,
    val availableUpdate: AppUpdate? = null,
    val updateChecking: Boolean = false,
    val updateDownloadProgress: Float? = null,
    val updateMessage: String? = null,
) {
    private val savedWorkIndex = SavedWorkIndex(library)

    fun isSaved(series: Series): Boolean = savedWorkIndex.contains(series)
}

internal class WikiToonsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WikiToonsApplication
    private val preferences = application.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(
        AppUiState(
            showAdultCategory = preferences.getBoolean("show_adult_category", true),
            library = app.library.all(),
            libraryColumns = preferences.getInt("library_columns", 3).coerceIn(2, 5),
        ),
    )
    val state: StateFlow<AppUiState> = mutableState.asStateFlow()

    private var homeJob: Job? = null
    private var adultJob: Job? = null
    private var searchJob: Job? = null
    private var updateJob: Job? = null
    private var updateCheckAttempted = false
    private var dismissedUpdateVersion: String? = null
    private val libraryDispatcher = Dispatchers.IO.limitedParallelism(1)

    init {
        viewModelScope.launch(libraryDispatcher) {
            val saved = app.library.canonicalAll()
            mutableState.update { it.copy(library = saved) }
        }
        refreshHome()
        checkForUpdates()
    }

    fun selectTab(tab: AppTab) {
        mutableState.update { it.copy(selectedTab = tab, selectedSettingsSection = null) }
    }

    fun openSettingsSection(section: SettingsSection) {
        mutableState.update { it.copy(selectedSettingsSection = section) }
    }

    fun closeSettingsSection() {
        mutableState.update {
            it.copy(selectedSettingsSection = if (it.selectedSettingsSection == SettingsSection.LICENSES) {
                SettingsSection.ABOUT
            } else {
                null
            })
        }
    }

    fun openSeries(series: Series) {
        mutableState.update { it.copy(selectedSeries = series) }
    }

    fun closeSeries() {
        mutableState.update { it.copy(selectedSeries = null) }
    }

    fun selectCategory(category: String) {
        if (category.isBlank()) {
            clearCategory()
            return
        }
        mutableState.update {
            it.copy(
                selectedTab = AppTab.SEARCH,
                selectedSeries = null,
                selectedCategory = category,
                query = "",
                searchResults = emptyList(),
                searchError = null,
                searchLoading = false,
            )
        }
        if (isAdultCategory(category)) loadAdultCatalog()
    }

    fun openGenre(genre: String) {
        val adult = mutableState.value.selectedSeries?.contentRating == ContentRating.ADULT
        selectCategory(if (adult) "$ADULT_CATEGORY:$genre" else genre)
    }

    fun clearCategory() {
        mutableState.update { it.copy(selectedCategory = null) }
    }

    fun setAdultCategoryVisible(visible: Boolean) {
        preferences.edit().putBoolean("show_adult_category", visible).apply()
        mutableState.update {
            it.copy(
                showAdultCategory = visible,
                selectedCategory = if (!visible && it.selectedCategory?.let { category -> isAdultCategory(category) } == true) {
                    null
                } else {
                    it.selectedCategory
                },
            )
        }
    }

    fun setLibraryColumns(columns: Int) {
        val value = columns.coerceIn(2, 5)
        preferences.edit().putInt("library_columns", value).apply()
        mutableState.update { it.copy(libraryColumns = value) }
    }

    fun refreshHome() {
        homeJob?.cancel()
        mutableState.update { it.copy(homeLoading = true, homeError = null) }
        homeJob = viewModelScope.launch {
            try {
                val results = app.catalog.popular(includeAdult = false)
                    .filter { it.contentRating != ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                mutableState.update { it.copy(home = results, homeLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(homeLoading = false, homeError = "The catalog could not load. Check your connection and try again.")
                }
            }
        }
    }

    fun loadAdultCatalog(force: Boolean = false) {
        if (adultJob?.isActive == true) return
        if (!force && mutableState.value.adultCatalog.isNotEmpty()) return
        adultJob?.cancel()
        mutableState.update { it.copy(adultLoading = true, adultError = null) }
        adultJob = viewModelScope.launch {
            try {
                val results = app.catalog.popular(includeAdult = true)
                    .filter { it.contentRating == ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                mutableState.update { it.copy(adultCatalog = results, adultLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(adultLoading = false, adultError = "The catalog could not load. Try again.")
                }
            }
        }
    }

    fun updateQuery(value: String) {
        searchJob?.cancel()
        val query = value.trim()
        mutableState.update {
            it.copy(
                query = value,
                selectedCategory = if (value.isNotBlank()) null else it.selectedCategory,
                searchError = null,
                searchLoading = query.length >= 2,
                searchResults = if (query.length >= 2) it.searchResults else emptyList(),
            )
        }
        if (query.length < 2) return
        searchJob = viewModelScope.launch {
            delay(280)
            try {
                val results = app.catalog.search(query, includeAdult = false)
                    .filter { it.contentRating != ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                if (mutableState.value.query.trim() != query) return@launch
                mutableState.update { it.copy(searchResults = results, searchLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (mutableState.value.query.trim() == query) {
                    mutableState.update {
                        it.copy(searchLoading = false, searchError = "Search is unavailable right now. Try again in a moment.")
                    }
                }
            }
        }
    }

    fun toggleSaved(series: Series) {
        viewModelScope.launch(libraryDispatcher) {
            app.library.toggle(series)
            val saved = app.library.canonicalAll()
            mutableState.update { it.copy(library = saved) }
        }
    }

    fun updateSavedCopy(series: Series) {
        viewModelScope.launch(libraryDispatcher) {
            app.library.update(series)
            val saved = app.library.canonicalAll()
            mutableState.update { it.copy(library = saved) }
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (updateJob?.isActive == true || mutableState.value.updateDownloadProgress != null) return
        if (!manual && updateCheckAttempted) return
        updateCheckAttempted = true
        mutableState.update { it.copy(updateChecking = true, updateMessage = null) }
        updateJob = viewModelScope.launch {
            try {
                val update = app.updates.checkForUpdate(BuildConfig.VERSION_NAME)
                dismissedUpdateVersion = dismissedUpdateVersion.takeIf { it != update?.version }
                mutableState.update {
                    it.copy(
                        updateChecking = false,
                        availableUpdate = if (manual || dismissedUpdateVersion != update?.version) update else null,
                        updateMessage = if (manual && update == null) "You’re up to date" else null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(
                        updateChecking = false,
                        updateMessage = if (manual) "Updates are unavailable. Try again later." else null,
                    )
                }
            }
        }
    }

    fun dismissUpdate() {
        dismissedUpdateVersion = mutableState.value.availableUpdate?.version
        mutableState.update { it.copy(availableUpdate = null, updateMessage = null) }
    }

    fun downloadUpdate() {
        val update = mutableState.value.availableUpdate ?: return
        if (mutableState.value.updateDownloadProgress != null) return
        if (!app.updates.canInstallUpdates()) {
            app.updates.openInstallPermission()
            mutableState.update { it.copy(updateMessage = "Allow app installations, then tap Update again.") }
            return
        }
        updateJob = viewModelScope.launch {
            mutableState.update { it.copy(updateDownloadProgress = 0f, updateMessage = null) }
            try {
                val file = app.updates.download(update) { progress ->
                    mutableState.update { it.copy(updateDownloadProgress = progress) }
                }
                mutableState.update { it.copy(availableUpdate = null, updateDownloadProgress = null) }
                app.updates.install(file)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(updateDownloadProgress = null, updateMessage = "The update could not be downloaded. Try again.")
                }
            }
        }
    }

    fun dismissUpdateMessage() {
        mutableState.update { it.copy(updateMessage = null) }
    }

    companion object {
        const val ADULT_CATEGORY = "Adult"

        fun isAdultCategory(category: String): Boolean =
            category == ADULT_CATEGORY || category.startsWith("$ADULT_CATEGORY:")
    }
}
