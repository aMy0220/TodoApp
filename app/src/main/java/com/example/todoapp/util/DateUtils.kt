package com.example.todoapp.util

import com.example.todoapp.data.TaskCategory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

/** 把时间戳格式化为 yyyy-MM-dd。 */
fun formatDueDate(millis: Long): String =
    millisToLocalDate(millis).format(DATE_FORMATTER)

fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()

fun localDateToMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

/**
 * 按任务分类格式化周期时间：
 * 周任务显示所属 ISO 周，月任务显示所属月份，年任务显示年份。
 */
fun formatPeriodDate(millis: Long, category: TaskCategory): String {
    val date = millisToLocalDate(millis)
    return when (category) {
        TaskCategory.WEEKLY -> {
            val weekFields = WeekFields.of(Locale.getDefault())
            val week = date.get(weekFields.weekOfWeekBasedYear())
            val year = date.get(weekFields.weekBasedYear())
            "${year}年第${week}周"
        }
        TaskCategory.MONTHLY -> "${date.year}年${date.monthValue}月"
        TaskCategory.YEARLY -> "${date.year}年"
    }
}

/** 截止日期早于今天且任务未完成才算逾期（今天到期不算逾期）。 */
fun isOverdue(dueDate: Long?, isDone: Boolean): Boolean {
    if (dueDate == null || isDone) return false
    return millisToLocalDate(dueDate).isBefore(LocalDate.now())
}
