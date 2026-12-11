package app.wikitoons

import android.app.Application
import app.wikitoons.core.chapter.EditionCoordinator
import app.wikitoons.core.metadata.AniListClient
import app.wikitoons.core.metadata.CatalogEngine
import app.wikitoons.core.metadata.MangaBakaClient
import app.wikitoons.core.metadata.MangaDexClient
import app.wikitoons.core.metadata.MangaUpdatesClient
import app.wikitoons.core.provider.ProviderDiscovery
import app.wikitoons.core.provider.ProviderGateway
import app.wikitoons.core.resolve.SeriesResolver
import app.wikitoons.data.AppNotifications
import app.wikitoons.data.AvailabilityStore
import app.wikitoons.data.BackupRepository
import app.wikitoons.data.BackgroundUpdateScheduler
import app.wikitoons.data.ChapterUpdateRefresher
import app.wikitoons.data.ChapterUpdatesStore
import app.wikitoons.data.DownloadSupervisor
import app.wikitoons.data.JsonCatalogCache
import app.wikitoons.data.LibraryOrganization
import app.wikitoons.data.LibraryStore
import app.wikitoons.data.ReaderRepository
import app.wikitoons.data.ReadingStatsStore
import app.wikitoons.data.ReadingStore
import app.wikitoons.data.ProfileStore
import app.wikitoons.data.UpdateRepository
import app.wikitoons.provider.AppCookieJar
import app.wikitoons.provider.KotatsuProviders
import app.wikitoons.provider.ParserHeadersInterceptor
import app.wikitoons.provider.WikiToonsLoaderContext
import app.wikitoons.provider.bundle.ParsersUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

class WikiToonsApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var catalog: CatalogEngine
        private set
    lateinit var resolver: SeriesResolver
        private set
    lateinit var editions: EditionCoordinator
        private set
    lateinit var gateways: List<ProviderGateway>
        private set
    lateinit var availability: AvailabilityStore
        private set
    lateinit var library: LibraryStore
        private set
    internal lateinit var libraryOrganization: LibraryOrganization
        private set
    lateinit var updates: UpdateRepository
        private set
    internal lateinit var reading: ReadingStore
        private set
    internal lateinit var reader: ReaderRepository
        private set
    internal lateinit var downloads: DownloadSupervisor
        private set
    internal lateinit var notifications: AppNotifications
        private set
    internal lateinit var chapterUpdates: ChapterUpdatesStore
        private set
    internal lateinit var readingStats: ReadingStatsStore
        private set
    internal lateinit var chapterRefresher: ChapterUpdateRefresher
        private set
    internal lateinit var backgroundUpdates: BackgroundUpdateScheduler
        private set
    internal lateinit var backup: BackupRepository
        private set
    internal lateinit var profile: ProfileStore
        private set

    override fun onCreate() {
        super.onCreate()
        val cookieJar = AppCookieJar()
        val headersInterceptor = ParserHeadersInterceptor()
        val httpClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(headersInterceptor)
            .build()
        updates = UpdateRepository(this, httpClient)
        val loaderContext = WikiToonsLoaderContext(this, httpClient, cookieJar)
        headersInterceptor.context = loaderContext
        gateways = KotatsuProviders(loaderContext).gateways()
        val cache = JsonCatalogCache(this)
        availability = AvailabilityStore(this)
        library = LibraryStore(this)
        libraryOrganization = LibraryOrganization(this)
        resolver = SeriesResolver(gateways, cache = cache)
        reading = ReadingStore(this)
        readingStats = ReadingStatsStore(this)
        chapterUpdates = ChapterUpdatesStore(this)
        reader = ReaderRepository(this, gateways, resolver, httpClient, loaderContext)
        notifications = AppNotifications(this)
        downloads = DownloadSupervisor(this, reader, notifications)
        editions = EditionCoordinator(gateways, resolver, cache = cache)
        catalog = CatalogEngine(
            MangaDexClient(httpClient),
            MangaBakaClient(httpClient),
            MangaUpdatesClient(httpClient),
            AniListClient(httpClient),
            cache,
            ProviderDiscovery(gateways),
        )
        chapterRefresher = ChapterUpdateRefresher(catalog, editions, chapterUpdates, notifications)
        backgroundUpdates = BackgroundUpdateScheduler(this)
        backup = BackupRepository(this)
        profile = ProfileStore(this)
        backgroundUpdates.schedule()
        applicationScope.launch(Dispatchers.IO) { reader.removeLegacyDownloads() }
        ParsersUpdater(this, httpClient, applicationScope).start()
    }
}
