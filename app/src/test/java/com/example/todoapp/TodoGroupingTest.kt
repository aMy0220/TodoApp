package com.example.todoapp

import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.ui.groupTodosByPeriod
import com.example.todoapp.util.localDateToMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 验证三类任务的周期分组、组间排序与组内顺序保持，纯 JVM 测试。 */
class TodoGroupingTest {

    private fun task(day: String, title: String = day): Todo =
        Todo(title = title, periodDate = localDateToMillis(LocalDate.parse(day)))

    @Test
    fun weeklyGroupsUseNaturalWeekAndSortAscending() {
        // 12-06 是周日（属于 11-30~12-06 周），12-07 是周一（新的一周起点）。
        val todos = listOf(
            task("2026-12-14", "下下周"),
            task("2026-12-06", "上周日"),
            task("2026-12-13", "本周日"),
            task("2026-12-07", "本周一")
        )

        val groups = groupTodosByPeriod(todos, TaskCategory.WEEKLY)

        assertEquals(3, groups.size)
        assertEquals("2026-11-30 ~ 2026-12-06", groups[0].title.substringBefore("（"))
        assertEquals("2026-12-07 ~ 2026-12-13", groups[1].title.substringBefore("（"))
        assertEquals("2026-12-14 ~ 2026-12-20", groups[2].title.substringBefore("（"))
        assertEquals(listOf("上周日"), groups[0].todos.map { it.title })
        // 本周一、本周日归入同一自然周，组内保持输入顺序
        assertEquals(listOf("本周日", "本周一"), groups[1].todos.map { it.title })
        assertEquals(listOf("下下周"), groups[2].todos.map { it.title })
    }

    @Test
    fun monthlyGroupsByYearMonthAndSortAscending() {
        val todos = listOf(
            task("2027-01-01", "次年一月"),
            task("2026-12-31", "年末"),
            task("2026-12-01", "月初")
        )

        val groups = groupTodosByPeriod(todos, TaskCategory.MONTHLY)

        assertEquals(2, groups.size)
        assertEquals("2026年12月", groups[0].title)
        assertEquals("2027年1月", groups[1].title)
        // 同年同月合并，组间按年月升序
        assertEquals(listOf("年末", "月初"), groups[0].todos.map { it.title })
        assertEquals(listOf("次年一月"), groups[1].todos.map { it.title })
    }

    @Test
    fun yearlyGroupsSortByYearAscending() {
        val todos = listOf(
            task("2027-05-01", "后年"),
            task("2025-02-02", "前年"),
            task("2026-09-09", "今年")
        )

        val groups = groupTodosByPeriod(todos, TaskCategory.YEARLY)

        assertEquals(listOf("2025年", "2026年", "2027年"), groups.map { it.title })
        assertEquals(listOf("前年"), groups[0].todos.map { it.title })
        assertEquals(listOf("今年"), groups[1].todos.map { it.title })
        assertEquals(listOf("后年"), groups[2].todos.map { it.title })
    }

    @Test
    fun tasksWithoutPeriodGoToLastGroup() {
        val todos = listOf(
            Todo(title = "无周期"),
            task("2026-03-10", "有周期")
        )

        val groups = groupTodosByPeriod(todos, TaskCategory.WEEKLY)

        assertEquals(2, groups.size)
        assertEquals("有周期", groups[0].todos.single().title)
        assertEquals("未设置周期", groups[1].title)
        assertEquals("无周期", groups[1].todos.single().title)
    }

    @Test
    fun emptyInputReturnsEmptyGroups() {
        assertTrue(groupTodosByPeriod(emptyList(), TaskCategory.MONTHLY).isEmpty())
    }
}
