package com.example.todoapp

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.todoapp.data.Priority
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.data.TodoDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 在真机/模拟器上验证 Room 的读写与 Flow 观察。 */
@RunWith(AndroidJUnit4::class)
class TodoDatabaseTest {

    private lateinit var database: TodoDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndReadTodo() = runTest {
        val dao = database.todoDao()
        val id = dao.insert(
            Todo(
                title = "买菜",
                note = "晚上",
                priority = Priority.HIGH,
                dueDate = 1_700_000_000_000L
            )
        )

        val saved = dao.findById(id)
        assertNotNull(saved)
        assertEquals("买菜", saved!!.title)
        assertEquals("晚上", saved.note)
        assertEquals(Priority.HIGH, saved.priority)
        assertEquals(1_700_000_000_000L, saved.dueDate!!)
    }

    @Test
    fun categoryAndPeriodDatePersist() = runTest {
        val dao = database.todoDao()
        val id = dao.insert(
            Todo(
                title = "月度复盘",
                category = TaskCategory.MONTHLY,
                periodDate = 1_700_000_000_000L
            )
        )

        val saved = dao.findById(id)!!
        assertEquals(TaskCategory.MONTHLY, saved.category)
        assertEquals(1_700_000_000_000L, saved.periodDate!!)
    }

    @Test
    fun updateAndDeleteTodo() = runTest {
        val dao = database.todoDao()
        val id = dao.insert(Todo(title = "原始"))
        val original = dao.findById(id)!!

        dao.update(original.copy(title = "修改后", isDone = true))
        val updated = dao.findById(id)!!
        assertEquals("修改后", updated.title)
        assertTrue(updated.isDone)

        dao.delete(updated)
        assertEquals(null, dao.findById(id))
    }

    @Test
    fun observeAllReflectsInsertedRows() = runTest {
        val dao = database.todoDao()
        dao.insert(Todo(title = "A"))
        dao.insert(Todo(title = "B"))

        assertEquals(2, dao.observeAll().first().size)
    }
}
