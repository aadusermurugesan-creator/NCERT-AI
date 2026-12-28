package com.ncertpathshala.ai.feature.home

import androidx.annotation.StringRes
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea

// Maps domain values to localised labels, keeping Android resources out of the domain layer.

@get:StringRes
internal val SubjectArea.labelRes: Int
    get() = when (this) {
        SubjectArea.MATHEMATICS -> R.string.area_mathematics
        SubjectArea.SCIENCE -> R.string.area_science
        SubjectArea.SOCIAL_SCIENCE -> R.string.area_social_science
    }

@get:StringRes
internal val Subject.labelRes: Int
    get() = when (this) {
        Subject.ARITHMETIC -> R.string.subject_arithmetic
        Subject.ALGEBRA -> R.string.subject_algebra
        Subject.GEOMETRY -> R.string.subject_geometry
        Subject.STATISTICS -> R.string.subject_statistics
        Subject.PHYSICS -> R.string.subject_physics
        Subject.CHEMISTRY -> R.string.subject_chemistry
        Subject.BIOLOGY -> R.string.subject_biology
        Subject.HISTORY -> R.string.subject_history
        Subject.GEOGRAPHY -> R.string.subject_geography
        Subject.CIVICS -> R.string.subject_civics
        Subject.ECONOMICS -> R.string.subject_economics
    }
