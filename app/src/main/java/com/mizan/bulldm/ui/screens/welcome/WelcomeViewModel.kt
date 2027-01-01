package com.mizan.bulldm.ui.screens.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.storage.StorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
) : ViewModel() {
    val saveLocationName: StateFlow<String?> = settingsRepository.settingsFlow
        .map { settings ->
            settings.saveTreeUri?.let { uri ->
                if (storageManager.isTreeAccessible(uri)) {
                    storageManager.getTreeDisplayName(uri) ?: uri
                } else {
                    null
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    fun onSaveTreeUriChanged(treeUri: String?) {
        viewModelScope.launch {
            settingsRepository.setSaveTreeUri(treeUri)
        }
    }

    fun onCompleteWelcome(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setWelcomeCompleted(true)
            onDone()
        }
    }
}
