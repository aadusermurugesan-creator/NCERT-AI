package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.Curriculum
import kotlinx.coroutines.flow.Flow

interface CurriculumRepository {
    fun observeCurriculum(): Flow<Curriculum>
}
