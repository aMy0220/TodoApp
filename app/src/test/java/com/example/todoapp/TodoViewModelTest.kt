package com.example.todoapp

import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.data.TodoDao
import com.example.todoapp.data.TodoRepository
import com.example.todoapp.ui.StatusFilter
import com.example.todoapp.ui.TodoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 用内存 FakeDao 验证 ViewModel 的增删改查与筛选逻辑，不依赖 Android 框架。 */
@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeTodoDao
    private lateinit var viewModel: TodoViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeTodoDao()
        viewModel = TodoViewModel(TodoRepository(dao))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addTodo_trimsFieldsAndSetsDefaults() = runTest(dispatcher) {
        viewModel.addTodo("  写报告  ", " 备注 ", Priority.HIGH, 123L)
        advanceUntilIdle()

        val todo = dao.items.value.single()
        assertEquals("写报告", todo.title)
        assertEquals("备注", todo.note)
        assertEquals(Priority.HIGH, todo.priority)
        assertEquals(123L, todo.dueDate!!)
        assertFalse(todo.isDone)
        // 默认归入当前选中的分类（初始为周任务）
        assertEquals(TaskCategory.WEEKLY, todo.category)
    }

    @Test
    fun addTodo_blankTitleIsIgnored() = runTest(dispatcher) {
        viewModel.addTodo("   ", "", Priority.MEDIUM, null)
        advanceUntilIdle()
        assertTrue(dao.items.value.isEmpty())
    }

    @Test
    fun addTodo_withExplicitCategoryAndPeriodDate() = runTest(dispatcher) {
        viewModel.addTodo(
            title = "年度规划",
            note = "Q4",
            priority = Priority.MEDIUM,
            dueDate = null,
            category = TaskCategory.YEARLY,
            periodDate = 1_700_000_000_000L
        )
        advanceUntilIdle()

        val todo = dao.items.value.single()
        assertEquals(TaskCategory.YEARLY, todo.category)
        assertEquals(1_700_000_000_000L, todo.periodDate!!)
    }

    @Test
    fun toggleDone_flipsCompletionState() = runTest(dispatcher) {
        viewModel.addTodo("任务", "", Priority.MEDIUM, null)
        advanceUntilIdle()

        val original = dao.items.value.single()
        viewModel.toggleDone(original)
        advanceUntilIdle()
        assertTrue(dao.items.value.single().isDone)

        viewModel.toggleDone(dao.items.value.single())
        advanceUntilIdle()
        assertFalse(dao.items.value.single().isDone)
    }

    @Test
    fun updateTodo_keepsIdAndCreatedAtAndCategory() = runTest(dispatcher) {
        viewModel.addTodo("旧标题", "旧备注", Priority.LOW, null)
        advanceUntilIdle()
        val original = dao.items.value.single()

        viewModel.updateTodo(original.id, "新标题", "新备注", Priority.HIGH, 999L)
        advanceUntilIdle()

        val updated = dao.items.value.single()
        assertEquals(original.id, updated.id)
        assertEquals(original.createdAt, updated.createdAt)
        assertEquals("新标题", updated.title)
        assertEquals("新备注", updated.note)
        assertEquals(Priority.HIGH, updated.priority)
        assertEquals(999L, updated.dueDate!!)
        // 未显式传入分类时保持原分类
        assertEquals(TaskCategory.WEEKLY, updated.category)
    }

    @Test
    fun updateTodo_canMoveTaskToAnotherCategory() = runTest(dispatcher) {
        viewModel.addTodo("任务", "", Priority.MEDIUM, null)
        advanceUntilIdle()
        val original = dao.items.value.single()

        viewModel.updateTodo(
            id = original.id,
            title = "任务",
            note = "",
            priority = Priority.MEDIUM,
            dueDate = null,
            category = TaskCategory.MONTHLY,
            periodDate = 123L,
            isDone = true
        )
        advanceUntilIdle()

        val updated = dao.items.value.single()
        assertEquals(TaskCategory.MONTHLY, updated.category)
        assertEquals(123L, updated.periodDate!!)
        assertTrue(updated.isDone)
    }

    @Test
    fun deleteTodo_removesTask() = runTest(dispatcher) {
        viewModel.addTodo("待删除", "", Priority.MEDIUM, null)
        advanceUntilIdle()
        viewModel.deleteTodo(dao.items.value.single())
        advanceUntilIdle()
        assertTrue(dao.items.value.isEmpty())
    }

    @Test
    fun statusFilter_showsOnlyMatchingTasks() = runTest(dispatcher) {
        // visibleTodos 使用 WhileSubscribed，必须有订阅者才会持续计算。
        backgroundScope.launch { viewModel.visibleTodos.collect { } }
        advanceUntilIdle()

        viewModel.addTodo("A", "", Priority.MEDIUM, null)
        viewModel.addTodo("B", "", Priority.MEDIUM, null)
        advanceUntilIdle()
        viewModel.toggleDone(dao.items.value.first())
        advanceUntilIdle()

        viewModel.setStatusFilter(StatusFilter.ACTIVE)
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("B", viewModel.visibleTodos.value.first().title)

        viewModel.setStatusFilter(StatusFilter.DONE)
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("A", viewModel.visibleTodos.value.first().title)

        viewModel.setStatusFilter(StatusFilter.ALL)
        advanceUntilIdle()
        assertEquals(2, viewModel.visibleTodos.value.size)
    }

    @Test
    fun keywordFilter_matchesTitleAndNoteCaseInsensitively() = runTest(dispatcher) {
        backgroundScope.launch { viewModel.visibleTodos.collect { } }
        advanceUntilIdle()

        viewModel.addTodo("Buy Milk", "去超市", Priority.MEDIUM, null)
        viewModel.addTodo("读书", "memo: 第三章", Priority.MEDIUM, null)
        advanceUntilIdle()

        viewModel.setSearchQuery("milk")
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("Buy Milk", viewModel.visibleTodos.value.first().title)

        viewModel.setSearchQuery("第三章")
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("读书", viewModel.visibleTodos.value.first().title)

        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(2, viewModel.visibleTodos.value.size)
    }

    @Test
    fun categoryFilter_isExclusiveAndResetsFiltersOnSwitch() = runTest(dispatcher) {
        backgroundScope.launch { viewModel.visibleTodos.collect { } }
        advanceUntilIdle()

        viewModel.addTodo("周任务A", "", Priority.MEDIUM, null, TaskCategory.WEEKLY)
        viewModel.addTodo("月任务A", "", Priority.MEDIUM, null, TaskCategory.MONTHLY)
        viewModel.addTodo("年任务A", "", Priority.MEDIUM, null, TaskCategory.YEARLY)
        advanceUntilIdle()

        // 默认只看周任务
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("周任务A", viewModel.visibleTodos.value.first().title)

        // 切换分类后只显示对应分类，三类互不混淆
        viewModel.setCategory(TaskCategory.MONTHLY)
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("月任务A", viewModel.visibleTodos.value.first().title)

        viewModel.setCategory(TaskCategory.YEARLY)
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals("年任务A", viewModel.visibleTodos.value.first().title)

        // 切换分类会清空状态与关键词筛选
        viewModel.setStatusFilter(StatusFilter.DONE)
        viewModel.setSearchQuery("不存在")
        advanceUntilIdle()
        assertTrue(viewModel.visibleTodos.value.isEmpty())

        viewModel.setCategory(TaskCategory.WEEKLY)
        advanceUntilIdle()
        assertEquals(1, viewModel.visibleTodos.value.size)
        assertEquals(StatusFilter.ALL, viewModel.currentFilter.value)
        assertEquals("", viewModel.currentQuery.value)
    }
}

/** 内存实现的 Dao，用于本地单元测试。 */
private class FakeTodoDao : TodoDao {

    val items = MutableStateFlow<List<Todo>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<Todo>> = items

    override suspend fun findById(id: Long): Todo? = items.value.firstOrNull { it.id == id }

    override suspend fun insert(todo: Todo): Long {
        val id = nextId++
        items.value = items.value + todo.copy(id = id)
        return id
    }

    override suspend fun update(todo: Todo) {
        items.value = items.value.map { if (it.id == todo.id) todo else it }
    }

    override suspend fun delete(todo: Todo) {
        items.value = items.value.filterNot { it.id == todo.id }
    }
}
