package io.github.alihabibian.taskchin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import io.github.alihabibian.taskchin.ui.TaskChinApp
import io.github.alihabibian.taskchin.ui.TaskPlannerViewModel
import io.github.alihabibian.taskchin.ui.theme.TaskChinTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TaskPlannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TaskChinTheme {
                TaskChinApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshReminderScheduling()
    }
}
