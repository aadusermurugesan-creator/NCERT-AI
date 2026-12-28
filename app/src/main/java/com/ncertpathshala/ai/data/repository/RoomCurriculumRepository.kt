package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.core.database.ContentDao
import com.ncertpathshala.ai.data.content.ContentInitializer
import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** The class and subject list, read from the database. */
class RoomCurriculumRepository @Inject constructor(
    private val dao: ContentDao,
    private val initializer: ContentInitializer,
) : CurriculumRepository {
    override fun observeCurriculum(): Flow<Curriculum> = flow {
        initializer.ensureReady()
        emitAll(
            combine(dao.observeClassLevels(), dao.observeSubjectIds()) { levels, ids ->
                val subjects = ids.mapNotNull { id -> Subject.entries.firstOrNull { it.name == id } }
                Curriculum(classLevels = levels, subjectsByArea = subjects.groupBy { it.area })
            },
        )
    }
}
