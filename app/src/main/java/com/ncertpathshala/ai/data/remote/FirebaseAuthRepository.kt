package com.ncertpathshala.ai.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/** Email and password accounts. The SDK stores the session and restores it on start. */
class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {

    override val currentState: AuthState
        get() = auth.currentUser.toState()

    override val state: Flow<AuthState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser.toState()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun register(email: String, password: String): AuthResult = attempt {
        auth.createUserWithEmailAndPassword(email.trim(), password).await()
    }

    override suspend fun signIn(email: String, password: String): AuthResult = attempt {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        val result = attempt { auth.sendPasswordResetEmail(email.trim()).await() }
        // Projects without enumeration protection report unknown addresses; hide that.
        val unknownAddress = result == AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        return if (unknownAddress) AuthResult.Success else result
    }

    override fun signOut() = auth.signOut()

    private fun FirebaseUser?.toState(): AuthState =
        if (this == null) AuthState.SignedOut else AuthState.SignedIn(uid, email.orEmpty())

    private suspend fun attempt(action: suspend () -> Unit): AuthResult = try {
        action()
        AuthResult.Success
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        AuthResult.Failure(
            when (error) {
                is FirebaseNetworkException -> AuthError.NETWORK
                is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
                is FirebaseAuthException -> authErrorFromCode(error.errorCode)
                else -> AuthError.UNKNOWN
            },
        )
    }
}
