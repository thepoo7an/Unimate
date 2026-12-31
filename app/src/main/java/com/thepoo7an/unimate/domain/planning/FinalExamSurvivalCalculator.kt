package com.thepoo7an.unimate.domain.planning

import kotlin.math.max

data class ScoreComponentInput(
    val id: String,
    val label: String,
    val weightPercent: Double,
    val score: Double?,
    val maxScore: Double = 20.0
)

enum class SurvivalStatus {
    SAFE_ALREADY_ACHIEVED,
    ACHIEVABLE,
    CRITICAL,
    IMPOSSIBLE
}

data class FinalExamSurvivalResult(
    val finalWeightPercent: Double,
    val completedWeightPercent: Double,
    val earnedPointsOutOfMax: Double,
    val maxAchievableGrade: Double,
    val requiredFinalScore: Double,
    val requiredFinalFraction: Float,
    val status: SurvivalStatus
)

/**
 * Pure calculator answering "What score do I need on the final exam to pass or hit my target?"
 * Supports Iranian 0..20 grading or any custom [maxGrade] scale.
 */
object FinalExamSurvivalCalculator {

    fun calculate(
        components: List<ScoreComponentInput>,
        targetGrade: Double,
        maxGrade: Double = 20.0
    ): FinalExamSurvivalResult {
        val safeMax = maxGrade.coerceAtLeast(1.0)
        val safeTarget = targetGrade.coerceIn(0.0, safeMax)

        var completedWeight = 0.0
        var earnedRatio = 0.0 // fraction of total course grade earned so far (0..1)

        for (comp in components) {
            val weight = comp.weightPercent.coerceIn(0.0, 100.0)
            val score = comp.score ?: continue
            val compMax = comp.maxScore.coerceAtLeast(0.01)
            val ratio = (score / compMax).coerceIn(0.0, 1.0)
            completedWeight += weight
            earnedRatio += ratio * (weight / 100.0)
        }

        val clampedCompletedWeight = completedWeight.coerceIn(0.0, 100.0)
        val finalWeight = (100.0 - clampedCompletedWeight).coerceAtLeast(0.0)
        val earnedOutOfMax = earnedRatio * safeMax
        val maxAchievable = ((earnedRatio + finalWeight / 100.0) * safeMax).coerceIn(0.0, safeMax)

        if (finalWeight <= 0.01) {
            val status = if (earnedOutOfMax >= safeTarget - 1e-6) {
                SurvivalStatus.SAFE_ALREADY_ACHIEVED
            } else {
                SurvivalStatus.IMPOSSIBLE
            }
            return FinalExamSurvivalResult(
                finalWeightPercent = 0.0,
                completedWeightPercent = clampedCompletedWeight,
                earnedPointsOutOfMax = earnedOutOfMax,
                maxAchievableGrade = earnedOutOfMax,
                requiredFinalScore = 0.0,
                requiredFinalFraction = 0f,
                status = status
            )
        }

        val targetRatio = safeTarget / safeMax
        val remainingRatioNeeded = targetRatio - earnedRatio
        val requiredFinalScore = (remainingRatioNeeded / (finalWeight / 100.0)) * safeMax
        val requiredFraction = (requiredFinalScore / safeMax).toFloat().coerceIn(0f, 1f)

        val status = when {
            requiredFinalScore <= 1e-6 -> SurvivalStatus.SAFE_ALREADY_ACHIEVED
            requiredFinalScore > safeMax + 1e-6 -> SurvivalStatus.IMPOSSIBLE
            requiredFinalScore >= safeMax * 0.80 -> SurvivalStatus.CRITICAL
            else -> SurvivalStatus.ACHIEVABLE
        }

        return FinalExamSurvivalResult(
            finalWeightPercent = finalWeight,
            completedWeightPercent = clampedCompletedWeight,
            earnedPointsOutOfMax = earnedOutOfMax,
            maxAchievableGrade = maxAchievable,
            requiredFinalScore = max(0.0, requiredFinalScore),
            requiredFinalFraction = requiredFraction,
            status = status
        )
    }
}
