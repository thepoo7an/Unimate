package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.GradingRules
import javax.inject.Inject

enum class GradingRuleValidationError {
    INVALID_MAX_GRADE,
    INVALID_PASSING_GRADE,
    INVALID_PROBATION_THRESHOLD,
    INVALID_TOTAL_SESSIONS,
    INVALID_MAX_ABSENCES
}

sealed interface GradingRuleValidationResult {
    data object Valid : GradingRuleValidationResult
    data class Invalid(val error: GradingRuleValidationError) : GradingRuleValidationResult
}

/**
 * Validates university-specific grading and attendance rules before persisting to DataStore.
 */
class ValidateGradingRulesUseCase @Inject constructor() {
    operator fun invoke(rules: GradingRules): GradingRuleValidationResult {
        if (rules.maxGrade <= 0.0 || rules.maxGrade > 1000.0 || rules.maxGrade.isNaN()) {
            return GradingRuleValidationResult.Invalid(GradingRuleValidationError.INVALID_MAX_GRADE)
        }
        if (rules.passingGrade <= 0.0 || rules.passingGrade > rules.maxGrade || rules.passingGrade.isNaN()) {
            return GradingRuleValidationResult.Invalid(GradingRuleValidationError.INVALID_PASSING_GRADE)
        }
        if (rules.probationThreshold <= 0.0 || rules.probationThreshold > rules.maxGrade || rules.probationThreshold.isNaN()) {
            return GradingRuleValidationResult.Invalid(GradingRuleValidationError.INVALID_PROBATION_THRESHOLD)
        }
        if (rules.totalSessionsPerCourse < 1 || rules.totalSessionsPerCourse > 100) {
            return GradingRuleValidationResult.Invalid(GradingRuleValidationError.INVALID_TOTAL_SESSIONS)
        }
        if (rules.maxAbsences < 0 || rules.maxAbsences > rules.totalSessionsPerCourse) {
            return GradingRuleValidationResult.Invalid(GradingRuleValidationError.INVALID_MAX_ABSENCES)
        }
        return GradingRuleValidationResult.Valid
    }
}
