package com.ncertpathshala.ai.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The outcome of the last submit on a sign-in form. */
data class AuthFormState(
    val busy: Boolean = false,
    val error: AuthError? = null,
    val succeeded: Boolean = false,
)

/** One instance per form screen, so messages do not carry over between screens. */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val _form = MutableStateFlow(AuthFormState())
    val form: StateFlow<AuthFormState> = _form.asStateFlow()

    fun signIn(email: String, password: String) = submit { auth.signIn(email, password) }

    fun sendPasswordReset(email: String) = submit { auth.sendPasswordReset(email) }

    fun register(name: String, email: String, password: String) = submit {
        val result = auth.register(email, password)
        if (result == AuthResult.Success) saveName(name)
        result
    }

    private suspend fun saveName(name: String) {
        try {
            settings.update { it.copy(studentName = name.trim().take(ProfileLimits.MAX_NAME_LENGTH)) }
        } catch (_: IOException) {
            // The account exists; the name can be entered again on the Profile screen.
        }
    }

    private fun submit(action: suspend () -> AuthResult) {
        if (_form.value.busy) return
        _form.value = AuthFormState(busy = true)
        viewModelScope.launch {
            _form.value = when (val result = action()) {
                AuthResult.Success -> AuthFormState(succeeded = true)
                is AuthResult.Failure -> AuthFormState(error = result.error)
            }
        }
    }
}
