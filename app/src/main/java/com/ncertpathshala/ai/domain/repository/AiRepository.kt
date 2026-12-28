package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.AiResult
import com.ncertpathshala.ai.domain.model.DoubtAnswer
import com.ncertpathshala.ai.domain.model.DoubtRequest
import com.ncertpathshala.ai.domain.model.McqQuestion

/** AI features. Neither function throws, except for cancellation. */
interface AiRepository {
    suspend fun askDoubt(request: DoubtRequest): AiResult<DoubtAnswer>

    /** AI-generated questions that a reviewer approved. They are never previous-year questions. */
    suspend fun publishedQuestions(chapterId: String): AiResult<List<McqQuestion>>
}
