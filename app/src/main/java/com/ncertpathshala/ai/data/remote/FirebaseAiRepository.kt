package com.ncertpathshala.ai.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.ncertpathshala.ai.domain.model.AiError
import com.ncertpathshala.ai.domain.model.AiResult
import com.ncertpathshala.ai.domain.model.DoubtAnswer
import com.ncertpathshala.ai.domain.model.DoubtRequest
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.repository.AiRepository
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.tasks.await

/** Must match REGION in functions/src/config.js. */
const val FUNCTIONS_REGION = "asia-south1"

/** An answer is checked by a second model pass, so allow more than the default minute. */
private const val TIMEOUT_SECONDS = 180L
private const val MAX_QUESTIONS = 50L

class FirebaseAiRepository(
    private val functions: FirebaseFunctions,
    private val firestore: FirebaseFirestore,
) : AiRepository {

    override suspend fun askDoubt(request: DoubtRequest): AiResult<DoubtAnswer> = guarded {
        val callable = functions.getHttpsCallable("askDoubt")
        callable.setTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        val response = callable.call(doubtPayload(request)).await()
        parseDoubtAnswer(response.data)?.let { AiResult.Success(it) }
            ?: AiResult.Failure(AiError.UNKNOWN)
    }

    override suspend fun publishedQuestions(chapterId: String): AiResult<List<McqQuestion>> = guarded {
        val snapshot = firestore.collection("publishedQuestions")
            .whereEqualTo("chapterId", chapterId)
            .limit(MAX_QUESTIONS)
            .get()
            .await()
        AiResult.Success(snapshot.documents.mapNotNull { parsePublishedQuestion(it.data.orEmpty()) })
    }

    private suspend fun <T> guarded(block: suspend () -> AiResult<T>): AiResult<T> = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        AiResult.Failure(aiError(error))
    }

    private fun aiError(error: Exception): AiError = when (error) {
        is FirebaseFunctionsException -> when (error.code) {
            FirebaseFunctionsException.Code.UNAUTHENTICATED -> AiError.SIGN_IN_REQUIRED
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> AiError.LIMIT_REACHED
            FirebaseFunctionsException.Code.NOT_FOUND -> AiError.NO_MATERIAL
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> AiError.REJECTED
            FirebaseFunctionsException.Code.UNAVAILABLE,
            FirebaseFunctionsException.Code.DEADLINE_EXCEEDED,
            -> AiError.NETWORK

            else -> AiError.UNKNOWN
        }

        is FirebaseFirestoreException -> when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            FirebaseFirestoreException.Code.UNAUTHENTICATED,
            -> AiError.SIGN_IN_REQUIRED

            FirebaseFirestoreException.Code.UNAVAILABLE -> AiError.NETWORK
            else -> AiError.UNKNOWN
        }

        else -> AiError.UNKNOWN
    }
}

class UnconfiguredAiRepository : AiRepository {
    override suspend fun askDoubt(request: DoubtRequest): AiResult<DoubtAnswer> =
        AiResult.Failure(AiError.NOT_CONFIGURED)

    override suspend fun publishedQuestions(chapterId: String): AiResult<List<McqQuestion>> =
        AiResult.Failure(AiError.NOT_CONFIGURED)
}
