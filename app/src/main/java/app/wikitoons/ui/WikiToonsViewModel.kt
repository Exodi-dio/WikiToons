package app.wikitoons.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class AppTab { HOME, SEARCH, LIBRARY }

internal data class AppUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedSeries: Series? = null,
    val adultMode: Boolean = false,
    val home: List<Series> = emptyList(),
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val query: String = "",
    val searchResults: List<Series> = emptyList(),
    val searchLoading: Boolean = false,
    val searchError: String? = null,
    val library: List<Series> = emptyList(),
) {
    fun isSaved(seriesId: String): Boolean = library.any { it.id == seriesId }
}

internal class WikiToonsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WikiToonsApplication
    private val preferences = application.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(
        AppUiState(
            adultMode = preferences.getBoolean("adult_mode", false),
            library = app.library.all(),
        ),
    )
    val state: StateFlow<AppUiState> = mutableState.asStateFlow()

    private var homeJob: Job? = null
    private var searchJob: Job? = null
    private val libraryDispatcher = Dispatchers.IO.limitedParallelism(1)

    init {
        refreshHome()
    }

    fun selectTab(tab: AppTab) {
        mutableState.update { it.copy(selectedTab = tab) }
    }

    fun openSeries(series: Series) {
        mutableState.update { it.copy(selectedSeries = series) }
    }

    fun closeSeries() {
        mutableState.update { it.copy(selectedSeries = null) }
    }

    fun toggleAdultMode() {
        val enabled = !mutableState.value.adultMode
        preferences.edit().putBoolean("adult_mode", enabled).apply()
        mutableState.update {
            it.copy(
                adultMode = enabled,
                selectedSeries = null,
                home = emptyList(),
                homeError = null,
                searchResults = emptyList(),
                searchError = null,
            )
        }
        refreshHome()
        updateQuery(mutableState.value.query)
    }

    fun refreshHome() {
        homeJob?.cancel()
        val adult = mutableState.value.adultMode
        mutableState.update { it.copy(homeLoading = true, homeError = null) }
        homeJob = viewModelScope.launch {
            try {
                val results = app.catalog.popular(includeAdult = adult)
                    .filter { adult || it.contentRating != ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                if (mutableState.value.adultMode != adult) return@launch
                mutableState.update { it.copy(home = results, homeLoading = false) }
                val enriched = results.take(8).map { series ->
                    async { enrichOrOriginal(series) }
                }.awaitAll()
                mutableState.update { current ->
                    if (current.adultMode == adult) {
                        current.copy(home = mergeEnriched(current.home, enriched))
                    } else {
                        current
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (mutableState.value.adultMode == adult) {
                    mutableState.update {
                        it.copy(homeLoading = false, homeError = "The catalog could not load. Check your connection and try again.")
                    }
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
                searchError = null,
                searchLoading = query.length >= 2,
                searchResults = if (query.length >= 2) it.searchResults else emptyList(),
            )
        }
        if (query.length < 2) return
        searchJob = viewModelScope.launch {
            delay(320)
            try {
                val adult = mutableState.value.adultMode
                val results = app.catalog.search(query, includeAdult = adult, adultOnly = adult)
                    .filter { adult || it.contentRating != ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                if (mutableState.value.query.trim() != query) return@launch
                mutableState.update { it.copy(searchResults = results, searchLoading = false) }
                val enriched = results.take(8).map { series ->
                    async { enrichOrOriginal(series) }
                }.awaitAll()
                mutableState.update { current ->
                    if (current.query.trim() == query) {
                        current.copy(searchResults = mergeEnriched(current.searchResults, enriched))
                    } else {
                        current
                    }
                }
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
            val saved = app.library.all()
            mutableState.update { it.copy(library = saved) }
        }
    }

    fun updateSavedCopy(series: Series) {
        viewModelScope.launch(libraryDispatcher) {
            app.library.update(series)
            val saved = app.library.all()
            mutableState.update { it.copy(library = saved) }
        }
    }

    private suspend fun enrichOrOriginal(series: Series): Series {
        return try {
            app.catalog.enrich(series)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            series
        }
    }

    private fun mergeEnriched(current: List<Series>, enriched: List<Series>): List<Series> = current.map { old ->
        val updated = enriched.firstOrNull { it.id == old.id } ?: return@map old
        if (old.coverLocked && old.coverUrl != null) {
            updated.copy(
                coverUrl = old.coverUrl,
                coverFallbackUrl = old.coverFallbackUrl ?: updated.coverFallbackUrl,
                coverLocked = true,
            )
        } else {
            updated.copy(
                coverUrl = updated.coverUrl ?: old.coverUrl,
                coverFallbackUrl = updated.coverFallbackUrl ?: old.coverFallbackUrl,
            )
        }
    }
}
