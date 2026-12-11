package app.wikitoons.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wikitoons.BuildConfig
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.metadata.CatalogDeduplicator
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.data.AppUpdate
import app.wikitoons.data.ChapterUpdate
import app.wikitoons.data.LibraryOrganizationSnapshot
import app.wikitoons.data.LibrarySort
import app.wikitoons.data.ProfileImageKind
import app.wikitoons.data.ProfileSnapshot
import app.wikitoons.data.ReaderSettings
import app.wikitoons.data.ReadingSnapshot
import app.wikitoons.data.ReadingStatsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray

internal enum class AppTab { HOME, SEARCH, LIBRARY, UPDATES, PROFILE }

internal data class ReaderRequest(
    val series: Series,
    val chapters: List<Chapter>,
    val initialChapter: Chapter,
    val initialPage: Int = 0,
    val readerSettings: ReaderSettings = ReaderSettings(),
    val customSettings: Boolean = false,
)

internal data class AppUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedSeries: Series? = null,
    val selectedCategory: String? = null,
    val selectedSettingsSection: SettingsSection? = null,
    val showSettings: Boolean = false,
    val showStats: Boolean = false,
    val readerRequest: ReaderRequest? = null,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val readerSettings: ReaderSettings = ReaderSettings(),
    val reading: ReadingSnapshot = ReadingSnapshot(),
    val readingStats: ReadingStatsSnapshot = ReadingStatsSnapshot(),
    val profile: ProfileSnapshot = ProfileSnapshot(),
    val showAdultCategory: Boolean = true,
    val home: List<Series> = emptyList(),
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val startingReadingId: String? = null,
    val adultCatalog: List<Series> = emptyList(),
    val adultLoading: Boolean = false,
    val adultError: String? = null,
    val query: String = "",
    val searchResults: List<Series> = emptyList(),
    val searchLoading: Boolean = false,
    val searchError: String? = null,
    val searchHistory: List<String> = emptyList(),
    val chapterUpdates: List<ChapterUpdate> = emptyList(),
    val updatesLoading: Boolean = false,
    val updatesError: String? = null,
    val library: List<Series> = emptyList(),
    val savedWorkIndex: SavedWorkIndex = SavedWorkIndex(library),
    val libraryColumns: Int = 3,
    val libraryOrganization: LibraryOrganizationSnapshot = LibraryOrganizationSnapshot(),
    val libraryAddedAt: Map<String, Long> = emptyMap(),
    val downloadedSeriesIds: Set<String> = emptySet(),
    val downloadStorage: Map<String, Long> = emptyMap(),
    val totalDownloadStorage: Long = 0,
    val backgroundUpdatesEnabled: Boolean = true,
    val backgroundUpdatesWifiOnly: Boolean = false,
    val downloadsWifiOnly: Boolean = false,
    val dataMessage: String? = null,
    val availableUpdate: AppUpdate? = null,
    val updateChecking: Boolean = false,
    val updateDownloadProgress: Float? = null,
    val updateMessage: String? = null,
) {
    fun isSaved(series: Series): Boolean = savedWorkIndex.contains(series)
}

