package com.example.todoapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

    /**
     * 观察全部任务。排序规则：
     * 1. 未完成排在已完成之前
     * 2. 高优先级优先（HIGH=2 -> 第 0 位）
     * 3. 设置了截止日期的优先，并按日期升序
     * 4. 相同条件下最新创建的在前
     *
     * 返回 Flow，数据库变化时 UI 自动刷新。
     */
    @Query(
        """
        SELECT * FROM todos
        ORDER BY
            isDone ASC,
            CASE priority WHEN 2 THEN 0 WHEN 1 THEN 1 ELSE 2 END ASC,
            CASE WHEN dueDate IS NULL THEN 1 ELSE 0 END ASC,
            dueDate ASC,
            createdAt DESC
        """
    )
    fun observeAll(): Flow<List<Todo>>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun findById(id: Long): Todo?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(todo: Todo): Long

    @Update
    suspend fun update(todo: Todo)

    @Delete
    suspend fun delete(todo: Todo)
}
