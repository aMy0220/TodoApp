package com.example.todoapp

import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.Todo
import com.example.todoapp.ui.buildTodoExportText
import com.example.todoapp.ui.todoExportFileName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 验证导出文本只包含传入（即已勾选）任务的标题与完整内容。 */
class TodoExportTest {

    private fun todo(id: Long, title: String, note: String) = Todo(
        id = id,
        title = title,
        note = note,
        category = TaskCategory.WEEKLY,
        createdAt = id
    )

    @Test
    fun exportText_containsTitleAndFullNote() {
        val selected = listOf(
            todo(1, "写周报", "第一行内容\n第二行内容\n第三行内容"),
            todo(2, "读书", "memo: 第三章\n补充：要把摘录整理完")
        )

        val text = buildTodoExportText(selected)

        assertTrue(text.contains("标题：写周报"))
        assertTrue(text.contains("内容：第一行内容\n第二行内容\n第三行内容"))
        assertTrue(text.contains("标题：读书"))
        assertTrue(text.contains("内容：memo: 第三章\n补充：要把摘录整理完"))
    }

    @Test
    fun exportText_excludesTasksNotPassedIn() {
        val all = listOf(
            todo(1, "已选任务", "要导出"),
            todo(2, "未选任务", "不能导出")
        )
        val selectedIds = setOf(1L)
        val selected = all.filter { it.id in selectedIds }

        val text = buildTodoExportText(selected)

        assertTrue(text.contains("标题：已选任务"))
        assertTrue(text.contains("内容：要导出"))
        assertFalse(text.contains("标题：未选任务"))
        assertFalse(text.contains("不能导出"))
        assertTrue(text.contains("1 项"))
    }

    @Test
    fun exportText_emptySelectionReturnsEmpty() {
        assertEquals("", buildTodoExportText(emptyList()))
    }

    @Test
    fun exportFileName_hasTimestampAndTxtExtension() {
        val name = todoExportFileName(1_700_000_000_000L)
        assertTrue(name.startsWith("TodoTasks_"))
        assertTrue(name.endsWith(".txt"))
        // TodoTasks_ + yyyyMMdd_HHmmss(15) + .txt(4)
        assertEquals(29, name.length)
    }
}
