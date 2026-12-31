package com.er.forever.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val nickname: String = "",
    val email: String = "",
    val emailCode: String = "",
    val codeCountdown: Int = 0,
    val isSendingCode: Boolean = false,
    val infoMessage: String? = null,
    val password: String = "",
    val passwordConfirm: String = "",
    val baseUrl: String = "",
    val baseUrlSavedHint: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    private var countdownJob: Job? = null
    private var lastSyncedBaseUrl: String = ""

    init {
        viewModelScope.launch {
            authRepository.sessionFlow.collect { session ->
                val incoming = session.baseUrl
                val currentInput = _uiState.value.baseUrl
                if (currentInput.isBlank() || currentInput == lastSyncedBaseUrl) {
                    _uiState.update { it.copy(baseUrl = incoming) }
                }
                lastSyncedBaseUrl = incoming
            }
        }
    }

    fun toggleMode(isRegister: Boolean) {
        _uiState.update {
            it.copy(
                isRegisterMode = isRegister,
                infoMessage = null,
                errorMessage = null
            )
        }
    }

    fun updateNickname(value: String) {
        _uiState.update { it.copy(nickname = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun updateEmailCode(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(emailCode = digits, errorMessage = null) }
    }

    fun sendRegisterCode() {
        val state = _uiState.value
        val email = state.email.trim()
        if (email.isEmpty() || !email.contains("@")) {
            _uiState.update { it.copy(errorMessage = "请输入有效的邮箱地址") }
            return
        }
        if (state.isSendingCode || state.codeCountdown > 0) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingCode = true, infoMessage = null, errorMessage = null) }
            authRepository.updateBaseUrl(state.baseUrl)
            authRepository.sendEmailCode(email = email, purpose = "register")
                .onSuccess { msg ->
                    _uiState.update {
                        it.copy(
                            isSendingCode = false,
                            infoMessage = "$msg（10 分钟内有效）"
                        )
                    }
                    startCodeCountdown()
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSendingCode = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    private fun startCodeCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _uiState.update { it.copy(codeCountdown = sec) }
                delay(1_000)
            }
            _uiState.update { it.copy(codeCountdown = 0) }
        }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun updatePasswordConfirm(value: String) {
        _uiState.update { it.copy(passwordConfirm = value, errorMessage = null) }
    }

    fun updateBaseUrlInput(value: String) {
        _uiState.update { it.copy(baseUrl = value, baseUrlSavedHint = null, errorMessage = null) }
    }

    fun saveBaseUrl() {
        viewModelScope.launch {
            authRepository.updateBaseUrl(_uiState.value.baseUrl)
            val updated = authRepository.sessionFlow.first().baseUrl
            lastSyncedBaseUrl = updated
            _uiState.update {
                it.copy(
                    baseUrl = updated,
                    baseUrlSavedHint = "已保存服务器地址：$updated"
                )
            }
        }
    }

    fun resetDefaultBaseUrl() {
        viewModelScope.launch {
            authRepository.resetToDefaultServer()
            authRepository.syncRemoteDefaultServerUrl()
            val updated = authRepository.sessionFlow.first().baseUrl
            lastSyncedBaseUrl = updated
            _uiState.update {
                it.copy(
                    baseUrl = updated,
                    baseUrlSavedHint = "已恢复默认服务器地址：$updated",
                    errorMessage = null
                )
            }
        }
    }

    fun submit(onSuccess: (paired: Boolean) -> Unit) {
        val state = _uiState.value
        val email = state.email.trim()
        val password = state.password

        if (email.isEmpty() || !email.contains("@")) {
            _uiState.update { it.copy(errorMessage = "请输入有效的邮箱地址") }
            return
        }
        if (password.length < 8) {
            _uiState.update { it.copy(errorMessage = "密码长度至少需要 8 位") }
            return
        }
        if (state.isRegisterMode) {
            if (state.nickname.isBlank()) {
                _uiState.update { it.copy(errorMessage = "请填写你的昵称") }
                return
            }
            if (state.emailCode.trim().length != 6) {
                _uiState.update { it.copy(errorMessage = "请输入 6 位邮箱验证码") }
                return
            }
            if (password != state.passwordConfirm) {
                _uiState.update { it.copy(errorMessage = "两次输入的密码不一致") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.updateBaseUrl(state.baseUrl)

            val result = if (state.isRegisterMode) {
                authRepository.registerAndLogin(
                    email = email,
                    password = password,
                    nickname = state.nickname,
                    code = state.emailCode.trim()
                )
            } else {
                authRepository.login(
                    email = email,
                    password = password
                )
            }

            result.onSuccess { me ->
                _uiState.update { it.copy(isLoading = false) }
                onSuccess(me.paired)
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }
}
