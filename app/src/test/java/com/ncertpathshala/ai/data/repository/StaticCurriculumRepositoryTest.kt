package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StaticCurriculumRepositoryTest {
    private val repository = StaticCurriculumRepository()

    @Test
    fun coversClassesSixToTwelve() = runTest {
        val curriculum = repository.observeCurriculum().first()

        assertEquals(listOf(6, 7, 8, 9, 10, 11, 12), curriculum.classLevels)
    }

    @Test
    fun groupsEverySubjectUnderItsArea() = runTest {
        val grouped = repository.observeCurriculum().first().subjectsByArea

        assertEquals(SubjectArea.entries.toSet(), grouped.keys)
        assertEquals(Subject.entries.toList(), grouped.values.flatten())
        assertEquals(
            listOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.BIOLOGY),
            grouped[SubjectArea.SCIENCE],
        )
    }
}
