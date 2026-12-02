package com.example.todoapp.ui.list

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.ui.theme.CategoryMonthlyColor
import com.example.todoapp.ui.theme.CategoryWeeklyColor
import com.example.todoapp.ui.theme.CategoryYearlyColor
import com.example.todoapp.ui.theme.PriorityHighColor
import com.example.todoapp.ui.theme.PriorityLowColor
import com.example.todoapp.ui.theme.PriorityMediumColor
import com.example.todoapp.util.formatDueDate
import com.example.todoapp.util.formatPeriodDate
import com.example.todoapp.util.isOverdue

/**
 * 单条任务卡片。
 * 普通模式：点击卡片进入编辑，点复选框切换完成状态，点垃圾桶删除。
 * 多选模式：点击卡片或复选框仅切换「导出勾选」，不改动任务数据与完成状态。
 */
@Composable
fun TodoItemCard(
    todo: Todo,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelected: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        onClick = if (selectionMode) onToggleSelected else onEdit,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                selectionMode && selected -> MaterialTheme.colorScheme.primaryContainer
                todo.isDone -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = if (selectionMode) selected else todo.isDone,
                onCheckedChange = {
                    if (selectionMode) onToggleSelected() else onToggleDone()
                },
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.width(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (todo.isDone) TextDecoration.LineThrough else null,
                    color = if (todo.isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                if (todo.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = todo.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(todo.category)
                    PriorityBadge(todo.priority)
                    todo.periodDate?.let { periodDate ->
                        Text(
                            text = formatPeriodDate(periodDate, todo.category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                todo.dueDate?.let { dueDate ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "截止 ${formatDueDate(dueDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue(dueDate, todo.isDone)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // 多选模式下隐藏删除按钮，避免勾选导出时误删任务。
            if (!selectionMode) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除任务",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBadge(category: TaskCategory) {
    val color: Color = when (category) {
        TaskCategory.WEEKLY -> CategoryWeeklyColor
        TaskCategory.MONTHLY -> CategoryMonthlyColor
        TaskCategory.YEARLY -> CategoryYearlyColor
    }
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PriorityBadge(priority: Priority) {
    val color: Color = when (priority) {
        Priority.HIGH -> PriorityHighColor
        Priority.MEDIUM -> PriorityMediumColor
        Priority.LOW -> PriorityLowColor
    }
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = "优先级：${priority.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
