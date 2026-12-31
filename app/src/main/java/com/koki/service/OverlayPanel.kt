package com.koki.service

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacterState
import com.koki.data.local.Task
import com.koki.ui.components.GlassIconButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiMiniButton
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.theme.Koki
import com.koki.util.TimeFormat
import kotlinx.coroutines.flow.MutableStateFlow

/** Floating glass task panel shown when the companion is tapped. */
@Composable
fun KokiOverlayPanel(
    tasks: List<Task>,
    now: Long,
    cardWidth: Dp,
    onDone: (Task) -> Unit,
    onSnooze: (Task) -> Unit,
    onOpen: (Long?) -> Unit,
    onClose: () -> Unit
) {
    val p = Koki.palette
    androidx.compose.material3.Surface(
        modifier = Modifier.width(cardWidth),
        shape = RoundedCornerShape(28.dp),
        color = p.backgroundAlt,
        tonalElevation = 0.dp,
        shadowElevation = 18.dp
    ) {
        Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KokiMark(size = 30.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "KOKI",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.ink,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (tasks.isEmpty()) "All clear" else if (tasks.size == 1) "1 task waiting" else "${tasks.size} tasks waiting",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close task panel",
                onClick = onClose,
                size = 32.dp
            )
        }
        Spacer(Modifier.height(12.dp))
        if (tasks.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KokiAvatar(state = KokiCharacterState.HAPPY, size = 52.dp, intensity = 0.7f)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Nothing due. Enjoy the quiet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkMuted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.take(4).forEach { task ->
                    OverlayTaskRow(task = task, now = now, onDone = { onDone(task) }, onSnooze = { onSnooze(task) })
                }
                if (tasks.size > 4) {
                    Text(
                        "+ ${tasks.size - 4} more in Koki",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        KokiPrimaryButton(
            text = "Open Koki",
            onClick = { onOpen(tasks.firstOrNull()?.id) },
            modifier = Modifier.fillMaxWidth()
        )
        }
    }
}

@Composable
private fun OverlayTaskRow(task: Task, now: Long, onDone: () -> Unit, onSnooze: () -> Unit) {
    val p = Koki.palette
    val overdue = task.dueAt < now
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.fieldFill)
            .border(1.dp, p.fieldBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            task.title,
            style = MaterialTheme.typography.titleSmall,
            color = p.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "${TimeFormat.relative(task.dueAt, now)} · ${TimeFormat.time(task.dueAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (overdue) p.danger else p.inkMuted
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KokiMiniButton(text = "Snooze ${TimeFormat.duration(task.snoozeMinutes)}", onClick = onSnooze, modifier = Modifier.weight(1f))
            KokiMiniButton(text = "Done", onClick = onDone, filled = true, modifier = Modifier.weight(1f))
        }
    }
}

/** Compose state holder for overlay list; keeps the service file readable. */
internal class OverlayState {
    val tasks = MutableStateFlow<List<Task>>(emptyList())
}
