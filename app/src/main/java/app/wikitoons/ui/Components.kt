package app.wikitoons.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.R
import app.wikitoons.core.model.Score
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import java.util.Locale

@Composable
internal fun BrandHeader(
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(
                if (LocalAppDarkTheme.current) R.drawable.brand_lockup_white else R.drawable.brand_lockup_black,
            ),
            contentDescription = "WikiToons",
            modifier = Modifier.width(138.dp).height(38.dp),
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (onSearch != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                IconButton(onClick = onSearch, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

@Composable
internal fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(21.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
internal fun TitleGridRow(
    row: List<Series>,
    columns: Int,
    isSaved: (Series) -> Boolean,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    showSave: Boolean = false,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        row.forEach { series ->
            SeriesCard(
                series = series,
                saved = isSaved(series),
                onOpen = { onOpen(series) },
                onToggleSave = { onToggleSave(series) },
                modifier = Modifier.weight(1f),
                showSave = showSave,
            )
        }
        repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(9.dp))
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (trailing != null) {
            Text(
                trailing,
                modifier = if (onClick != null) {
                    Modifier.clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 3.dp)
                } else {
                    Modifier
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun FilterPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clip(CircleShape).animateContentSize().clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
internal fun GenreTag(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
internal fun SaveIconButton(
    saved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCover: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "save press")
    val container by animateColorAsState(
        targetValue = when {
            saved -> MaterialTheme.colorScheme.primary
            onCover -> Color.Black.copy(alpha = 0.48f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "save icon container",
    )
    val content = when {
        saved -> MaterialTheme.colorScheme.onPrimary
        onCover -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier.size(40.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(40.dp), interactionSource = interactionSource) {
            Crossfade(targetState = saved, label = "save icon") { isSaved ->
                Icon(
                    if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove from library" else "Save to library",
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun SeriesCard(
    series: Series,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    showSave: Boolean = false,
    rank: Int? = null,
) {
    Column(modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            ProviderCover(series, Modifier.fillMaxSize())
            if (rank != null) {
                RankBadge(rank, Modifier.align(Alignment.TopStart).padding(8.dp), onCover = true)
            }
            if (showSave || saved) {
                SaveIconButton(
                    saved = saved,
                    onClick = onToggleSave,
                    onCover = true,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
        }
        Text(
            series.title,
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        series.score?.let { score ->
            RatingRow(
                score = score,
                modifier = Modifier.padding(start = 2.dp, top = 3.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun RankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    onCover: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (onCover) Color.Black.copy(alpha = 0.68f) else MaterialTheme.colorScheme.primary,
        contentColor = if (onCover) Color.White else MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            "#$rank",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun RatingRow(
    score: Score,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = color,
        )
        Text(
            String.format(Locale.US, "%.1f", score.tenPoint),
            modifier = Modifier.padding(start = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
internal fun SearchResultCard(
    series: Series,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderCover(
                series,
                Modifier.width(68.dp).height(92.dp).clip(RoundedCornerShape(12.dp)),
            )
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    series.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                series.score?.let { score ->
                    RatingRow(score = score, modifier = Modifier.padding(top = 6.dp))
                }
            }
            SaveIconButton(
                saved = saved,
                onClick = onToggleSave,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
internal fun LoadingState(label: String) {
    Column(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        if (label.isNotEmpty()) {
            Text(
                label,
                modifier = Modifier.padding(top = 13.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ErrorCard(message: String, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Try again",
                modifier = Modifier.padding(top = 10.dp).clip(CircleShape).clickable(onClick = onRetry),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
internal fun EmptyState(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(if (LocalAppDarkTheme.current) R.drawable.brand_glyph_white else R.drawable.brand_glyph_black),
            contentDescription = null,
            modifier = Modifier.width(72.dp).height(72.dp),
            contentScale = ContentScale.Fit,
            alpha = 0.82f,
        )
        Text(
            title,
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.padding(top = 16.dp),
                shape = CircleShape,
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

internal val SeriesKind.displayName: String
    get() = when (this) {
        SeriesKind.MANGA -> "Manga"
        SeriesKind.MANHWA -> "Manhwa"
        SeriesKind.MANHUA -> "Manhua"
        SeriesKind.COMIC -> "Comic"
        SeriesKind.UNKNOWN -> "Series"
    }
