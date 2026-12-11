package ai.dronaaim.mobile.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.dronaaim.mobile.data.auth.AuthRepository
import ai.dronaaim.mobile.data.auth.SignInOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    /** Cognito asked for a new password (first sign-in with a temporary one). */
    val needsNewPassword: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val signedIn: Boolean = false,
) {
    val canSubmit: Boolean
        get() = !busy && (if (needsNewPassword) newPassword.isNotEmpty() && confirmPassword.isNotEmpty()
        else email.isNotBlank() && password.isNotEmpty())
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, error = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, error = null) }
    fun onNewPassword(v: String) = _state.update { it.copy(newPassword = v, error = null) }
    fun onConfirmPassword(v: String) = _state.update { it.copy(confirmPassword = v, error = null) }

    fun submit() {
        val s = _state.value
        if (!s.canSubmit) return
        if (s.needsNewPassword) {
            if (s.newPassword != s.confirmPassword) {
                _state.update { it.copy(error = "The two passwords don't match.") }
                return
            }
            launchAuth { auth.confirmNewPassword(s.newPassword) }
        } else {
            if (!EMAIL.matches(s.email.trim())) {
                _state.update { it.copy(error = "Enter a valid email address.") }
                return
            }
            launchAuth { auth.signIn(s.email, s.password) }
        }
    }

    private fun launchAuth(call: suspend () -> SignInOutcome) {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val outcome = call()
            _state.update {
                when (outcome) {
                    SignInOutcome.SignedIn -> it.copy(busy = false, signedIn = true, password = "", newPassword = "", confirmPassword = "")
                    SignInOutcome.NewPasswordRequired -> it.copy(busy = false, needsNewPassword = true, password = "")
                    is SignInOutcome.Failed -> it.copy(busy = false, error = outcome.message)
                }
            }
        }
    }

    private companion object {
        val EMAIL = Regex("^\\S+@\\S+\\.\\S+$")
    }
}
