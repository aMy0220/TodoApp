package com.example.todoapp.data

/**
 * 任务优先级。ordinal 即为数据库中存储的整数值：
 * LOW = 0，MEDIUM = 1，HIGH = 2。
 */
enum class Priority(val displayName: String) {
    LOW("低"),
    MEDIUM("中"),
    HIGH("高")
}
