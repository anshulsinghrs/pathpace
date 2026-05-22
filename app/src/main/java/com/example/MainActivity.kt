package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.local.AppDatabase
import com.example.data.repository.FitnessRepository
import com.example.ui.screens.PathPaceApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PathPaceViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Constructor Injection Setup for offline database
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = FitnessRepository(
      userDao = database.userDao(),
      activityDao = database.activityDao(),
      challengeDao = database.challengeDao()
    )
    val viewModel = PathPaceViewModel(repository)

    setContent {
      MyApplicationTheme(darkTheme = false) {
        PathPaceApp(viewModel = viewModel)
      }
    }
  }
}
