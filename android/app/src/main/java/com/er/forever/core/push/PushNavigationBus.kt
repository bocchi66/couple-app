package com.er.forever.core.push

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushNavigationBus @Inject constructor() {
    private val _pendingTab = MutableStateFlow<String?>(null)
    val pendingTab: StateFlow<String?> = _pendingTab.asStateFlow()

    private val _registrationId = MutableStateFlow<String?>(null)
    val registrationId: StateFlow<String?> = _registrationId.asStateFlow()

    fun emitTab(tab: String?) {
        val normalized = tab?.trim()?.lowercase()
        if (!normalized.isNullOrBlank()) {
            _pendingTab.value = normalized
        }
    }

    fun consumeTab() {
        _pendingTab.value = null
    }

    fun updateRegistrationId(regId: String?) {
        if (!regId.isNullOrBlank()) {
            _registrationId.value = regId
        }
    }

    companion object {
        @Volatile
        private var instance: PushNavigationBus? = null

        fun getOrNull(): PushNavigationBus? = instance

        fun bind(bus: PushNavigationBus) {
            instance = bus
        }
    }
}