internal class WikiToonsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WikiToonsApplication
    private val preferences = application.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(
        AppUiState(
            showAdultCategory = preferences.getBoolean("show_adult_category", true),
            themeMode = preferences.getString("theme_mode", null).toThemeMode(),
            readerSettings = app.reading.settings(),
            reading = app.reading.snapshot(),
            readingStats = app.readingStats.snapshot(),
            profile = app.profile.snapshot(),
            searchHistory = preferences.searchHistory(),
            chapterUpdates = app.chapterUpdates.all(),
            library = app.library.all(),
            libraryColumns = preferences.getInt("library_columns", 3).coerceIn(2, 5),
            libraryOrganization = app.libraryOrganization.snapshot(),
            libraryAddedAt = app.library.addedAt(),
            backgroundUpdatesEnabled = app.backgroundUpdates.enabled,
            backgroundUpdatesWifiOnly = app.backgroundUpdates.wifiOnly,
            downloadsWifiOnly = preferences.getBoolean("download_wifi_only", false),
        ),
    )
    val state: StateFlow<AppUiState> = mutableState.asStateFlow()

    private var homeJob: Job? = null
    private var homeEnrichmentJob: Job? = null
    private var adultJob: Job? = null
    private var searchJob: Job? = null
    private var updateJob: Job? = null
    private var updatesFeedJob: Job? = null
    private var updateCheckAttempted = false
    private var dismissedUpdateVersion: String? = null
    private val libraryDispatcher = Dispatchers.IO.limitedParallelism(1)

    init {
        viewModelScope.launch(libraryDispatcher) {
            val saved = app.library.canonicalAll()
            mutableState.update {
                it.copy(library = saved, savedWorkIndex = SavedWorkIndex(saved), libraryAddedAt = app.library.addedAt())
            }
            refreshDownloadedSeries()
            refreshStorage()
        }
        refreshHome()
        checkForUpdates()
    }

    fun selectTab(tab: AppTab) {
        mutableState.update {
            it.copy(
                selectedTab = tab,
                selectedSettingsSection = null,
                showSettings = false,
                readingStats = if (tab == AppTab.PROFILE) app.readingStats.snapshot() else it.readingStats,
            )
        }
        if (tab == AppTab.UPDATES) refreshChapterUpdates()
        if (tab == AppTab.LIBRARY) refreshDownloadedSeries()
        if (tab == AppTab.PROFILE) {
            refreshDownloadedSeries()
            refreshStorage()
        }
    }

    fun openSettings() {
        mutableState.update { it.copy(showSettings = true, selectedSettingsSection = null) }
    }

    fun closeSettings() {
        mutableState.update { it.copy(showSettings = false, selectedSettingsSection = null) }
    }

    fun setProfileName(name: String) {
        runCatching { app.profile.setDisplayName(name) }
            .onSuccess { mutableState.update { it.copy(profile = app.profile.snapshot()) } }
            .onFailure { error -> mutableState.update { it.copy(dataMessage = error.message ?: "Could not save profile") } }
    }

    fun saveProfileImage(kind: ProfileImageKind, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { app.profile.saveImage(kind, uri) }
                .onSuccess { mutableState.update { it.copy(profile = app.profile.snapshot()) } }
                .onFailure { error -> mutableState.update { it.copy(dataMessage = error.message ?: "Could not save image") } }
        }
    }

    fun clearProfileImage(kind: ProfileImageKind) {
        runCatching { app.profile.clearImage(kind) }
            .onSuccess { mutableState.update { it.copy(profile = app.profile.snapshot()) } }
            .onFailure { error -> mutableState.update { it.copy(dataMessage = error.message ?: "Could not remove image") } }
    }

    fun openStats() {
        mutableState.update { it.copy(showStats = true, readingStats = app.readingStats.snapshot()) }
    }

    fun closeStats() {
        mutableState.update { it.copy(showStats = false) }
    }

    fun setBackgroundUpdatesEnabled(enabled: Boolean) {
        app.backgroundUpdates.setEnabled(enabled)
        mutableState.update { it.copy(backgroundUpdatesEnabled = enabled) }
    }

    fun setBackgroundUpdatesWifiOnly(wifiOnly: Boolean) {
        app.backgroundUpdates.setWifiOnly(wifiOnly)
        mutableState.update { it.copy(backgroundUpdatesWifiOnly = wifiOnly) }
    }

    fun setDownloadsWifiOnly(wifiOnly: Boolean) {
        app.downloads.setWifiOnly(wifiOnly)
        mutableState.update { it.copy(downloadsWifiOnly = wifiOnly) }
    }

    fun setLibrarySort(sort: LibrarySort) {
        app.libraryOrganization.setSort(sort)
        mutableState.update { it.copy(libraryOrganization = app.libraryOrganization.snapshot()) }
    }

    fun createCollection(name: String) {
        runCatching { app.libraryOrganization.createCollection(name) }
            .onSuccess { created ->
                mutableState.update {
                    it.copy(libraryOrganization = app.libraryOrganization.snapshot(), dataMessage = "Created $created")
                }
            }
            .onFailure { error ->
                mutableState.update { it.copy(dataMessage = error.message ?: "Could not create collection") }
            }
    }

    fun assignCollection(seriesId: String, collection: String?) {
        app.libraryOrganization.assign(seriesId, collection)
        mutableState.update { it.copy(libraryOrganization = app.libraryOrganization.snapshot()) }
    }

    fun deleteCollection(name: String) {
        app.libraryOrganization.deleteCollection(name)
        mutableState.update { it.copy(libraryOrganization = app.libraryOrganization.snapshot()) }
    }

    fun refreshDownloadedSeries() {
        val library = mutableState.value.library
        viewModelScope.launch(Dispatchers.IO) {
            val downloaded = library.filter { app.reader.downloadedChapterKeys(it).isNotEmpty() }.mapTo(HashSet()) { it.id }
            mutableState.update { it.copy(downloadedSeriesIds = downloaded) }
        }
    }

    fun refreshStorage() {
        val library = mutableState.value.library
        viewModelScope.launch(Dispatchers.IO) {
            val usage = library.associate { it.id to app.reader.storageUsage(it.id) }
            mutableState.update {
                it.copy(downloadStorage = usage, totalDownloadStorage = app.reader.totalStorageUsage())
            }
        }
    }

    fun deleteDownloads(seriesId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            app.downloads.deleteAll(seriesId)
            refreshDownloadedSeries()
            refreshStorage()
            mutableState.update { it.copy(dataMessage = "Downloads deleted") }
        }
    }

    fun clearReadingStats() {
        app.readingStats.clear()
        mutableState.update { it.copy(readingStats = app.readingStats.snapshot(), dataMessage = "Reading statistics cleared") }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val message = runCatching { app.backup.export(uri) }.fold(
                onSuccess = { "Backup exported" },
                onFailure = { it.message ?: "Backup export failed" },
            )
            mutableState.update { it.copy(dataMessage = message) }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val message = runCatching {
                app.backup.restore(uri)
                restoreLocalState()
            }.fold(
                onSuccess = { "Backup restored" },
                onFailure = { it.message ?: "Backup restore failed" },
            )
            mutableState.update { it.copy(dataMessage = message) }
        }
    }

    fun dismissDataMessage() {
        mutableState.update { it.copy(dataMessage = null) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferences.edit().putString("theme_mode", mode.name).apply()
        mutableState.update { it.copy(themeMode = mode) }
    }

    fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) {
        val settings = transform(mutableState.value.readerSettings)
        app.reading.saveSettings(settings)
        mutableState.update { it.copy(readerSettings = settings) }
    }

    fun updateActiveReaderSettings(transform: (ReaderSettings) -> ReaderSettings) {
        val request = mutableState.value.readerRequest
        if (request == null) {
            updateReaderSettings(transform)
            return
        }
        val updated = transform(request.readerSettings)
        if (request.customSettings) app.reading.saveSettings(request.series.id, updated)
        else updateReaderSettings { updated }
        mutableState.update { it.copy(readerRequest = request.copy(readerSettings = updated)) }
    }

    fun toggleActiveReaderCustomSettings() {
        val request = mutableState.value.readerRequest ?: return
        if (request.customSettings) {
            app.reading.clearSettingsOverride(request.series.id)
            val global = mutableState.value.readerSettings
            mutableState.update {
                it.copy(readerRequest = request.copy(readerSettings = global, customSettings = false))
            }
        } else {
            app.reading.saveSettings(request.series.id, request.readerSettings)
            mutableState.update { it.copy(readerRequest = request.copy(customSettings = true)) }
        }
    }

    fun openSettingsSection(section: SettingsSection) {
        mutableState.update { it.copy(showSettings = true, selectedSettingsSection = section) }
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
        val saved = mutableState.value.savedWorkIndex.find(series)
        val opened = if (saved == null || saved.id == series.id) {
            series
        } else {
            CatalogDeduplicator.merge(saved, series).copy(id = saved.id)
        }
        mutableState.update { it.copy(selectedSeries = opened, readerRequest = null, showStats = false) }
        if (mutableState.value.selectedTab == AppTab.SEARCH && mutableState.value.selectedCategory == null) {
            val query = mutableState.value.query
            viewModelScope.launch { recordSearch(query) }
        }
    }

    fun closeSeries() {
        mutableState.update { it.copy(selectedSeries = null, readerRequest = null) }
    }

    fun startReading(series: Series) {
        if (mutableState.value.startingReadingId != null) return
        mutableState.update { it.copy(startingReadingId = series.id) }
        viewModelScope.launch {
            try {
                val edition = withContext(Dispatchers.IO) {
                    val enriched = app.catalog.enrich(series)
                    app.editions.load(enriched)
                }
                val chapters = edition.selection?.chapters.orEmpty().filter {
                    it.publishedAt?.isAfter(java.time.Instant.now()) != true
                }
                if (chapters.isEmpty()) {
                    mutableState.update { it.copy(dataMessage = "No chapters are available for this title yet.") }
                } else {
                    val position = mutableState.value.reading.positions[series.id]
                    val chapter = chapters.firstOrNull { it.readingKey == position?.chapterKey } ?: chapters.first()
                    val initialPage = position?.let { if (chapter.readingKey == it.chapterKey) it.page else 0 } ?: 0
                    openReader(series, chapters, chapter, initialPage)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(dataMessage = "Could not open this title. Try again.") }
            } finally {
                mutableState.update { it.copy(startingReadingId = null) }
            }
        }
    }

    fun openReader(series: Series, chapters: List<Chapter>, chapter: Chapter, initialPage: Int = 0) {
        val custom = app.reading.hasSettingsOverride(series.id)
        mutableState.update {
            it.copy(
                readerRequest = ReaderRequest(
                    series = series,
                    chapters = chapters,
                    initialChapter = chapter,
                    initialPage = initialPage,
                    readerSettings = if (custom) app.reading.settingsFor(series.id) else it.readerSettings,
                    customSettings = custom,
                ),
            )
        }
    }

    fun closeReader() {
        mutableState.update { it.copy(readerRequest = null) }
        viewModelScope.launch(libraryDispatcher) {
            app.readingStats.stop()
            mutableState.update { it.copy(readingStats = app.readingStats.snapshot()) }
        }
    }

    fun recordReadingActivity(series: Series, chapter: Chapter, page: Int, pageCount: Int, active: Boolean) {
        viewModelScope.launch(libraryDispatcher) {
            if (active) app.readingStats.record(series, chapter, page, pageCount, active = true)
            else app.readingStats.stop()
            mutableState.update { it.copy(readingStats = app.readingStats.snapshot()) }
        }
    }

    fun setChapterRead(series: Series, chapter: Chapter, read: Boolean) {
        app.reading.setChapterRead(series.id, chapter, read)
        mutableState.update { it.copy(reading = app.reading.snapshot()) }
    }

    fun setChapterReadByKey(seriesId: String, chapterKey: String, read: Boolean) {
        app.reading.setChapterRead(seriesId, chapterKey, read)
        mutableState.update { it.copy(reading = app.reading.snapshot()) }
    }

    fun setChapterBookmark(series: Series, chapter: Chapter, bookmarked: Boolean) {
        app.reading.setChapterBookmark(series.id, chapter, bookmarked)
        mutableState.update { it.copy(reading = app.reading.snapshot()) }
    }

    fun setChaptersRead(series: Series, chapters: Collection<Chapter>, read: Boolean) {
        viewModelScope.launch(libraryDispatcher) {
            app.reading.setChaptersRead(series.id, chapters.mapTo(HashSet()) { it.readingKey }, read)
            val snapshot = app.reading.snapshot()
            mutableState.update { it.copy(reading = snapshot) }
        }
    }

    fun setChaptersBookmark(series: Series, chapters: Collection<Chapter>, bookmarked: Boolean) {
        viewModelScope.launch(libraryDispatcher) {
            app.reading.setChaptersBookmark(series.id, chapters.mapTo(HashSet()) { it.readingKey }, bookmarked)
            val snapshot = app.reading.snapshot()
            mutableState.update { it.copy(reading = snapshot) }
        }
    }

    fun markPreviousRead(series: Series, chapters: List<Chapter>, current: Chapter) {
        val index = chapters.indexOfFirst { it.readingKey == current.readingKey }
        if (index > 0) setChaptersRead(series, chapters.take(index), true)
    }

    fun deleteHistory(keys: Set<String>) {
        viewModelScope.launch(libraryDispatcher) {
            app.reading.deleteHistory(keys)
            val snapshot = app.reading.snapshot()
            mutableState.update { it.copy(reading = snapshot) }
        }
    }

    fun saveReadingPosition(series: Series, chapter: Chapter, page: Int, pageCount: Int) {
        viewModelScope.launch(libraryDispatcher) {
            app.reading.setPosition(series, chapter, page, pageCount)
            if (pageCount > 0 && page >= pageCount - 1) {
                app.reading.setChapterRead(series.id, chapter, true)
            }
            val snapshot = app.reading.snapshot()
            mutableState.update { it.copy(reading = snapshot) }
        }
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
        homeEnrichmentJob?.cancel()
        mutableState.update { it.copy(homeLoading = true, homeError = null) }
        homeJob = viewModelScope.launch {
            try {
                val results = app.catalog.popular(includeAdult = false)
                    .filter { it.contentRating != ContentRating.ADULT }
                    .filterNot { app.availability.isHidden(it.id) }
                mutableState.update { it.copy(home = results, homeLoading = false) }
                enrichHome(results)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(homeLoading = false, homeError = "The catalog could not load. Check your connection and try again.")
                }
            }
        }
    }

    private fun enrichHome(results: List<Series>) {
        val candidates = results.filter { it.id.startsWith("provider:") }.take(HOME_ENRICHMENT_LIMIT)
        if (candidates.isEmpty()) return
        homeEnrichmentJob = viewModelScope.launch {
            val permits = Semaphore(2)
            candidates.map { series ->
                async {
                    permits.withPermit {
                        runCatching { app.catalog.enrich(series) }.getOrDefault(series)
                    }
                }
            }.forEach { pending ->
                val enriched = pending.await()
                mutableState.update { current ->
                    current.copy(home = current.home.map { if (it.id == enriched.id) enriched else it })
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

    fun submitSearch() {
        recordSearch(mutableState.value.query)
    }

    fun selectSearchQuery(query: String) {
        updateQuery(query)
        recordSearch(query)
    }

    fun removeSearchHistory(query: String) {
        val history = mutableState.value.searchHistory.filterNot { it.equals(query, true) }
        preferences.saveSearchHistory(history)
        mutableState.update { it.copy(searchHistory = history) }
    }

    private fun recordSearch(query: String) {
        val value = query.trim()
        if (value.length < 2) return
        val history = (listOf(value) + mutableState.value.searchHistory.filterNot { it.equals(value, true) }).take(12)
        preferences.saveSearchHistory(history)
        mutableState.update { it.copy(searchHistory = history) }
    }

    fun toggleSaved(series: Series) {
        viewModelScope.launch(libraryDispatcher) {
            app.library.toggle(series)
            val saved = app.library.canonicalAll()
            mutableState.update {
                it.copy(library = saved, savedWorkIndex = SavedWorkIndex(saved), libraryAddedAt = app.library.addedAt())
            }
        }
    }

    fun updateSavedCopy(series: Series) {
        viewModelScope.launch(libraryDispatcher) {
            app.library.update(series)
            val saved = app.library.canonicalAll()
            mutableState.update { it.copy(library = saved, savedWorkIndex = SavedWorkIndex(saved)) }
        }
    }

    fun refreshChapterUpdates() {
        if (updatesFeedJob?.isActive == true) return
        val library = mutableState.value.library
        if (library.isEmpty()) {
            mutableState.update { it.copy(chapterUpdates = emptyList(), updatesLoading = false, updatesError = null) }
            return
        }
        updatesFeedJob = viewModelScope.launch {
            mutableState.update { it.copy(updatesLoading = true, updatesError = null) }
            try {
                val outcome = withContext(Dispatchers.IO) {
                    app.chapterRefresher.refresh(library, notify = true)
                }
                mutableState.update {
                    it.copy(
                        chapterUpdates = outcome.updates,
                        updatesLoading = false,
                        updatesError = when {
                            outcome.updates.isEmpty() -> "Recent chapters could not load. Try again."
                            outcome.failedSeriesIds.isNotEmpty() -> "Some titles could not be checked. Previous chapters are shown."
                            else -> null
                        },
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(updatesLoading = false, updatesError = "Recent chapters could not load. Try again.")
                }
            }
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
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(
                        updateDownloadProgress = null,
                        updateMessage = error.message ?: "The update could not be downloaded. Try again.",
                    )
                }
            }
        }
    }

    fun dismissUpdateMessage() {
        mutableState.update { it.copy(updateMessage = null) }
    }

    private fun restoreLocalState() {
        val saved = app.library.canonicalAll()
        app.backgroundUpdates.schedule(replace = true)
        app.downloads.setWifiOnly(preferences.getBoolean("download_wifi_only", false))
        mutableState.update {
            it.copy(
                themeMode = preferences.getString("theme_mode", null).toThemeMode(),
                readerSettings = app.reading.settings(),
                reading = app.reading.snapshot(),
                readingStats = app.readingStats.snapshot(),
                profile = app.profile.snapshot(),
                searchHistory = preferences.searchHistory(),
                chapterUpdates = app.chapterUpdates.all(),
                library = saved,
                savedWorkIndex = SavedWorkIndex(saved),
                libraryAddedAt = app.library.addedAt(),
                libraryOrganization = app.libraryOrganization.snapshot(),
                libraryColumns = preferences.getInt("library_columns", 3).coerceIn(2, 5),
                showAdultCategory = preferences.getBoolean("show_adult_category", true),
                backgroundUpdatesEnabled = app.backgroundUpdates.enabled,
                backgroundUpdatesWifiOnly = app.backgroundUpdates.wifiOnly,
                downloadsWifiOnly = preferences.getBoolean("download_wifi_only", false),
            )
        }
        refreshDownloadedSeries()
        refreshStorage()
    }

    companion object {
        const val ADULT_CATEGORY = "Adult"
        private const val HOME_ENRICHMENT_LIMIT = 24

        fun isAdultCategory(category: String): Boolean =
            category == ADULT_CATEGORY || category.startsWith("$ADULT_CATEGORY:")
    }
}

private fun String?.toThemeMode(): AppThemeMode = AppThemeMode.entries.firstOrNull { it.name == this } ?: AppThemeMode.SYSTEM

private fun SharedPreferences.searchHistory(): List<String> {
    val raw = getString("search_history", null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { array.getString(it) }
    }.getOrDefault(emptyList())
}

private fun SharedPreferences.saveSearchHistory(history: List<String>) {
    val array = JSONArray()
    history.forEach { array.put(it) }
    edit().putString("search_history", array.toString()).apply()
}
