package com.example.todoapp.ui

import com.example.todoapp.data.Todo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 把传入的任务列表格式化为可导出的纯文本。
 *
 * 每条任务包含「标题」与「完整内容」：内容字段原样保留，包括其中的换行，
 * 不做截断。函数本身是纯函数——只读取传入的 Todo 快照，不访问数据库、
 * 不修改任何任务字段或完成状态。调用方负责只传入已勾选的任务，
 * 因此未勾选任务不会出现在结果中。
 */
fun buildTodoExportText(todos: List<Todo>): String {
    if (todos.isEmpty()) return ""

    val header = "待办任务导出（${todos.size} 项）"
    val body = todos.mapIndexed { index, todo ->
        val number = "${index + 1}. "
        val title = "标题：${todo.title}"
        val content = "内容：${todo.note}"
        "$number$title\n$content"
    }.joinToString(separator = "\n\n")

    return "$header\n\n$body\n"
}

/** 生成带时间戳的导出文件名，避免多次导出互相覆盖。 */
fun todoExportFileName(nowMillis: Long = System.currentTimeMillis()): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(nowMillis))
    return "TodoTasks_$stamp.txt"
}
