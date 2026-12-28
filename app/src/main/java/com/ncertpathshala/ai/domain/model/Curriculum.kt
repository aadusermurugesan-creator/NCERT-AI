package com.ncertpathshala.ai.domain.model

/** The three subject areas the app covers. */
enum class SubjectArea { MATHEMATICS, SCIENCE, SOCIAL_SCIENCE }

/** Subjects (or mathematics branches), each belonging to one [SubjectArea]. */
enum class Subject(val area: SubjectArea) {
    ARITHMETIC(SubjectArea.MATHEMATICS),
    ALGEBRA(SubjectArea.MATHEMATICS),
    GEOMETRY(SubjectArea.MATHEMATICS),
    STATISTICS(SubjectArea.MATHEMATICS),
    PHYSICS(SubjectArea.SCIENCE),
    CHEMISTRY(SubjectArea.SCIENCE),
    BIOLOGY(SubjectArea.SCIENCE),
    HISTORY(SubjectArea.SOCIAL_SCIENCE),
    GEOGRAPHY(SubjectArea.SOCIAL_SCIENCE),
    CIVICS(SubjectArea.SOCIAL_SCIENCE),
    ECONOMICS(SubjectArea.SOCIAL_SCIENCE),
}

/** The scope of the app: which classes and subjects it is built around. */
data class Curriculum(
    val classLevels: List<Int>,
    val subjectsByArea: Map<SubjectArea, List<Subject>>,
)
