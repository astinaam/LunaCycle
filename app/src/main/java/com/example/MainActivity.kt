package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.CycleDatabase
import com.example.data.repository.PeriodRepository
import com.example.ui.CycleViewModel
import com.example.ui.LunaCycleApp
import com.example.ui.theme.LunaCycleTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CycleDatabase.getInstance(applicationContext)
        val repository = PeriodRepository(database.periodLogDao())

        setContent {
            LunaCycleTheme {
                val cycleViewModel: CycleViewModel = viewModel(
                    factory = CycleViewModel.provideFactory(repository)
                )
                LunaCycleApp(viewModel = cycleViewModel)
            }
        }
    }
}
