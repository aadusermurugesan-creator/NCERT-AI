package com.ncertpathshala.ai.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.ncertpathshala.ai.domain.sync.CloudStudyStore
import kotlinx.coroutines.tasks.await

/** Study data lives under users/{uid}. Security rules limit access to that user. */
class FirestoreStudyStore(private val firestore: FirebaseFirestore) : CloudStudyStore {
    override suspend fun list(uid: String, collection: String): List<Map<String, Any?>> =
        user(uid).collection(collection).get(Source.SERVER).await().documents.mapNotNull { it.data }

    override suspend fun write(uid: String, collection: String, id: String, fields: Map<String, Any>) {
        user(uid).collection(collection).document(id).set(fields).await()
    }

    private fun user(uid: String) = firestore.collection("users").document(uid)
}

class UnconfiguredStudyStore : CloudStudyStore {
    override suspend fun list(uid: String, collection: String): List<Map<String, Any?>> =
        error("Firebase is not configured")

    override suspend fun write(uid: String, collection: String, id: String, fields: Map<String, Any>): Unit =
        error("Firebase is not configured")
}
