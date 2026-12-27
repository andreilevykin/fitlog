package com.fitlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.fitlog.app.ui.calendar.CalendarScreen
import com.fitlog.app.ui.exercises.ExercisesScreen
import com.fitlog.app.ui.theme.FitLogTheme
import com.fitlog.app.ui.workout.WorkoutScreen
import com.fitlog.app.viewmodel.AppTab
import com.fitlog.app.viewmodel.FitLogViewModel

class MainActivity : ComponentActivity() {

    private val fitLogViewModel: FitLogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FitLogTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FitLogApp(vm = fitLogViewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        fitLogViewModel.onAppResumed()
    }
}

@Composable
fun FitLogApp(vm: FitLogViewModel) {
    val selectedTab by vm.selectedTab.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == AppTab.WORKOUT,
                    onClick = { vm.selectTab(AppTab.WORKOUT) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Тренировка") },
                    label = { Text("Тренировка") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.CALENDAR,
                    onClick = { vm.selectTab(AppTab.CALENDAR) },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Календарь") },
                    label = { Text("Календарь") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.EXERCISES,
                    onClick = { vm.selectTab(AppTab.EXERCISES) },
                    icon = { Icon(Icons.Default.List, contentDescription = "Упражнения") },
                    label = { Text("Упражнения") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.WORKOUT -> WorkoutScreen(vm)
                AppTab.CALENDAR -> CalendarScreen(vm)
                AppTab.EXERCISES -> ExercisesScreen(vm)
            }
        }
    }
}
