package com.example.todoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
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
 *
 * 分类是互斥的一等筛选维度：任意时刻 only one category 可见，
 * 状态筛选与关键词搜索在该分类内进一步收窄，三类任务互不混淆。
 */
class TodoViewModel(private val repository: TodoRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(StatusFilter.ALL)
    private val selectedCategory = MutableStateFlow(TaskCategory.WEEKLY)

    /** 数据库中的全部任务（已按未完成/优先级/截止日期排序）。 */
    val allTodos: StateFlow<List<Todo>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** 应用了分类 + 状态筛选 + 关键词搜索后的任务列表。 */
    val visibleTodos: StateFlow<List<Todo>> = combine(
        allTodos, selectedCategory, searchQuery, statusFilter
    ) { todos, category, query, filter ->
        val keyword = query.trim()
        todos.filter { todo ->
            val matchesCategory = todo.category == category
            val matchesStatus = when (filter) {
                StatusFilter.ALL -> true
                StatusFilter.ACTIVE -> !todo.isDone
                StatusFilter.DONE -> todo.isDone
            }
            val matchesKeyword = keyword.isEmpty() ||
                todo.title.contains(keyword, ignoreCase = true) ||
                todo.note.contains(keyword, ignoreCase = true)
            matchesCategory && matchesStatus && matchesKeyword
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /**
     * 按周期时间分组后的任务列表，组间按时间正序、组内沿用 visibleTodos 的排序。
     * 由于 visibleTodos 已按分类互斥筛选，这里用当前分类决定分组方式。
     */
    val groupedTodos: StateFlow<List<TodoGroup>> = combine(
        visibleTodos, selectedCategory
    ) { todos, category -> groupTodosByPeriod(todos, category) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val currentQuery: StateFlow<String> = searchQuery
    val currentFilter: StateFlow<StatusFilter> = statusFilter
    val currentCategory: StateFlow<TaskCategory> = selectedCategory

    // 以下三组状态均为纯 UI 状态，仅存于内存，不写入数据库、不改动 Todo 实体。
    // 因此折叠、勾选、导出全程不会影响已保存任务数据与完成状态。

    /** 已折叠分组的 key 集合（key 带分类前缀，跨分类不串扰）。 */
    private val collapsedGroupKeys = MutableStateFlow<Set<String>>(emptySet())
    val currentCollapsedGroups: StateFlow<Set<String>> = collapsedGroupKeys

    /** 多选导出模式：开启时卡片用于勾选，不触发完成状态切换或进入编辑。 */
    private val selectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = selectionMode

    /** 当前勾选的任务 id 集合。 */
    private val selectedTodoIds = MutableStateFlow<Set<Long>>(emptySet())
    val currentSelectedIds: StateFlow<Set<Long>> = selectedTodoIds

    /** 切换分组折叠状态。 */
    fun toggleGroupCollapsed(key: String) {
        val current = collapsedGroupKeys.value
        collapsedGroupKeys.value = if (key in current) current - key else current + key
    }

    /** 展开全部分组。 */
    fun expandAllGroups() {
        collapsedGroupKeys.value = emptySet()
    }

    /** 进入多选模式，并清空上一次的勾选。 */
    fun enterSelectionMode() {
        selectionMode.value = true
        selectedTodoIds.value = emptySet()
    }

    /** 退出多选模式，同时清空勾选。 */
    fun exitSelectionMode() {
        selectionMode.value = false
        selectedTodoIds.value = emptySet()
    }

    /** 勾选/取消勾选单个任务，只改内存集合，不触碰任务数据。 */
    fun toggleSelectedTodo(id: Long) {
        val current = selectedTodoIds.value
        selectedTodoIds.value = if (id in current) current - id else current + id
    }

    /** 勾选当前筛选结果中的全部任务。 */
    fun selectAllVisible() {
        selectedTodoIds.value = visibleTodos.value.map { it.id }.toSet()
    }

    /** 清空勾选但保持多选模式。 */
    fun clearSelection() {
        selectedTodoIds.value = emptySet()
    }

    /**
     * 读取勾选任务的快照供导出使用。
     * 从全量任务按 id 取，因此即使筛选条件变化也不会漏掉已勾选任务；
     * 全程只读，不修改任何任务字段或状态。
     */
    fun getSelectedTodos(): List<Todo> {
        val ids = selectedTodoIds.value
        if (ids.isEmpty()) return emptyList()
        return allTodos.value.filter { it.id in ids }
    }

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun setStatusFilter(value: StatusFilter) {
        statusFilter.value = value
    }

    /** 切换分类时清空搜索与状态筛选，避免跨类残留筛选条件导致「看不见任务」。 */
    fun setCategory(value: TaskCategory) {
        if (selectedCategory.value == value) return
        selectedCategory.value = value
        searchQuery.value = ""
        statusFilter.value = StatusFilter.ALL
        // 勾选仅对原分类有效，切换分类时退出多选模式，防止跨类误导出。
        exitSelectionMode()
    }

    fun clearFilters() {
        searchQuery.value = ""
        statusFilter.value = StatusFilter.ALL
    }

    fun addTodo(
        title: String,
        note: String,
        priority: Priority,
        dueDate: Long?,
        category: TaskCategory = selectedCategory.value,
        periodDate: Long? = null,
        isDone: Boolean = false
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insert(
                Todo(
                    title = title.trim(),
                    note = note.trim(),
                    priority = priority,
                    dueDate = dueDate,
                    category = category,
                    periodDate = periodDate,
                    isDone = isDone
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
        dueDate: Long?,
        category: TaskCategory = selectedCategory.value,
        periodDate: Long? = null,
        isDone: Boolean? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val existing = repository.findById(id) ?: return@launch
            repository.update(
                existing.copy(
                    title = title.trim(),
                    note = note.trim(),
                    priority = priority,
                    dueDate = dueDate,
                    category = category,
                    periodDate = periodDate,
                    isDone = isDone ?: existing.isDone
                )
            )
        }
    }

    fun deleteTodo(todo: Todo) {
        // 同步移除勾选 id，避免已删除任务残留在导出候选中。
        selectedTodoIds.value = selectedTodoIds.value - todo.id
        viewModelScope.launch { repository.delete(todo) }
    }

    fun deleteTodoById(id: Long) {
        selectedTodoIds.value = selectedTodoIds.value - id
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
