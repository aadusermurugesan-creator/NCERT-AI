package com.ncertpathshala.ai.data.remote

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import kotlinx.coroutines.tasks.await

/** Stores each profile at users/{uid}. Security rules limit access to that user. */
class FirestoreProfileRepository(private val firestore: FirebaseFirestore) : ProfileRepository {

    override suspend fun load(uid: String): StudentProfile? {
        // Server only: a cached "not found" must not lead to overwriting the real profile.
        val snapshot = document(uid).get(Source.SERVER).await()
        return snapshot.data?.let(::profileFromDocument)
    }

    override suspend fun save(uid: String, profile: StudentProfile) {
        val fields = profile.toDocument() + ("updatedAt" to FieldValue.serverTimestamp())
        document(uid).set(fields).await()
    }

    private fun document(uid: String) = firestore.collection("users").document(uid)
}
