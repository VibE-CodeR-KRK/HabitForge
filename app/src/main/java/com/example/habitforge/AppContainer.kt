package com.example.habitforge

import android.content.Context
import com.example.habitforge.data.HabitforgeDatabase
import com.example.habitforge.repository.HabitRepository

class AppContainer(context: Context) {
    private val database: HabitforgeDatabase = HabitforgeDatabase.getInstance(context)
    val habitRepository: HabitRepository = HabitRepository(
        context = context.applicationContext,
        dao = database.habitDao()
    )
}
