package com.ncertpathshala.ai.di

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.ncertpathshala.ai.data.remote.FUNCTIONS_REGION
import com.ncertpathshala.ai.data.remote.FirebaseAiRepository
import com.ncertpathshala.ai.data.remote.UnconfiguredAiRepository
import com.ncertpathshala.ai.domain.repository.AiRepository
import com.ncertpathshala.ai.data.remote.FirebaseAuthRepository
import com.ncertpathshala.ai.data.remote.FirestoreProfileRepository
import com.ncertpathshala.ai.data.remote.UnconfiguredAuthRepository
import com.ncertpathshala.ai.data.remote.UnconfiguredProfileRepository
import com.ncertpathshala.ai.data.repository.AppCompatLanguageStore
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.data.remote.AndroidNetworkMonitor
import com.ncertpathshala.ai.data.remote.FirestoreStudyStore
import com.ncertpathshala.ai.data.remote.UnconfiguredStudyStore
import com.ncertpathshala.ai.domain.repository.NetworkMonitor
import com.ncertpathshala.ai.domain.sync.CloudStudyStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Chooses real or unconfigured account services for this build. */
@Module
@InstallIn(SingletonComponent::class)
object AccountModule {
    @Provides
    @Singleton
    fun authRepository(@ApplicationContext context: Context): AuthRepository =
        if (isFirebaseConfigured(context)) {
            FirebaseAuthRepository(FirebaseAuth.getInstance())
        } else {
            UnconfiguredAuthRepository()
        }

    @Provides
    @Singleton
    fun profileRepository(@ApplicationContext context: Context): ProfileRepository =
        if (isFirebaseConfigured(context)) {
            FirestoreProfileRepository(FirebaseFirestore.getInstance())
        } else {
            UnconfiguredProfileRepository()
        }

    @Provides
    @Singleton
    fun aiRepository(@ApplicationContext context: Context): AiRepository =
        if (isFirebaseConfigured(context)) {
            FirebaseAiRepository(FirebaseFunctions.getInstance(FUNCTIONS_REGION), FirebaseFirestore.getInstance())
        } else {
            UnconfiguredAiRepository()
        }

    @Provides
    @Singleton
    fun cloudStudyStore(@ApplicationContext context: Context): CloudStudyStore =
        if (isFirebaseConfigured(context)) {
            FirestoreStudyStore(FirebaseFirestore.getInstance())
        } else {
            UnconfiguredStudyStore()
        }

    @Provides
    fun networkMonitor(@ApplicationContext context: Context): NetworkMonitor = AndroidNetworkMonitor(context)

    @Provides
    fun languageStore(store: AppCompatLanguageStore): LanguageStore = store

    /** Firebase initialises itself only when google-services.json was part of the build. */
    private fun isFirebaseConfigured(context: Context) = FirebaseApp.getApps(context).isNotEmpty()
}
