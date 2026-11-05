package com.taskcall.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Tasks : Screen("tasks")
    data object Schedule : Screen("schedule")
    data object Settings : Screen("settings")
    data object TaskCreate : Screen("task_create")
    data object TaskEdit : Screen("task_edit/{taskId}") {
        fun createRoute(taskId: Long): String = "task_edit/$taskId"
    }
    data object TaskDetail : Screen("task_detail/{taskId}") {
        fun createRoute(taskId: Long): String = "task_detail/$taskId"
    }
    data object Stats : Screen("stats")
}

