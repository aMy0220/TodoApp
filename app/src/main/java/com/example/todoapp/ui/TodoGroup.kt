package com.example.todoapp.ui

import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.util.millisToLocalDate
import java.time.temporal.WeekFields
import java.util.Locale

/** 一个周期分组：标题、稳定 key 与组内任务（组内顺序沿用 Dao 的排序）。 */
data class TodoGroup(
    val key: String,
    val title: String,
    val todos: List<Todo>
)

/** 分组元数据：sortKey 决定组间先后，key 保证列表 key 稳定。 */
private data class GroupMeta(val sortKey: Long, val key: String, val title: String)

/**
 * 把同一分类内的任务按周期时间分组，组间按时间正序排列：
 * - 周任务：按自然周（周一至周日）分组，标题标注起止日期与周序号；
 * - 月任务：按 1-12 月分组（同年同月合并，跨年不合并）；
 * - 年任务：按年份升序分组。
 *
 * 未设置周期时间的任务归入「未设置周期」组并排在最后。
 * 组内顺序保持输入顺序（ViewModel 中即 Dao 的未完成→优先级→截止日期→创建时间）。
 */
fun groupTodosByPeriod(todos: List<Todo>, category: TaskCategory): List<TodoGroup> {
    if (todos.isEmpty()) return emptyList()

    val buckets = linkedMapOf<String, MutableList<Todo>>()
    val metas = mutableMapOf<String, GroupMeta>()

    todos.forEach { todo ->
        val meta = groupMetaOf(todo, category)
        metas.putIfAbsent(meta.key, meta)
        buckets.getOrPut(meta.key) { mutableListOf() }.add(todo)
    }

    return buckets.entries
        .sortedWith(compareBy({ metas.getValue(it.key).sortKey }, { it.key }))
        .map { (key, groupTodos) ->
            TodoGroup(key = key, title = metas.getValue(key).title, todos = groupTodos)
        }
}

private fun groupMetaOf(todo: Todo, category: TaskCategory): GroupMeta {
    val period = todo.periodDate
        ?: return GroupMeta(Long.MAX_VALUE, "none", "未设置周期")

    val date = millisToLocalDate(period)
    return when (category) {
        TaskCategory.WEEKLY -> {
            // 自然周：周一为一周第一天，按周一日期作为排序键，标题展示周一至周日范围。
            val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
            val sunday = monday.plusDays(6)
            val weekFields = WeekFields.of(Locale.getDefault())
            val weekNo = date.get(weekFields.weekOfWeekBasedYear())
            GroupMeta(
                sortKey = monday.toEpochDay(),
                key = "w:$monday",
                title = "$monday ~ $sunday（第${weekNo}周）"
            )
        }
        TaskCategory.MONTHLY -> GroupMeta(
            sortKey = date.year * 12L + date.monthValue,
            key = "m:${date.year}-${date.monthValue}",
            title = "${date.year}年${date.monthValue}月"
        )
        TaskCategory.YEARLY -> GroupMeta(
            sortKey = date.year.toLong(),
            key = "y:${date.year}",
            title = "${date.year}年"
        )
    }
}
