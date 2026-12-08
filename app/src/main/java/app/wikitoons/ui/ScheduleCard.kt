package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.ui.graphics.Color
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
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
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
                    CountdownUnit(remaining.toDays().toString(), "days", SchedulePalette.Lavender, Modifier.weight(1f))
                    CountdownUnit((remaining.toHours() % 24).padUnit(), "hours", SchedulePalette.Mint, Modifier.weight(1f))
                    CountdownUnit((remaining.toMinutes() % 60).padUnit(), "min", SchedulePalette.Amber, Modifier.weight(1f))
                    CountdownUnit((remaining.seconds % 60).padUnit(), "sec", SchedulePalette.Rose, Modifier.weight(1f))
                }
                Text(
                    NEXT_DATE_FORMAT.format(next.atZone(ZoneId.systemDefault())),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = SchedulePalette.Lavender.content(LocalAppDarkTheme.current),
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
    palette: SchedulePalette,
    modifier: Modifier = Modifier,
) {
    val dark = LocalAppDarkTheme.current
    Surface(shape = RoundedCornerShape(14.dp), color = palette.container(dark), modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = palette.content(dark),
                maxLines = 1,
            )
            Text(
                label,
                modifier = Modifier.padding(top = 1.dp),
                style = MaterialTheme.typography.labelMedium,
                color = palette.content(dark).copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
private fun ScheduleBadge(label: String) {
    Surface(
        shape = CircleShape,
        color = SchedulePalette.Amber.container(LocalAppDarkTheme.current),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = SchedulePalette.Amber.content(LocalAppDarkTheme.current),
        )
    }
}

private enum class SchedulePalette(
    private val lightContainer: Color,
    private val darkContainer: Color,
    private val lightContent: Color,
    private val darkContent: Color,
) {
    Lavender(Color(0xFFEFE9FF), Color(0xFF302A42), Color(0xFF5B467E), Color(0xFFD8CCFF)),
    Mint(Color(0xFFE2F3EE), Color(0xFF203A36), Color(0xFF34675C), Color(0xFFAFE3D5)),
    Amber(Color(0xFFFFF0DF), Color(0xFF403326), Color(0xFF805B33), Color(0xFFFFD6A3)),
    Rose(Color(0xFFFBE8EC), Color(0xFF402A31), Color(0xFF7B4955), Color(0xFFF3C2CE));

    fun container(dark: Boolean) = if (dark) darkContainer else lightContainer
    fun content(dark: Boolean) = if (dark) darkContent else lightContent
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
