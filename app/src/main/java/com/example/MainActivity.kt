package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.habitforge.HabitforgeApplication
import com.example.habitforge.ui.HabitforgeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as HabitforgeApplication).appContainer
        setContent {
            HabitforgeApp(appContainer = appContainer)
        }
    }
}
