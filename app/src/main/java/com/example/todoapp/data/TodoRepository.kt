package com.example.todoapp.data

import kotlinx.coroutines.flow.Flow

/** 数据访问仓库：隔离 UI 层与具体的数据源（Room）。 */
class TodoRepository(private val dao: TodoDao) {

    fun observeAll(): Flow<List<Todo>> = dao.observeAll()

    suspend fun findById(id: Long): Todo? = dao.findById(id)

    suspend fun insert(todo: Todo): Long = dao.insert(todo)

    suspend fun update(todo: Todo) = dao.update(todo)

    suspend fun delete(todo: Todo) = dao.delete(todo)

    suspend fun toggleDone(todo: Todo) {
        dao.update(todo.copy(isDone = !todo.isDone))
    }
}
