package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.Assessment
import javax.inject.Inject
import kotlin.math.abs

sealed interface GradeNeedResult {
    data object InvalidInput : GradeNeedResult
    data object NoWeights : GradeNeedResult
    data class WeightsNotHundred(val weightSum: Double) : GradeNeedResult
    data class NoRemaining(val earned: Double) : GradeNeedResult
    data class AlreadyReached(val earned: Double, val maxPossible: Double) : GradeNeedResult
    data class Unreachable(val earned: Double, val maxPossible: Double) : GradeNeedResult
    data class Ok(
        val earned: Double,
        val maxPossible: Double,
        val requiredOnMaxGrade: Double,
        val requiredPercent: Double
    ) : GradeNeedResult
}

/**
 * Grade needed on the remaining exams of one course. Mirrors `requiredScoreForTarget` in
 * web/js/planning.js, so both platforms give the same answer (see shared/fixtures).
 *
 * Each exam contributes `score / maxScore * maxGrade * weight / 100` to the course grade.
 * Weights must total 100 so the remaining weight is well defined.
 */
class GradeNeedUseCase @Inject constructor() {

    operator fun invoke(
        assessments: List<Assessment>,
        targetGrade: Double,
        maxGrade: Double
    ): GradeNeedResult {
        if (!targetGrade.isFinite() || !maxGrade.isFinite() || maxGrade <= 0.0) {
            return GradeNeedResult.InvalidInput
        }
        val live = assessments.filter { it.deletedAt == null }
        if (live.any { it.maxScore <= 0.0 || !it.maxScore.isFinite() }) {
            return GradeNeedResult.InvalidInput
        }
        if (live.isEmpty()) return GradeNeedResult.NoWeights

        var weightSum = 0.0
        var remainingWeight = 0.0
        var earned = 0.0
        for (a in live) {
            val w = if (a.weight.isFinite()) a.weight else 0.0
            weightSum += w
            val score = a.score
            if (score == null) {
                remainingWeight += w
            } else {
                earned += (score / a.maxScore) * maxGrade * (w / 100.0)
            }
        }
        if (weightSum == 0.0) return GradeNeedResult.NoWeights
        if (abs(weightSum - 100.0) > WEIGHT_EPSILON) return GradeNeedResult.WeightsNotHundred(weightSum)
        if (remainingWeight <= 0.0) return GradeNeedResult.NoRemaining(earned)

        val maxPossible = earned + (remainingWeight / 100.0) * maxGrade
        val requiredOnMaxGrade = (targetGrade - earned) / (remainingWeight / 100.0)
        return when {
            requiredOnMaxGrade <= 0.0 -> GradeNeedResult.AlreadyReached(earned, maxPossible)
            requiredOnMaxGrade > maxGrade -> GradeNeedResult.Unreachable(earned, maxPossible)
            else -> GradeNeedResult.Ok(
                earned = earned,
                maxPossible = maxPossible,
                requiredOnMaxGrade = requiredOnMaxGrade,
                requiredPercent = requiredOnMaxGrade / maxGrade * 100.0
            )
        }
    }

    private companion object {
        const val WEIGHT_EPSILON = 1e-9
    }
}
