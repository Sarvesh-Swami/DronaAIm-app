package ai.dronaaim.mobile.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.dronaaim.mobile.data.auth.AuthRepository
import ai.dronaaim.mobile.data.session.SessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StartDestination { Checking, Login, PickInsurer, Main }

/** Decides the first screen: login, the insurer picker, or straight to the dashboard on a warm session. */
@HiltViewModel
class StartViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val session: SessionStore,
) : ViewModel() {

    private val _destination = MutableStateFlow(StartDestination.Checking)
    val destination: StateFlow<StartDestination> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            _destination.value = when {
                !auth.isSignedIn() -> StartDestination.Login
                session.currentInsurerId() == null -> StartDestination.PickInsurer
                else -> StartDestination.Main
            }
        }
    }
}
