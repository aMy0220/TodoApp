package com.example.todoapp

import com.example.todoapp.data.Priority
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
    }

    @Test
    fun addTodo_blankTitleIsIgnored() = runTest(dispatcher) {
        viewModel.addTodo("   ", "", Priority.MEDIUM, null)
        advanceUntilIdle()
        assertTrue(dao.items.value.isEmpty())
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
    fun updateTodo_keepsIdAndCreatedAt() = runTest(dispatcher) {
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
