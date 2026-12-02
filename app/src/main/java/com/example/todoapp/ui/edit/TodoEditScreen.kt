package com.example.todoapp.ui.edit

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.ui.NEW_TODO_ID
import com.example.todoapp.ui.TodoViewModel
import com.example.todoapp.util.formatDueDate
import com.example.todoapp.util.formatPeriodDate

/** 新增 / 编辑任务页。todoId 为 NEW_TODO_ID 时表示新增。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoEditScreen(
    todoId: Long,
    viewModel: TodoViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // 新增任务默认归属当前列表选中的分类，编辑任务则在加载后覆盖为原分类。
    val initialCategory by viewModel.currentCategory.collectAsState()

    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    var priority by remember { mutableStateOf(Priority.MEDIUM) }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var periodDate by remember { mutableStateOf<Long?>(null) }
    var isDone by remember { mutableStateOf(false) }
    // null 表示不弹日期对话框；否则记录正在编辑哪个日期字段。
    var dateField by remember { mutableStateOf<DateField?>(null) }
    var isLoaded by remember { mutableStateOf(todoId == NEW_TODO_ID) }

    LaunchedEffect(todoId) {
        if (todoId != NEW_TODO_ID) {
            viewModel.findTodo(todoId)?.let { todo ->
                title = todo.title
                note = todo.note
                category = todo.category
                priority = todo.priority
                dueDate = todo.dueDate
                periodDate = todo.periodDate
                isDone = todo.isDone
            }
            isLoaded = true
        }
    }

    val dueDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = dueDate ?: System.currentTimeMillis()
    )
    val periodDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = periodDate ?: System.currentTimeMillis()
    )

    if (dateField != null) {
        val pickerState = if (dateField == DateField.DUE) {
            dueDatePickerState
        } else {
            periodDatePickerState
        }
        DatePickerDialog(
            onDismissRequest = { dateField = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = pickerState.selectedDateMillis
                        when (dateField) {
                            DateField.DUE -> dueDate = selected
                            DateField.PERIOD -> periodDate = selected
                            null -> Unit
                        }
                        dateField = null
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { dateField = null }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (todoId == NEW_TODO_ID) "新增${category.displayName}" else "编辑${category.displayName}"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        if (!isLoaded) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("任务标题（必填）") },
                    singleLine = true,
                    isError = title.isBlank(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("内容") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("任务分类", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                Text("优先级", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { option ->
                        FilterChip(
                            selected = priority == option,
                            onClick = { priority = option },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "周期时间：${periodDate?.let { formatPeriodDate(it, category) } ?: "未设置"}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { dateField = DateField.PERIOD }) { Text("选择") }
                    if (periodDate != null) {
                        TextButton(onClick = { periodDate = null }) { Text("清除") }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "截止日期：${dueDate?.let { formatDueDate(it) } ?: "未设置"}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { dateField = DateField.DUE }) { Text("选择") }
                    if (dueDate != null) {
                        TextButton(onClick = { dueDate = null }) { Text("清除") }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDone, onCheckedChange = { isDone = it })
                    Text("标记为已完成")
                }

                Button(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "请输入任务标题", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (todoId == NEW_TODO_ID) {
                            viewModel.addTodo(
                                title = title,
                                note = note,
                                priority = priority,
                                dueDate = dueDate,
                                category = category,
                                periodDate = periodDate,
                                isDone = isDone
                            )
                        } else {
                            viewModel.updateTodo(
                                id = todoId,
                                title = title,
                                note = note,
                                priority = priority,
                                dueDate = dueDate,
                                category = category,
                                periodDate = periodDate,
                                isDone = isDone
                            )
                        }
                        // 若任务被改到其它分类，同步切换列表，避免保存后「找不到」任务。
                        viewModel.setCategory(category)
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("保存") }

                if (todoId != NEW_TODO_ID) {
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteTodoById(todoId)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("删除任务") }
                }
            }
        }
    }
}

private enum class DateField { DUE, PERIOD }
