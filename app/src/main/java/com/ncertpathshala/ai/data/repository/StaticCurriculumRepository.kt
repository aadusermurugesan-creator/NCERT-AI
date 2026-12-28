package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Fixed class and subject list. It holds no NCERT lesson content.
 * Phase 4 replaces this with a Room-backed repository.
 */
class StaticCurriculumRepository @Inject constructor() : CurriculumRepository {
    override fun observeCurriculum(): Flow<Curriculum> = flowOf(
        Curriculum(
            classLevels = (6..12).toList(),
            subjectsByArea = Subject.entries.groupBy { it.area },
        ),
    )
}
