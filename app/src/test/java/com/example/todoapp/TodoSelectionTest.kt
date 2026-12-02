package com.example.todoapp

import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.data.TodoDao
import com.example.todoapp.data.TodoRepository
import com.example.todoapp.ui.TodoViewModel
import com.example.todoapp.ui.buildTodoExportText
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

/**
 * 验证折叠、勾选、导出过程只改变内存 UI 状态，
 * 不修改数据库中的任务数据、完成状态或已有保存记录。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TodoSelectionTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: InMemoryTodoDao
    private lateinit var viewModel: TodoViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = InMemoryTodoDao()
        viewModel = TodoViewModel(TodoRepository(dao))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun foldSelectAndExport_doNotChangeStoredTodos() = runTest(dispatcher) {
        // allTodos 使用 WhileSubscribed，测试里先订阅才能拿到最新快照。
        val collectJob = launch { viewModel.allTodos.collect {} }
        viewModel.addTodo(
            title = "任务A", note = "完整内容A", priority = Priority.HIGH,
            dueDate = null, category = TaskCategory.WEEKLY, periodDate = 1_700_000_000_000L
        )
        advanceUntilIdle()
        val before = dao.items.value

        viewModel.toggleGroupCollapsed("w:2026-11-23")
        viewModel.enterSelectionMode()
        viewModel.toggleSelectedTodo(before.first().id)
        val exportText = buildTodoExportText(viewModel.getSelectedTodos())
        advanceUntilIdle()

        // 任务数据、完成状态、集合顺序全部保持原样。
        assertEquals(before, dao.items.value)
        assertFalse(before.first().isDone)
        assertTrue(exportText.contains("标题：任务A"))
        assertTrue(exportText.contains("内容：完整内容A"))
        collectJob.cancel()
    }

    @Test
    fun selectingTodo_neverTogglesDoneState() = runTest(dispatcher) {
        viewModel.addTodo("任务A", "内容", Priority.MEDIUM, null)
        advanceUntilIdle()
        val before = dao.items.value
        val id = before.first().id

        viewModel.enterSelectionMode()
        viewModel.toggleSelectedTodo(id)
        viewModel.toggleSelectedTodo(id)
        viewModel.toggleSelectedTodo(id)
        advanceUntilIdle()

        assertEquals(before, dao.items.value)
        assertTrue(viewModel.currentSelectedIds.value.contains(id))
    }

    @Test
    fun switchingCategory_exitsSelectionModeAndClearsSelection() = runTest(dispatcher) {
        viewModel.addTodo("周任务", "内容", Priority.MEDIUM, null, TaskCategory.WEEKLY)
        advanceUntilIdle()
        val id = dao.items.value.first().id

        viewModel.enterSelectionMode()
        viewModel.toggleSelectedTodo(id)
        assertTrue(viewModel.currentSelectedIds.value.contains(id))

        viewModel.setCategory(TaskCategory.MONTHLY)
        advanceUntilIdle()

        assertFalse(viewModel.isSelectionMode.value)
        assertTrue(viewModel.currentSelectedIds.value.isEmpty())
    }

    @Test
    fun deletingSelectedTodo_removesIdFromSelection() = runTest(dispatcher) {
        viewModel.addTodo("任务A", "内容", Priority.MEDIUM, null)
        advanceUntilIdle()
        val todo = dao.items.value.first()

        viewModel.enterSelectionMode()
        viewModel.toggleSelectedTodo(todo.id)
        assertTrue(viewModel.currentSelectedIds.value.contains(todo.id))

        viewModel.deleteTodo(todo)
        advanceUntilIdle()

        assertTrue(viewModel.currentSelectedIds.value.isEmpty())
        assertTrue(dao.items.value.isEmpty())
    }

    @Test
    fun collapsedKeys_toggleIndependently() = runTest(dispatcher) {
        viewModel.toggleGroupCollapsed("w:2026-11-23")
        viewModel.toggleGroupCollapsed("m:2026-12")
        assertEquals(2, viewModel.currentCollapsedGroups.value.size)

        viewModel.toggleGroupCollapsed("w:2026-11-23")
        assertFalse("w:2026-11-23" in viewModel.currentCollapsedGroups.value)
        assertTrue("m:2026-12" in viewModel.currentCollapsedGroups.value)

        viewModel.expandAllGroups()
        assertTrue(viewModel.currentCollapsedGroups.value.isEmpty())
    }

    @Test
    fun getSelectedTodos_readsFullSnapshotIgnoringFilters() = runTest(dispatcher) {
        val collectJob = launch { viewModel.allTodos.collect {} }
        viewModel.addTodo("标题甲", "内容甲", Priority.MEDIUM, null, TaskCategory.WEEKLY, 1_700_000_000_000L)
        viewModel.addTodo("标题乙", "内容乙", Priority.MEDIUM, null, TaskCategory.WEEKLY, 1_700_000_000_000L)
        advanceUntilIdle()
        val id = dao.items.value.first().id

        viewModel.enterSelectionMode()
        viewModel.toggleSelectedTodo(id)
        // 改变筛选让已勾选任务不再可见，导出仍应拿到它。
        viewModel.setSearchQuery("不存在的关键词")
        advanceUntilIdle()
        assertTrue(viewModel.visibleTodos.value.isEmpty())

        val exported = viewModel.getSelectedTodos()
        assertEquals(1, exported.size)
        assertEquals("标题甲", exported.first().title)
        collectJob.cancel()
    }
}

/** 内存 Dao，仅用于本地单元测试。 */
private class InMemoryTodoDao : TodoDao {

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
