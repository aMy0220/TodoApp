package com.example.todoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.Priority
import com.example.todoapp.data.Todo
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 状态筛选条件。 */
enum class StatusFilter(val displayName: String) {
    ALL("全部"),
    ACTIVE("未完成"),
    DONE("已完成")
}

/**
 * 持有任务列表与筛选条件，UI 只订阅 StateFlow，不直接访问数据库。
 */
class TodoViewModel(private val repository: TodoRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(StatusFilter.ALL)

    /** 数据库中的全部任务（已按未完成/优先级/截止日期排序）。 */
    val allTodos: StateFlow<List<Todo>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** 应用了状态筛选 + 关键词搜索后的任务列表。 */
    val visibleTodos: StateFlow<List<Todo>> = combine(
        allTodos, searchQuery, statusFilter
    ) { todos, query, filter ->
        val keyword = query.trim()
        todos.filter { todo ->
            val matchesStatus = when (filter) {
                StatusFilter.ALL -> true
                StatusFilter.ACTIVE -> !todo.isDone
                StatusFilter.DONE -> todo.isDone
            }
            val matchesKeyword = keyword.isEmpty() ||
                todo.title.contains(keyword, ignoreCase = true) ||
                todo.note.contains(keyword, ignoreCase = true)
            matchesStatus && matchesKeyword
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val currentQuery: StateFlow<String> = searchQuery
    val currentFilter: StateFlow<StatusFilter> = statusFilter

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun setStatusFilter(value: StatusFilter) {
        statusFilter.value = value
    }

    fun clearFilters() {
        searchQuery.value = ""
        statusFilter.value = StatusFilter.ALL
    }

    fun addTodo(title: String, note: String, priority: Priority, dueDate: Long?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insert(
                Todo(
                    title = title.trim(),
                    note = note.trim(),
                    priority = priority,
                    dueDate = dueDate
                )
            )
        }
    }

    suspend fun findTodo(id: Long): Todo? = repository.findById(id)

    fun updateTodo(
        id: Long,
        title: String,
        note: String,
        priority: Priority,
        dueDate: Long?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val existing = repository.findById(id) ?: return@launch
            repository.update(
                existing.copy(
                    title = title.trim(),
                    note = note.trim(),
                    priority = priority,
                    dueDate = dueDate
                )
            )
        }
    }

    fun deleteTodo(todo: Todo) {
        viewModelScope.launch { repository.delete(todo) }
    }

    fun deleteTodoById(id: Long) {
        viewModelScope.launch {
            repository.findById(id)?.let { repository.delete(it) }
        }
    }

    fun toggleDone(todo: Todo) {
        viewModelScope.launch { repository.toggleDone(todo) }
    }

    companion object {
        fun factory(repository: TodoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(TodoViewModel::class.java)) {
                        "Unknown ViewModel class: $modelClass"
                    }
                    return TodoViewModel(repository) as T
                }
            }
    }
}
