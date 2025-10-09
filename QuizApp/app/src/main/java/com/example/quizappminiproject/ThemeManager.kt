package com.example.quizappminiproject

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State

class ThemeManager(context: Context) {
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences("theme_preferences", Context.MODE_PRIVATE)
    
    private val _isDarkTheme = mutableStateOf(
        sharedPreferences.getBoolean("is_dark_theme", false)
    )
    val isDarkTheme: State<Boolean> = _isDarkTheme
    
    fun toggleTheme() {
        val newTheme = !_isDarkTheme.value
        _isDarkTheme.value = newTheme
        sharedPreferences.edit().putBoolean("is_dark_theme", newTheme).apply()
    }
    
    fun setTheme(isDark: Boolean) {
        _isDarkTheme.value = isDark
        sharedPreferences.edit().putBoolean("is_dark_theme", isDark).apply()
    }
}
