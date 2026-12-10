package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.wikitoons.core.chapter.ChapterSchedule
import app.wikitoons.core.chapter.PublicationStatus
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ScheduleCard(schedule: ChapterSchedule, modifier: Modifier = Modifier) {
    var now by remember(schedule.nextReleaseAt) { mutableStateOf(Instant.now()) }
    LaunchedEffect(schedule.nextReleaseAt) {
        if (schedule.nextReleaseAt == null) return@LaunchedEffect
        while (true) {
            delay(1_000)
            now = Instant.now()
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("Release schedule", style = MaterialTheme.typography.titleMedium)
                    Text(
                        schedule.statusLabel(),
                        modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (schedule.nextReleaseAt != null) {
                    ScheduleBadge(if (schedule.estimated) "Estimated" else "Confirmed")
                }
            }

            val next = schedule.nextReleaseAt
            if (next != null) {
                Text(
                    "Next chapter",
                    modifier = Modifier.padding(top = 18.dp, bottom = 9.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
                val remaining = Duration.between(now, next).coercePositive()
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CountdownUnit(remaining.toDays().toString(), "days", Modifier.weight(1f))
                    CountdownUnit((remaining.toHours() % 24).padUnit(), "hours", Modifier.weight(1f))
                    CountdownUnit((remaining.toMinutes() % 60).padUnit(), "min", Modifier.weight(1f))
                    CountdownUnit((remaining.seconds % 60).padUnit(), "sec", Modifier.weight(1f))
                }
                Text(
                    NEXT_DATE_FORMAT.format(next.atZone(ZoneId.systemDefault())),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            val cadence = schedule.cadence
            if (cadence != null) {
                Text(
                    "About every ${cadence.displayInterval()} · based on recent releases",
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (next == null) {
                Text(
                    schedule.emptyMessage(),
                    modifier = Modifier.padding(top = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (next == null && cadence != null) {
                Text(
                    "No reliable upcoming release window",
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CountdownUnit(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                label,
                modifier = Modifier.padding(top = 1.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScheduleBadge(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun ChapterSchedule.statusLabel(): String = when (status) {
    PublicationStatus.RELEASING -> "Ongoing"
    PublicationStatus.COMPLETED -> "Completed"
    PublicationStatus.HIATUS -> "On hiatus"
    PublicationStatus.CANCELLED -> "Cancelled"
    PublicationStatus.UPCOMING -> "Upcoming"
    PublicationStatus.UNKNOWN -> "Status unknown"
}

private fun ChapterSchedule.emptyMessage(): String = when (status) {
    PublicationStatus.COMPLETED -> "This series has finished publishing"
    PublicationStatus.HIATUS -> "No countdown while this series is on hiatus"
    PublicationStatus.CANCELLED -> "No further chapters are scheduled"
    PublicationStatus.UPCOMING -> "The first release date has not been announced"
    else -> "Not enough recent release data for a schedule"
}

private fun Duration.displayInterval(): String {
    val days = toDays()
    if (days >= 1) return if (days == 1L) "day" else "$days days"
    val hours = toHours().coerceAtLeast(1)
    return if (hours == 1L) "hour" else "$hours hours"
}

private fun Duration.coercePositive(): Duration = if (isNegative) Duration.ZERO else this
private fun Long.padUnit(): String = toString().padStart(2, '0')

private val NEXT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.ROOT)
