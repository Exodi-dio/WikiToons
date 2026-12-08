package app.wikitoons.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun ReaderScrubber(
    page: Int,
    pageCount: Int,
    onPage: (Int) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    contentColor: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val maximumHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.60f).coerceAtMost(600.dp)
    val targetHeight = (96 + pageCount * 24).dp.coerceIn(180.dp, maximumHeight.coerceAtLeast(180.dp))
    Surface(
        modifier = modifier.width(48.dp).height(targetHeight),
        shape = CircleShape,
        color = background.copy(alpha = 0.84f),
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${page + 1}", style = MaterialTheme.typography.labelMedium)
            BoxWithConstraints(
                modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
                val fraction = if (pageCount <= 1) 0f else page.toFloat() / (pageCount - 1)
                val density = LocalDensity.current
                Canvas(
                    modifier = Modifier.fillMaxHeight().fillMaxWidth().pointerInput(pageCount) {
                        fun update(y: Float) {
                            val target = ((y / heightPx).coerceIn(0f, 1f) * (pageCount - 1)).roundToInt()
                            onPage(target)
                        }
                        detectTapGestures { offset -> update(offset.y) }
                        detectDragGestures(
                            onDragStart = { offset ->
                                onScrubbingChanged(true)
                                update(offset.y)
                            },
                            onDrag = { change, _ -> update(change.position.y) },
                            onDragCancel = { onScrubbingChanged(false) },
                            onDragEnd = { onScrubbingChanged(false) },
                        )
                    },
                ) {
                    val centerX = size.width / 2
                    val dotCount = pageCount.coerceAtMost(36)
                    repeat(dotCount) { index ->
                        val dotFraction = if (dotCount == 1) 0f else index.toFloat() / (dotCount - 1)
                        drawCircle(
                            color = contentColor.copy(alpha = if (index == page) 0.95f else 0.48f),
                            radius = with(density) { if (index == page) 3.dp.toPx() else 2.dp.toPx() },
                            center = Offset(centerX, size.height * dotFraction),
                        )
                    }
                    val y = size.height * fraction
                    drawLine(
                        color = contentColor,
                        start = Offset(centerX - with(density) { 15.dp.toPx() }, y),
                        end = Offset(centerX + with(density) { 15.dp.toPx() }, y),
                        strokeWidth = with(density) { 3.dp.toPx() },
                        cap = StrokeCap.Round,
                    )
                }
            }
            Text("$pageCount", style = MaterialTheme.typography.labelMedium)
        }
    }
}
