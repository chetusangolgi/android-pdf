package com.rickperuse.reader.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.rickperuse.reader.data.model.BuiltInThemes
import com.rickperuse.reader.data.model.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemeViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)

    val themes = BuiltInThemes

    private val _activeTheme = MutableStateFlow(
        BuiltInThemes.find { it.id == prefs.getString("theme_id", "light") }
            ?: BuiltInThemes[0]
    )
    val activeTheme = _activeTheme.asStateFlow()

    fun setTheme(theme: ReaderTheme) {
        _activeTheme.value = theme
        prefs.edit().putString("theme_id", theme.id).apply()
    }
}
