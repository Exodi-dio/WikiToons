package app.wikitoons.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun ReaderScrubber(
    page: Int,
    pageCount: Int,
    onPage: (Int) -> Unit,
    contentColor: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(48.dp).height(280.dp),
        shape = CircleShape,
        color = background.copy(alpha = 0.82f),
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
                Box(
                    modifier = Modifier.fillMaxHeight().fillMaxWidth().pointerInput(pageCount) {
                        fun update(y: Float) {
                            val target = ((y / heightPx).coerceIn(0f, 1f) * (pageCount - 1)).roundToInt()
                            onPage(target)
                        }
                        detectDragGestures(
                            onDragStart = { offset -> update(offset.y) },
                            onDrag = { change, _ -> update(change.position.y) },
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.fillMaxHeight().width(4.dp)
                            .background(contentColor.copy(alpha = 0.24f), CircleShape),
                    )
                    Surface(
                        modifier = Modifier.offset {
                            IntOffset(0, (heightPx * fraction - 8).roundToInt().coerceIn(0, (heightPx - 16).toInt()))
                        }.size(16.dp),
                        shape = CircleShape,
                        color = contentColor,
                    ) {}
                }
            }
            Text("$pageCount", style = MaterialTheme.typography.labelMedium)
        }
    }
}
