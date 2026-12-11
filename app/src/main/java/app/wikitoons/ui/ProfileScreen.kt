@file:Suppress("DEPRECATION")

package app.wikitoons.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import app.wikitoons.core.model.Series
import app.wikitoons.data.ProfileImageKind
import app.wikitoons.data.ReadingHistoryEntry
import app.wikitoons.data.TitleReadingStats
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class ProfileTab { TOP_TITLES, STATS, HISTORY }

@Composable
internal fun ProfileScreen(
    state: AppUiState,
    onOpenSettings: () -> Unit,
    onOpenData: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenTitle: (Series) -> Unit,
    onContinue: (ReadingHistoryEntry) -> Unit,
    onDeleteHistory: (Set<String>) -> Unit,
    onSaveName: (String) -> Unit,
    onSaveImage: (ProfileImageKind, Uri) -> Unit,
    onClearImage: (ProfileImageKind) -> Unit,
) {
    val profile = state.profile
    val stats = state.readingStats
    var selectedTab by rememberSaveable { mutableStateOf(ProfileTab.TOP_TITLES) }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(profile.displayName) }
    var cropKind by remember { mutableStateOf(ProfileImageKind.AVATAR) }
    val dark = LocalAppDarkTheme.current
    val cropLauncher = rememberLauncherForActivityResult(CropImageContract()) { result ->
        if (result.isSuccessful) {
            result.uriContent?.let { onSaveImage(cropKind, it) }
        }
    }
    val startCrop: (ProfileImageKind) -> Unit = { kind ->
        cropKind = kind
        cropLauncher.launch(
            CropImageContractOptions(
                uri = null,
                cropImageOptions = profileCropOptions(kind, dark),
            ),
        )
    }
    val avatar = rememberImage(profile.avatar, profile.revision)
    val banner = rememberImage(profile.banner, profile.revision)
    val defaultAccent = MaterialTheme.colorScheme.outline
    var avatarAccent by remember { mutableStateOf(defaultAccent) }
    LaunchedEffect(avatar, defaultAccent) {
        avatarAccent = if (avatar == null) {
            defaultAccent
        } else {
            withContext(Dispatchers.Default) {
                val palette = Palette.from(avatar.asAndroidBitmap()).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.dominantSwatch
                    ?: palette.mutedSwatch
                swatch?.rgb?.let(::Color) ?: defaultAccent
            }
        }
    }
    val topTitles = remember(stats.titles) {
        stats.titles.sortedWith(
            compareByDescending<TitleReadingStats> { it.activeMillis }
                .thenByDescending { it.chaptersRead }
                .thenByDescending { it.uniquePages },
        )
    }
    val topGenres = remember(stats.titles) {
        stats.titles.flatMap { it.series.genres }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    profile.displayName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onOpenUpdates) {
                    Icon(Icons.Outlined.Notifications, contentDescription = "Updates")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            }
        }
        item {
            ProfileBanner(
                banner = banner,
                onClick = { startCrop(ProfileImageKind.BANNER) },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                ProfileAvatar(
                    avatar = avatar,
                    accent = avatarAccent,
                    modifier = Modifier.offset(y = (-34).dp),
                    onClick = { startCrop(ProfileImageKind.AVATAR) },
                )
                Row(
                    modifier = Modifier.weight(1f).padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ProfileCount(state.library.size.toLong(), "Titles")
                    ProfileCount(stats.chaptersRead.toLong(), "Chapters")
                    ProfileCount(stats.summary.totalActiveMillis / 3_600_000L, "Hours")
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-20).dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = {
                            nameDraft = profile.displayName
                            editingName = true
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit display name", modifier = Modifier.size(16.dp))
                    }
                }
                if (topGenres.isNotEmpty()) {
                    Text(
                        topGenres.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                readingSince(state)?.let {
                    Text(
                        it,
                        modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Text("Settings")
                    }
                    OutlinedButton(
                        onClick = onOpenData,
                        modifier = Modifier.size(44.dp),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = "Data and backup", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProfileHighlight(Icons.Outlined.LocalFireDepartment, "${stats.summary.currentStreak}d", "Streak")
                ProfileHighlight(Icons.Outlined.Book, compactNumber(stats.summary.totalUniquePages.toLong()), "Pages")
                ProfileHighlight(Icons.Outlined.CalendarMonth, stats.summary.activeDays.toString(), "Active days")
                ProfileHighlight(Icons.Outlined.Download, compactNumber(state.totalDownloadStorage), "Saved")
            }
        }
        item {
            ProfileTabs(selectedTab) { selectedTab = it }
        }
        when (selectedTab) {
            ProfileTab.TOP_TITLES -> {
                if (topTitles.isEmpty()) {
                    item { ProfileEmpty("Your most-read titles will appear here.") }
                } else {
                    items(topTitles.take(30).chunked(3)) { row ->
                        TopTitleRow(row, topTitles, onOpenTitle)
                    }
                }
            }
            ProfileTab.STATS -> item { ProfileStats(state) }
            ProfileTab.HISTORY -> {
                val history = state.reading.history.take(30)
                if (history.isEmpty()) {
                    item { ProfileEmpty("Your reading history will appear here.") }
                } else {
                    items(history, key = { it.key }) { entry ->
                        ProfileHistoryRow(
                            entry = entry,
                            onClick = { onContinue(entry) },
                            onDelete = { onDeleteHistory(setOf(entry.key)) },
                        )
                    }
                }
            }
        }
    }

    if (editingName) {
        AlertDialog(
            onDismissRequest = { editingName = false },
            shape = MaterialTheme.shapes.medium,
            title = { Text("Edit profile") },
            text = {
                Column {
                    TextField(
                        value = nameDraft,
                        onValueChange = { if (it.length <= 30) nameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Display name") },
                    )
                    if (profile.avatar != null) {
                        TextButton(onClick = {
                            onClearImage(ProfileImageKind.AVATAR)
                            editingName = false
                        }) { Text("Remove avatar") }
                    }
                    if (profile.banner != null) {
                        TextButton(onClick = {
                            onClearImage(ProfileImageKind.BANNER)
                            editingName = false
                        }) { Text("Remove banner") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveName(nameDraft)
                    editingName = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun rememberImage(bytes: ByteArray?, revision: Long): ImageBitmap? = remember(bytes, revision) {
    bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
}

private fun profileCropOptions(kind: ProfileImageKind, dark: Boolean): CropImageOptions {
    val background = if (dark) android.graphics.Color.rgb(13, 13, 13) else android.graphics.Color.rgb(238, 238, 238)
    val foreground = if (dark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
    return CropImageOptions(
        imageSourceIncludeCamera = false,
        cropShape = if (kind == ProfileImageKind.AVATAR) CropImageView.CropShape.OVAL else CropImageView.CropShape.RECTANGLE,
        guidelines = CropImageView.Guidelines.ON,
        fixAspectRatio = true,
        aspectRatioX = if (kind == ProfileImageKind.AVATAR) 1 else 3,
        aspectRatioY = 1,
        activityTitle = if (kind == ProfileImageKind.AVATAR) "Crop avatar" else "Crop banner",
        outputCompressFormat = android.graphics.Bitmap.CompressFormat.JPEG,
        outputCompressQuality = 88,
        outputRequestWidth = if (kind == ProfileImageKind.AVATAR) 512 else 1200,
        outputRequestHeight = if (kind == ProfileImageKind.AVATAR) 512 else 400,
        outputRequestSizeOptions = CropImageView.RequestSizeOptions.RESIZE_INSIDE,
        activityBackgroundColor = background,
        toolbarColor = background,
        toolbarTitleColor = foreground,
        toolbarBackButtonColor = foreground,
        activityMenuIconColor = foreground,
        progressBarColor = foreground,
    )
}

@Composable
private fun ProfileBanner(banner: ImageBitmap?, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(132.dp).clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (banner != null) {
            Image(
                bitmap = banner,
                contentDescription = "Profile banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                "Add banner",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            shape = MaterialTheme.shapes.small,
            color = Color.Black.copy(alpha = 0.62f),
            contentColor = Color.White,
        ) {
            Icon(
                Icons.Outlined.CameraAlt,
                contentDescription = "Change banner",
                modifier = Modifier.padding(8.dp).size(17.dp),
            )
        }
    }
}

@Composable
private fun ProfileAvatar(
    avatar: ImageBitmap?,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val ring = Brush.sweepGradient(listOf(accent, accent.copy(alpha = 0.38f), accent))
    Box(
        modifier = modifier.padding(start = 2.dp).size(102.dp)
            .shadow(10.dp, CircleShape, ambientColor = accent, spotColor = accent)
            .background(MaterialTheme.colorScheme.background, CircleShape)
            .padding(4.dp)
            .background(ring, CircleShape)
            .padding(3.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar != null) {
            Image(
                bitmap = avatar,
                contentDescription = "Profile avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                Icons.Outlined.Person,
                contentDescription = "Add avatar",
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProfileCount(value: Long, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(compactNumber(value), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileHighlight(icon: ImageVector, value: String, label: String) {
    Column(
        modifier = Modifier.width(82.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .padding(3.dp).background(MaterialTheme.colorScheme.background, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        Text(
            label,
            modifier = Modifier.padding(top = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileTabs(selected: ProfileTab, onSelect: (ProfileTab) -> Unit) {
    Column(modifier = Modifier.padding(top = 14.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            ProfileTab.entries.forEach { tab ->
                val icon = when (tab) {
                    ProfileTab.TOP_TITLES -> Icons.Outlined.GridOn
                    ProfileTab.STATS -> Icons.Outlined.BarChart
                    ProfileTab.HISTORY -> Icons.Outlined.History
                }
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(tab) }.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        icon,
                        contentDescription = tab.name.lowercase().replace('_', ' '),
                        tint = if (selected == tab) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.width(30.dp).height(2.dp).background(
                            if (selected == tab) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                        ),
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun TopTitleRow(
    row: List<TitleReadingStats>,
    all: List<TitleReadingStats>,
    onOpen: (Series) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        row.forEach { title ->
            val rank = all.indexOfFirst { it.series.id == title.series.id } + 1
            Box(
                modifier = Modifier.weight(1f).aspectRatio(0.72f).clip(RoundedCornerShape(4.dp))
                    .clickable { onOpen(title.series) },
            ) {
                ProviderCover(title.series, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(64.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f)))),
                )
                Text(
                    title.series.title,
                    modifier = Modifier.align(Alignment.BottomStart).padding(7.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "#$rank",
                    modifier = Modifier.align(Alignment.TopStart).padding(5.dp)
                        .background(Color.Black.copy(alpha = 0.58f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun ProfileStats(state: AppUiState) {
    val stats = state.readingStats
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStatCard("Today", formatReadingDuration(stats.summary.todayActiveMillis), Modifier.weight(1f))
            ProfileStatCard("Current streak", "${stats.summary.currentStreak} days", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStatCard("Active time", formatReadingDuration(stats.summary.totalActiveMillis), Modifier.weight(1f))
            ProfileStatCard("Unique pages", stats.summary.totalUniquePages.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStatCard("Completed chapters", stats.chaptersRead.toString(), Modifier.weight(1f))
            ProfileStatCard("Longest streak", "${stats.summary.longestStreak} days", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStatCard("Downloaded titles", state.downloadedSeriesIds.size.toString(), Modifier.weight(1f))
            ProfileStatCard("Offline storage", formatBytes(state.totalDownloadStorage), Modifier.weight(1f))
        }
        Text("Last 7 days", modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        ProfileWeek(state)
        Text(
            "Time counts active reading only. Pages and chapters are counted once.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileWeek(state: AppUiState) {
    val byDate = state.readingStats.days.associateBy { it.date }
    val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val values = days.map { byDate[it]?.activeReadingMillis ?: 0L }
    val maximum = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Row(modifier = Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEachIndexed { index, day ->
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight((values[index].toFloat() / maximum).coerceAtLeast(0.04f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (values[index] > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
                Text(
                    day.dayOfWeek.name.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProfileHistoryRow(entry: ReadingHistoryEntry, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProviderCover(entry.series, Modifier.width(48.dp).height(66.dp).clip(RoundedCornerShape(5.dp)))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(entry.series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                entry.chapter.displayLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                PROFILE_DATE_FORMAT.format(entry.openedAt.atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = "Remove from history", modifier = Modifier.size(17.dp))
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileEmpty(message: String) {
    Text(
        message,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

private fun readingSince(state: AppUiState): String? {
    val started = state.reading.startedAt.values.minOrNull() ?: return null
    val date = Instant.ofEpochMilli(started).atZone(ZoneId.systemDefault()).toLocalDate()
    return "Reading since ${date.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))}"
}

private fun compactNumber(value: Long): String = when {
    value >= 1_000_000_000L -> "${(value / 100_000_000L).toDouble().roundToInt() / 10.0}B"
    value >= 1_000_000L -> "${(value / 100_000L).toDouble().roundToInt() / 10.0}M"
    value >= 1_000L -> "${(value / 100L).toDouble().roundToInt() / 10.0}K"
    else -> value.toString()
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "${(bytes / 10_000_000L).toDouble().roundToInt() / 100.0} GB"
    bytes >= 1_000_000L -> "${(bytes / 10_000L).toDouble().roundToInt() / 100.0} MB"
    bytes >= 1_000L -> "${bytes / 1_000L} KB"
    else -> "$bytes B"
}

private val PROFILE_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
