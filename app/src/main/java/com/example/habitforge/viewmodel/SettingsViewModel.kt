package com.example.habitforge.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.ThemeMode
import com.example.habitforge.repository.HabitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val personality: Personality = Personality.COACH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val privacyLockEnabled: Boolean = true,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.userProgressFlow,
        statusMessage
    ) { progress, msg ->
        val personality = runCatching { Personality.valueOf(progress.personality) }
            .getOrDefault(Personality.COACH)
        val themeMode = runCatching { ThemeMode.valueOf(progress.themeMode) }
            .getOrDefault(ThemeMode.DARK)
        SettingsUiState(
            personality = personality,
            themeMode = themeMode,
            privacyLockEnabled = progress.privacyLockEnabled,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setPersonality(personality: Personality) {
        viewModelScope.launch { repository.setPersonality(personality) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(themeMode) }
    }

    fun setPrivacyLockEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setPrivacyLockEnabled(enabled) }
    }

    fun exportBackup(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = runCatching {
                val json = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination stream.")
                }
            }
            statusMessage.value = if (result.isSuccess) {
                appContext.getString(R.string.backup_export_success)
            } else {
                appContext.getString(R.string.backup_export_failed)
            }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = runCatching {
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Cannot open source stream.")
                }
                repository.importBackupJson(raw)
            }
            statusMessage.value = if (result.isSuccess) {
                appContext.getString(R.string.backup_import_success)
            } else {
                appContext.getString(R.string.backup_import_failed)
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    class Factory(private val repository: HabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
