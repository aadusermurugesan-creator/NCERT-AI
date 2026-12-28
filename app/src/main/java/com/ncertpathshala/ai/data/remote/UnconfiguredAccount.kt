package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/* Used when the app is built without google-services.json. Nothing ever succeeds. */

class UnconfiguredAuthRepository : AuthRepository {
    private val failure = AuthResult.Failure(AuthError.NOT_CONFIGURED)

    override val currentState: AuthState = AuthState.NotConfigured
    override val state: Flow<AuthState> = flowOf(AuthState.NotConfigured)

    override suspend fun register(email: String, password: String): AuthResult = failure

    override suspend fun signIn(email: String, password: String): AuthResult = failure

    override suspend fun sendPasswordReset(email: String): AuthResult = failure

    override fun signOut() = Unit
}

class UnconfiguredProfileRepository : ProfileRepository {
    override suspend fun load(uid: String): StudentProfile? = error("Firebase is not configured")

    override suspend fun save(uid: String, profile: StudentProfile): Unit =
        error("Firebase is not configured")
}
