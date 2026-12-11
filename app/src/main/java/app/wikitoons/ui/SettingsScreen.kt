package app.wikitoons.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.wikitoons.BuildConfig
import app.wikitoons.R
import app.wikitoons.data.ReaderBackground
import app.wikitoons.data.ReaderFit
import app.wikitoons.data.ReaderSettings
import app.wikitoons.data.ReadingMode
import java.time.LocalDate
import java.util.Locale

internal enum class SettingsSection(val title: String) {
    PREFERENCES("Preferences"),
    APPEARANCE("Appearance"),
    READER("Reader"),
    LIBRARY("Library"),
    UPDATES("Updates"),
    DOWNLOADS("Downloads"),
    DATA("Data & backup"),
    ABOUT("About"),
    LICENSES("Licenses"),
}

@Composable
internal fun SettingsScreen(
    state: AppUiState,
    onOpenSection: (SettingsSection) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { ScreenHeader("Settings", onBack = onBack) }
        item {
            SettingsGroup {
                SettingsNavigationRow(
                    title = "Preferences",
                    subtitle = "Catalog and content visibility",
                    icon = Icons.Rounded.Tune,
                    onClick = { onOpenSection(SettingsSection.PREFERENCES) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Appearance",
                    subtitle = "System, light and dark themes",
                    icon = Icons.Rounded.Brightness6,
                    onClick = { onOpenSection(SettingsSection.APPEARANCE) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Reader",
                    subtitle = "Reading mode, display and controls",
                    icon = Icons.Rounded.MenuBook,
                    onClick = { onOpenSection(SettingsSection.READER) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Library",
                    subtitle = "${state.libraryColumns} titles per row",
                    icon = Icons.Rounded.LibraryBooks,
                    onClick = { onOpenSection(SettingsSection.LIBRARY) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Updates",
                    subtitle = "Background chapter checks and notifications",
                    icon = Icons.Rounded.Notifications,
                    onClick = { onOpenSection(SettingsSection.UPDATES) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Downloads",
                    subtitle = "Network policy and downloaded storage",
                    icon = Icons.Rounded.CloudDownload,
                    onClick = { onOpenSection(SettingsSection.DOWNLOADS) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "Data & backup",
                    subtitle = "Reading statistics, backup and restore",
                    icon = Icons.Rounded.Backup,
                    onClick = { onOpenSection(SettingsSection.DATA) },
                )
                SettingsDivider()
                SettingsNavigationRow(
                    title = "About",
                    subtitle = "Updates, version and licenses",
                    icon = Icons.Rounded.Info,
                    onClick = { onOpenSection(SettingsSection.ABOUT) },
                )
            }
        }
    }
}

@Composable
internal fun SettingsSectionScreen(
    section: SettingsSection,
    state: AppUiState,
    onAdultVisibilityChange: (Boolean) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onReaderSettingsChange: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onBackgroundUpdatesEnabled: (Boolean) -> Unit,
    onBackgroundUpdatesWifiOnly: (Boolean) -> Unit,
    onDownloadsWifiOnly: (Boolean) -> Unit,
    onDeleteDownloads: (String) -> Unit,
    onClearStats: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val listState = rememberSaveable(section, saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader(section.title, onBack = onBack) }
        when (section) {
            SettingsSection.PREFERENCES -> {
                item { SettingsCaption("Catalog") }
                item {
                    SettingsGroup {
                        SettingsToggleRow(
                            title = "Adult category",
                            subtitle = "Show the separate 18+ catalog in Search",
                            icon = Icons.Rounded.Tune,
                            checked = state.showAdultCategory,
                            onCheckedChange = onAdultVisibilityChange,
                        )
                    }
                }
                item {
                    SettingsNote("Adult titles remain separate from Home and general discovery. Turning this off hides the category without changing your saved titles.")
                }
            }
            SettingsSection.APPEARANCE -> {
                item { SettingsCaption("Theme") }
                item {
                    SettingsGroup {
                        AppThemeMode.entries.forEachIndexed { index, mode ->
                            if (index > 0) SettingsDivider()
                            SettingsChoiceRow(
                                title = when (mode) {
                                    AppThemeMode.SYSTEM -> "System"
                                    AppThemeMode.LIGHT -> "Light"
                                    AppThemeMode.DARK -> "Dark"
                                },
                                subtitle = when (mode) {
                                    AppThemeMode.SYSTEM -> "Follow this device"
                                    AppThemeMode.LIGHT -> "Bright surfaces with dark text"
                                    AppThemeMode.DARK -> "Dark surfaces with light text"
                                },
                                selected = state.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                            )
                        }
                    }
                }
            }
            SettingsSection.READER -> {
                item { SettingsCaption("Reading mode") }
                item {
                    SettingsGroup {
                        ReadingMode.entries.forEachIndexed { index, mode ->
                            if (index > 0) SettingsDivider()
                            SettingsChoiceRow(
                                title = mode.label,
                                subtitle = if (mode == ReadingMode.WEBTOON) "Continuous scrolling for long strips" else "Paged horizontal reading",
                                selected = state.readerSettings.mode == mode,
                                onClick = { onReaderSettingsChange { it.copy(mode = mode) } },
                            )
                        }
                    }
                }
                item { SettingsCaption("Display") }
                item {
                    SettingsGroup {
                        ReaderBackground.entries.forEachIndexed { index, background ->
                            if (index > 0) SettingsDivider()
                            SettingsChoiceRow(
                                title = "${background.label} background",
                                subtitle = null,
                                selected = state.readerSettings.background == background,
                                onClick = { onReaderSettingsChange { it.copy(background = background) } },
                            )
                        }
                        ReaderFit.entries.forEach { fit ->
                            SettingsDivider()
                            SettingsChoiceRow(
                                title = fit.label,
                                subtitle = null,
                                selected = state.readerSettings.fit == fit,
                                onClick = { onReaderSettingsChange { it.copy(fit = fit) } },
                            )
                        }
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Page transitions",
                            subtitle = "Animate horizontal page changes",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.transitions,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(transitions = value) } },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Page number",
                            subtitle = "Show reading progress in the reader",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.showPageNumber,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(showPageNumber = value) } },
                        )
                    }
                }
                item { SettingsCaption("Controls") }
                item {
                    SettingsGroup {
                        SettingsToggleRow(
                            title = "Keep screen on",
                            subtitle = "Prevent the display from sleeping while reading",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.keepScreenOn,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(keepScreenOn = value) } },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Volume key navigation",
                            subtitle = "Turn pages with the hardware volume buttons",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.volumeKeys,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(volumeKeys = value) } },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Double-tap zoom",
                            subtitle = "Double-tap, pinch and pan around zoomed pages",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.doubleTapZoom,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(doubleTapZoom = value) } },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Invert tap navigation",
                            subtitle = "Swap the previous and next tap zones",
                            icon = Icons.Rounded.MenuBook,
                            checked = state.readerSettings.invertTaps,
                            onCheckedChange = { value -> onReaderSettingsChange { it.copy(invertTaps = value) } },
                        )

                    }
                }
                item { SettingsCaption("Performance") }
                item {
                    SettingsGroup {
                        listOf(0, 1, 2, 3, 5).forEachIndexed { index, count ->
                            if (index > 0) SettingsDivider()
                            SettingsChoiceRow(
                                title = if (count == 0) "No page preloading" else "Preload $count ${if (count == 1) "page" else "pages"}",
                                subtitle = null,
                                selected = state.readerSettings.preloadPages == count,
                                onClick = { onReaderSettingsChange { it.copy(preloadPages = count) } },
                            )
                        }
                    }
                }
            }
            SettingsSection.LIBRARY -> {
                item { SettingsCaption("Grid layout") }
                item {
                    SettingsGroup {
                        (2..5).forEach { columns ->
                            if (columns > 2) SettingsDivider()
                            SettingsChoiceRow(
                                title = "$columns titles per row",
                                subtitle = if (columns == 3) "Balanced cover and title size" else null,
                                selected = state.libraryColumns == columns,
                                onClick = { onColumnsChange(columns) },
                            )
                        }
                    }
                }
                item { SettingsNote("This layout applies to every saved-title filter and is kept between app launches.") }
            }
            SettingsSection.UPDATES -> {
                item { SettingsCaption("Library checks") }
                item {
                    SettingsGroup {
                        SettingsToggleRow(
                            title = "Background chapter checks",
                            subtitle = "Check saved titles periodically without opening WikiToons",
                            icon = Icons.Rounded.Notifications,
                            checked = state.backgroundUpdatesEnabled,
                            onCheckedChange = onBackgroundUpdatesEnabled,
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Unmetered networks only",
                            subtitle = "Avoid mobile data when checking for chapters",
                            icon = Icons.Rounded.CloudDownload,
                            checked = state.backgroundUpdatesWifiOnly,
                            onCheckedChange = onBackgroundUpdatesWifiOnly,
                        )
                    }
                }
                item { SettingsNote("Checks run approximately every six hours when the network is available and battery is not low. Exact release times cannot be guaranteed.") }
            }
            SettingsSection.DOWNLOADS -> {
                item { SettingsCaption("Network") }
                item {
                    SettingsGroup {
                        SettingsToggleRow(
                            title = "Unmetered downloads only",
                            subtitle = "Pause queued chapters until an unmetered connection is available",
                            icon = Icons.Rounded.CloudDownload,
                            checked = state.downloadsWifiOnly,
                            onCheckedChange = onDownloadsWifiOnly,
                        )
                    }
                }
                item { SettingsCaption("Storage") }
                item {
                    SettingsGroup {
                        SettingsValueRow(
                            title = "Downloaded chapters",
                            value = formatBytes(state.totalDownloadStorage),
                            icon = Icons.Rounded.Storage,
                        )
                    }
                }
                val usedTitles = state.library.filter { (state.downloadStorage[it.id] ?: 0) > 0 }
                if (usedTitles.isEmpty()) {
                    item { SettingsNote("No downloaded chapters. Partial downloads resume from completed pages, and all packages remain encrypted in app-private storage.") }
                } else {
                    items(usedTitles, key = { it.id }) { series ->
                        SettingsGroup {
                            SettingsNavigationRow(
                                title = series.title,
                                subtitle = "${formatBytes(state.downloadStorage[series.id] ?: 0)} · Delete downloaded chapters",
                                icon = Icons.Rounded.Delete,
                                onClick = { onDeleteDownloads(series.id) },
                            )
                        }
                    }
                    item { SettingsNote("Deleting a title's packages does not remove it from Library or change reading progress.") }
                }
            }
            SettingsSection.DATA -> {
                item { SettingsCaption("Reading statistics") }
                item {
                    SettingsGroup {
                        SettingsValueRow(
                            title = "Active reading time",
                            value = formatReadingDuration(state.readingStats.summary.totalActiveMillis),
                            icon = Icons.Rounded.MenuBook,
                        )
                        SettingsDivider()
                        SettingsValueRow(
                            title = "Unique pages read",
                            value = state.readingStats.summary.totalUniquePages.toString(),
                            icon = Icons.Rounded.MenuBook,
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            title = "Clear reading statistics",
                            subtitle = "Keep Library, positions and reading history",
                            icon = Icons.Rounded.Delete,
                            onClick = onClearStats,
                        )
                    }
                }
                item { SettingsCaption("Portable backup") }
                item {
                    val exportLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.CreateDocument("application/json"),
                    ) { uri -> uri?.let(onExportBackup) }
                    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        uri?.let(onImportBackup)
                    }
                    SettingsGroup {
                        SettingsNavigationRow(
                            title = "Export backup",
                            subtitle = "Profile, Library, history, bookmarks, positions, settings and statistics",
                            icon = Icons.Rounded.Backup,
                            onClick = { exportLauncher.launch("WikiToons-${LocalDate.now()}.wikitoons.json") },
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            title = "Restore backup",
                            subtitle = "Replace portable data from a WikiToons backup",
                            icon = Icons.Rounded.Restore,
                            onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream")) },
                        )
                    }
                }
                item { SettingsNote("Downloaded chapters, partial downloads, encryption keys and the active download queue are never included. Downloads remain on this device.") }
            }
            SettingsSection.ABOUT -> {
                item { SettingsCaption("Application") }
                item {
                    val context = LocalContext.current
                    SettingsGroup {
                        SettingsNavigationRow(
                            title = "Check for updates",
                            subtitle = if (state.updateChecking) "Checking GitHub releases…" else "Download and install the latest release",
                            icon = Icons.Rounded.SystemUpdate,
                            onClick = onCheckUpdates,
                            loading = state.updateChecking,
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            title = "Star on GitHub",
                            subtitle = "Follow development and support the project",
                            icon = Icons.Rounded.Star,
                            onClick = { openLink(context, "https://github.com/Exodi-dio/WikiToons") },
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            title = "Licenses",
                            subtitle = "WikiToons and open-source components",
                            icon = Icons.Rounded.Description,
                            onClick = { onOpenSection(SettingsSection.LICENSES) },
                        )
                    }
                }
                item {
                    SettingsGroup {
                        SettingsValueRow(
                            title = "Version",
                            value = BuildConfig.VERSION_NAME,
                            icon = Icons.Rounded.Info,
                        )
                    }
                }
            }
            SettingsSection.LICENSES -> {
                item {
                    SettingsGroup {
                        LicenseEntry(
                            title = "WikiToons",
                            body = "GNU General Public License v3.0. You may use, study, share, and modify WikiToons under the terms of GPL-3.0.",
                        )
                        SettingsDivider()
                        LicenseEntry(
                            title = "Inter",
                            body = "SIL Open Font License 1.1.",
                        )
                        SettingsDivider()
                        LicenseEntry(
                            title = "Open-source components",
                            body = "Parser and library licenses remain with their respective authors.",
                        )
                    }
                }
                item {
                    val context = LocalContext.current
                    Button(
                        onClick = { openLink(context, "https://github.com/Exodi-dio/WikiToons/blob/main/LICENSE") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text("View GPL-3.0 license", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutIdentity() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Image(
                    painter = painterResource(
                        if (LocalAppDarkTheme.current) R.drawable.brand_glyph_white else R.drawable.brand_glyph_black,
                    ),
                    contentDescription = "WikiToons",
                    modifier = Modifier.padding(18.dp).height(62.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            Text(
                "WikiToons",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                "Discover your next story",
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCaption(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsNote(text: String) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = 6.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected")
    }
}

@Composable
private fun SettingsValueRow(title: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Text(title, modifier = Modifier.padding(start = 14.dp).weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsIcon(icon: ImageVector) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.padding(9.dp).size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LicenseEntry(title: String, body: String) {
    Column(modifier = Modifier.padding(18.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            modifier = Modifier.padding(top = 7.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val megabytes = bytes / (1024.0 * 1024.0)
    if (megabytes < 1024) return String.format(Locale.US, if (megabytes < 10) "%.1f MB" else "%.0f MB", megabytes)
    return String.format(Locale.US, "%.2f GB", megabytes / 1024.0)
}

private fun openLink(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
