package com.er.forever.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.i18n.AppLanguage
import com.er.forever.core.ui.theme.AppBackgroundStyle
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.LiquidGlassStyle
import com.er.forever.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

sealed interface AppGateState {
    data object Loading : AppGateState
    data object Unauthenticated : AppGateState
    data object NeedsPairing : AppGateState
    data class Ready(val isPaired: Boolean) : AppGateState
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _gateState = MutableStateFlow<AppGateState>(AppGateState.Loading)
    val gateState: StateFlow<AppGateState> = _gateState.asStateFlow()

    val themePalette: StateFlow<ErThemePalette> = sessionManager.sessionFlow
        .map { ErThemePalette.fromKey(it.themePalette) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ErThemePalette.ROSE)

    val themeMode: StateFlow<ErThemeMode> = sessionManager.sessionFlow
        .map { ErThemeMode.fromKey(it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ErThemeMode.SYSTEM)

    val appLanguage: StateFlow<AppLanguage> = sessionManager.sessionFlow
        .map { AppLanguage.fromKey(it.appLanguage) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppLanguage.SYSTEM)

    val appBackgroundStyle: StateFlow<AppBackgroundStyle> = sessionManager.sessionFlow
        .map { it.appBackgroundStyle }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppBackgroundStyle())

    val liquidGlassEnabled: StateFlow<Boolean> = sessionManager.sessionFlow
        .map { it.liquidGlassStyle.enabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val liquidGlassStyle: StateFlow<LiquidGlassStyle> = sessionManager.sessionFlow
        .map { it.liquidGlassStyle }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LiquidGlassStyle())

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updateAppLanguage(language.name)
        }
    }

    init {
        bootstrap()
        viewModelScope.launch {
            authRepository.sessionFlow.collect { session ->
                if (_gateState.value == AppGateState.Ready(isPaired = true) &&
                    session.isLoggedIn &&
                    session.coupleId.isBlank()
                ) {
                    _gateState.value = AppGateState.NeedsPairing
                }
            }
        }
    }

    fun verifyPairingOnResume() {
        if (_gateState.value != AppGateState.Ready(isPaired = true)) return
        viewModelScope.launch {
            authRepository.fetchCoupleMe()
        }
    }

    fun sendPresenceHeartbeat() {
        viewModelScope.launch {
            authRepository.sendPresenceHeartbeat()
        }
    }

    fun bootstrap() {
        viewModelScope.launch {
            _gateState.value = AppGateState.Loading
            authRepository.syncRemoteDefaultServerUrl()
            val session = authRepository.sessionFlow.first()
            if (!session.isLoggedIn) {
                _gateState.value = AppGateState.Unauthenticated
                return@launch
            }

            val refreshResult = authRepository.refreshSession()
            refreshResult.onSuccess { me ->
                _gateState.value = if (me.paired) {
                    AppGateState.Ready(isPaired = true)
                } else {
                    AppGateState.NeedsPairing
                }
            }.onFailure { throwable ->
                if (throwable is HttpException && throwable.code() == 401) {
                    authRepository.logout()
                    _gateState.value = AppGateState.Unauthenticated
                } else {
                    // 在线优先 + 只读缓存：离线且本地已配对时允许进入浏览历史
                    val cachedCouple = authRepository.coupleFlow.first()
                    _gateState.value = if (cachedCouple?.paired == true) {
                        AppGateState.Ready(isPaired = true)
                    } else if (session.coupleId.isNotBlank()) {
                        AppGateState.Ready(isPaired = true)
                    } else {
                        AppGateState.NeedsPairing
                    }
                }
            }
        }
    }

    fun onAuthSuccess(paired: Boolean) {
        _gateState.value = if (paired) AppGateState.Ready(isPaired = true) else AppGateState.NeedsPairing
    }

    fun onPairedSuccess() {
        _gateState.value = AppGateState.Ready(isPaired = true)
    }

    fun enterWithoutPairing() {
        _gateState.value = AppGateState.Ready(isPaired = false)
    }

    fun openPairing() {
        _gateState.value = AppGateState.NeedsPairing
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _gateState.value = AppGateState.Unauthenticated
        }
    }
}
