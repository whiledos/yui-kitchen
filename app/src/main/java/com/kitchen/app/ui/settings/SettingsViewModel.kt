package com.kitchen.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.data.BackupManager
import com.kitchen.app.data.ImportResult
import com.kitchen.app.data.SettingsStore
import xyz.whiledo.yui.design.theme.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingImport(val uri: Uri, val recipeCount: Int)

sealed interface SettingsEvent {
    data class Exported(val count: Int) : SettingsEvent
    data object ExportFailed : SettingsEvent
    data class Imported(val result: ImportResult) : SettingsEvent
    data object ImportFailed : SettingsEvent
    data class Share(val uri: Uri) : SettingsEvent
}

class SettingsViewModel(
    private val settings: SettingsStore,
    private val backup: BackupManager,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.AUTO)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _pendingImport = MutableStateFlow<PendingImport?>(null)
    val pendingImport: StateFlow<PendingImport?> = _pendingImport.asStateFlow()

    private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

    fun suggestedFileName(): String = backup.suggestedFileName()

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun exportTo(uri: Uri) = runBusy {
        val count = runCatching { backup.exportTo(uri) }.getOrNull()
        eventChannel.send(if (count != null) SettingsEvent.Exported(count) else SettingsEvent.ExportFailed)
    }

    fun share() = runBusy {
        val uri = runCatching { backup.createShareUri() }.getOrNull()
        eventChannel.send(if (uri != null) SettingsEvent.Share(uri) else SettingsEvent.ExportFailed)
    }

    /** Перевіряє вибраний файл і відкриває діалог вибору режиму. */
    fun prepareImport(uri: Uri) = runBusy {
        val count = runCatching { backup.inspect(uri) }.getOrNull()
        if (count != null) _pendingImport.value = PendingImport(uri, count) else eventChannel.send(SettingsEvent.ImportFailed)
    }

    fun cancelImport() {
        _pendingImport.value = null
    }

    fun confirmImport(replace: Boolean) {
        val pending = _pendingImport.value ?: return
        _pendingImport.value = null
        runBusy {
            val result = runCatching { backup.import(pending.uri, replace) }.getOrNull()
            eventChannel.send(if (result != null) SettingsEvent.Imported(result) else SettingsEvent.ImportFailed)
        }
    }

    private fun runBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
    }
}
