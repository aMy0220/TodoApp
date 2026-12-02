package com.example.todoapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 一条待办任务，对应数据库中 todos 表的一行。 */
@Entity(tableName = "todos")
data class Todo(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    /** 任务标题，不能为空（在 ViewModel / UI 层校验）。 */
    val title: String,

    /** 内容（备注），可为空。 */
    val note: String = "",

    /** 任务分类：周任务 / 月任务 / 年任务。默认周任务，兼容旧数据。 */
    val category: TaskCategory = TaskCategory.WEEKLY,

    /** 周期时间：该任务所属周/月/年的代表日期时间戳（毫秒），null 表示未设置。 */
    val periodDate: Long? = null,

    /** 是否已完成。 */
    val isDone: Boolean = false,

    /** 优先级。 */
    val priority: Priority = Priority.MEDIUM,

    /** 截止日期时间戳（毫秒），null 表示未设置。 */
    val dueDate: Long? = null,

    /** 创建时间，用于同优先级任务排序。 */
    val createdAt: Long = System.currentTimeMillis()
)
