package com.er.forever.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.network.dto.AppVersionDto
import com.er.forever.core.push.PushManager
import com.er.forever.core.push.PushNavigationBus
import com.er.forever.core.update.UpdateManager
import com.er.forever.core.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    networkMonitor: NetworkMonitor,
    private val pushManager: PushManager,
    private val pushNavigationBus: PushNavigationBus,
    val updateManager: UpdateManager
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val pendingPushTab: StateFlow<String?> = pushNavigationBus.pendingTab

    private val _pendingUpdate = MutableStateFlow<AppVersionDto?>(null)
    val pendingUpdate: StateFlow<AppVersionDto?> = _pendingUpdate.asStateFlow()

    private var hasCheckedStartup = false

    fun onStartUp() {
        if (hasCheckedStartup) return
        hasCheckedStartup = true
        viewModelScope.launch {
            pushManager.syncDeviceToken()
        }
        viewModelScope.launch {
            updateManager.checkForUpdate()
                .onSuccess { dto ->
                    if (dto != null) {
                        _pendingUpdate.value = dto
                    }
                }
        }
    }

    fun consumePushTab() {
        pushNavigationBus.consumeTab()
    }

    fun dismissUpdate() {
        _pendingUpdate.value = null
    }
}
