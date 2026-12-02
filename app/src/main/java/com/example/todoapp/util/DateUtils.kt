package com.example.todoapp.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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

/** 截止日期早于今天且任务未完成才算逾期（今天到期不算逾期）。 */
fun isOverdue(dueDate: Long?, isDone: Boolean): Boolean {
    if (dueDate == null || isDone) return false
    return millisToLocalDate(dueDate).isBefore(LocalDate.now())
}
