package ai.dronaaim.mobile.ui.insurer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.dronaaim.mobile.data.ApiErrors
import ai.dronaaim.mobile.data.UserRepository
import ai.dronaaim.mobile.data.session.SessionStore
import ai.dronaaim.mobile.domain.InsurerOrg
import ai.dronaaim.mobile.domain.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InsurerPickerUiState(
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val error: String? = null,
    val sessionExpired: Boolean = false,
    /** Set once an insurer is saved; the screen then moves on to the dashboard. */
    val done: Boolean = false,
    val signedOut: Boolean = false,
) {
    val orgs: List<InsurerOrg> get() = profile?.superInsurerOrgs.orEmpty()
}

/** Asked after every login: which insurer's dashboard to open. Skipped when the user is Super Insurer for only one. */
@HiltViewModel
class InsurerPickerViewModel @Inject constructor(
    private val users: UserRepository,
    private val session: SessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(InsurerPickerUiState())
    val state: StateFlow<InsurerPickerUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            ApiErrors.attempt { users.profile(refresh = true) }
                .onSuccess { profile ->
                    val only = profile.superInsurerOrgs.singleOrNull()
                    if (only != null) {
                        session.setInsurer(only.id)
                        _state.update { it.copy(loading = false, profile = profile, done = true) }
                    } else {
                        _state.update { it.copy(loading = false, profile = profile) }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(loading = false, error = ApiErrors.message(e), sessionExpired = ApiErrors.isSessionExpired(e))
                    }
                }
        }
    }

    fun select(org: InsurerOrg) {
        viewModelScope.launch {
            session.setInsurer(org.id)
            _state.update { it.copy(done = true) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            users.signOut()
            _state.update { it.copy(signedOut = true) }
        }
    }
}
