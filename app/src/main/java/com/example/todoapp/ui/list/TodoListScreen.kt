package com.example.todoapp.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.ui.StatusFilter
import com.example.todoapp.ui.TodoGroup
import com.example.todoapp.ui.TodoViewModel

/** 主列表页：分类切换、搜索、状态筛选、任务卡片、新增入口。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoListScreen(
    viewModel: TodoViewModel,
    onAddTodo: () -> Unit,
    onEditTodo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val todos by viewModel.visibleTodos.collectAsState()
    val groups by viewModel.groupedTodos.collectAsState()
    val query by viewModel.currentQuery.collectAsState()
    val filter by viewModel.currentFilter.collectAsState()
    val category by viewModel.currentCategory.collectAsState()
    var searchVisible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${category.displayName}（${todos.size}）") },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }) {
                        Icon(Icons.Default.Search, contentDescription = "搜索")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTodo) {
                Icon(Icons.Default.Add, contentDescription = "新增${category.displayName}")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .padding(paddingValues)
                .fillMaxSize()
                // 大屏/横屏时限制最大宽度，内容居中，避免拉伸过宽。
                .widthIn(max = 600.dp)
        ) {
            CategoryTabs(
                current = category,
                onChange = viewModel::setCategory
            )

            if (searchVisible) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::setSearchQuery,
                    label = { Text("搜索当前分类的标题或内容") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "清空搜索")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            StatusFilterChips(
                current = filter,
                onChange = viewModel::setStatusFilter
            )

            if (todos.isEmpty()) {
                EmptyState(category = category)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp // 给 FAB 留出空间，避免最后一项被遮挡
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groups.forEach { group ->
                        item(key = "header_${group.key}") {
                            GroupHeader(group = group)
                        }
                        items(items = group.todos, key = { it.id }) { todo ->
                            TodoItemCard(
                                todo = todo,
                                onToggleDone = { viewModel.toggleDone(todo) },
                                onEdit = { onEditTodo(todo.id) },
                                onDelete = { viewModel.deleteTodo(todo) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 周 / 月 / 年三分类互斥切换，选中项高亮。 */
@Composable
private fun CategoryTabs(
    current: TaskCategory,
    onChange: (TaskCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    TabRow(
        selectedTabIndex = current.ordinal,
        modifier = modifier.fillMaxWidth()
    ) {
        TaskCategory.entries.forEach { category ->
            Tab(
                selected = current == category,
                onClick = { onChange(category) },
                text = { Text(category.displayName) }
            )
        }
    }
}

/** 分组头：显示周期范围（如自然周/月份/年份）与该组任务数量。 */
@Composable
private fun GroupHeader(group: TodoGroup, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "${group.todos.size} 项",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun StatusFilterChips(
    current: StatusFilter,
    onChange: (StatusFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusFilter.entries.forEach { filter ->
            FilterChip(
                selected = current == filter,
                onClick = { onChange(filter) },
                label = { Text(filter.displayName) }
            )
        }
    }
}

@Composable
private fun EmptyState(category: TaskCategory, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "暂无${category.displayName}，点击右下角 + 添加吧",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
