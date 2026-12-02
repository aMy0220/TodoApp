package com.example.todoapp.data

import androidx.room.TypeConverter

/** Room 默认不支持枚举，这里把 Priority 映射为整数存储。 */
class Converters {

    @TypeConverter
    fun fromPriority(priority: Priority): Int = priority.ordinal

    @TypeConverter
    fun toPriority(value: Int): Priority =
        Priority.entries.getOrNull(value) ?: Priority.MEDIUM
}
