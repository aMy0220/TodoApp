package com.example.todoapp

import android.app.Application
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.data.TodoRepository

/** 应用级容器：整个 App 共享同一个 Repository / 数据库实例。 */
class TodoApplication : Application() {

    val repository: TodoRepository by lazy {
        TodoRepository(TodoDatabase.getInstance(this).todoDao())
    }
}
