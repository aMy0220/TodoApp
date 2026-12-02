package com.example.todoapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.todoapp.TodoApplication
import com.example.todoapp.ui.edit.TodoEditScreen
import com.example.todoapp.ui.list.TodoListScreen

/** 新增任务时使用 0 作为占位 id，数据库中自增 id 从 1 开始。 */
const val NEW_TODO_ID = 0L

private object Routes {
    const val LIST = "list"
    const val EDIT = "edit/{todoId}"
    const val ARG_TODO_ID = "todoId"

    fun edit(todoId: Long) = "edit/$todoId"
}

@Composable
fun TodoNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repository = (context.applicationContext as TodoApplication).repository
    // ViewModel 作用域绑定在 Activity，列表页与编辑页共享同一份数据状态。
    val viewModel: TodoViewModel = viewModel(factory = TodoViewModel.factory(repository))

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TodoListScreen(
                viewModel = viewModel,
                onAddTodo = { navController.navigate(Routes.edit(NEW_TODO_ID)) },
                onEditTodo = { id -> navController.navigate(Routes.edit(id)) }
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument(Routes.ARG_TODO_ID) { type = NavType.LongType })
        ) { entry ->
            val todoId = entry.arguments?.getLong(Routes.ARG_TODO_ID) ?: NEW_TODO_ID
            TodoEditScreen(
                todoId = todoId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
