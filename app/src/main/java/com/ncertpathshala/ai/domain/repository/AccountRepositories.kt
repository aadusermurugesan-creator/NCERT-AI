package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** The state right now, readable without waiting. */
    val currentState: AuthState

    val state: Flow<AuthState>

    suspend fun register(email: String, password: String): AuthResult

    suspend fun signIn(email: String, password: String): AuthResult

    /** Succeeds for unknown addresses too, so it does not reveal who has an account. */
    suspend fun sendPasswordReset(email: String): AuthResult

    fun signOut()
}

/** The signed-in student's own cloud profile. Both functions throw on failure. */
interface ProfileRepository {
    /** Reads from the server. Returns null if this account has no profile yet. */
    suspend fun load(uid: String): StudentProfile?

    /** Returns once the server has accepted the write. */
    suspend fun save(uid: String, profile: StudentProfile)
}

/** The in-app language choice, which Android stores separately from other settings. */
interface LanguageStore {
    /** "en", "ta", or empty to follow the device. */
    val tag: StateFlow<String>

    fun apply(tag: String)

    /** Re-reads the stored choice after the activity is created again. */
    fun refresh()
}
