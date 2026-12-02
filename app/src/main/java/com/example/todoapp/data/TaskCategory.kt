package com.example.todoapp.data

/**
 * 任务周期分类。ordinal 即为数据库中存储的整数值：
 * WEEKLY = 0，MONTHLY = 1，YEARLY = 2。
 *
 * 新增任务时归属当前选中的分类，列表页按分类互斥展示，三类任务互不混淆。
 */
enum class TaskCategory(val displayName: String) {
    WEEKLY("周任务"),
    MONTHLY("月任务"),
    YEARLY("年任务")
}
