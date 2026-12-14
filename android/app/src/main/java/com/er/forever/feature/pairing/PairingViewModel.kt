package com.er.forever.feature.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PairingUiState(
    val myInviteCode: String = "",
    val inviteExpires: String = "",
    val partnerCodeInput: String = "",
    val startDateInput: String = "",
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PairingUiState())
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    init {
        refreshStatus()
    }

    fun updatePartnerCode(value: String) {
        _uiState.update {
            it.copy(
                partnerCodeInput = value.uppercase().take(8),
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun updateStartDate(value: String) {
        _uiState.update { it.copy(startDateInput = value, errorMessage = null) }
    }

    fun refreshStatus(onPaired: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.fetchCoupleMe()
                .onSuccess { me ->
                    if (me.paired) {
                        _uiState.update { it.copy(isLoading = false) }
                        onPaired?.invoke()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                myInviteCode = me.couple?.inviteCode.orEmpty(),
                                inviteExpires = me.couple?.inviteExpires.orEmpty(),
                                statusMessage = if (onPaired != null) "对方还没有输入邀请码" else null
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun generateInviteCode() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.createInvite()
                .onSuccess { invite ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            myInviteCode = invite.inviteCode,
                            inviteExpires = invite.inviteExpires,
                            statusMessage = "已生成邀请码，24 小时内有效"
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun joinWithCode(onPaired: () -> Unit) {
        val code = _uiState.value.partnerCodeInput.trim()
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "请输入对方发给你的 6 位邀请码") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.joinCouple(code, _uiState.value.startDateInput)
                .onSuccess { me ->
                    _uiState.update { it.copy(isLoading = false) }
                    if (me.paired) {
                        onPaired()
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun pairWithBot(nickname: String = "", botEmail: String = "", onPaired: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.pairBot(
                nickname = nickname,
                botEmail = botEmail,
                startDate = _uiState.value.startDateInput
            )
                .onSuccess { me ->
                    _uiState.update { it.copy(isLoading = false) }
                    if (me.paired) {
                        onPaired()
                    }
                }
                .onFailure { throwable ->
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
