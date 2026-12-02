package com.example.todoapp.data

import androidx.room.TypeConverter

/** Room 默认不支持枚举，这里把 Priority / TaskCategory 映射为整数存储。 */
class Converters {

    @TypeConverter
    fun fromPriority(priority: Priority): Int = priority.ordinal

    @TypeConverter
    fun toPriority(value: Int): Priority =
        Priority.entries.getOrNull(value) ?: Priority.MEDIUM

    @TypeConverter
    fun fromTaskCategory(category: TaskCategory): Int = category.ordinal

    @TypeConverter
    fun toTaskCategory(value: Int): TaskCategory =
        TaskCategory.entries.getOrNull(value) ?: TaskCategory.WEEKLY
}
