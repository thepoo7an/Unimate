package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.domain.model.AppLanguage
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.roundToInt

@Serializable
enum class TermLoadLevel {
    LIGHT,
    BALANCED,
    HEAVY,
    INTENSE
}

enum class RecommendationKind {
    OVER_CREDIT_LIMIT,
    HEAVY_CORE_LOAD,
    OVERDUE_COURSES,
    DAILY_FOCUS_PLAN,
    STUDY_HOURS_PACE,
    GRADUATION_TIMELINE
}

data class OnboardingRecommendation(
    val kind: RecommendationKind,
    val isWarning: Boolean = false,
    val primaryValue: Int = 0,
    val secondaryValue: Int = 0
)

@Serializable
data class OnboardingPlanSnapshot(
    val loadLevel: TermLoadLevel = TermLoadLevel.BALANCED,
    val currentTermUnits: Int = 0,
    val creditCeiling: Int = 20,
    val weeklyStudyHours: Int = 0,
    val dailyPomodoros: Int = 2,
    val estimatedSemestersLeft: Int = 8,
    val remainingUnits: Int = 140
)

data class OnboardingAnalysis(
    val standing: AcademicStanding,
    val creditCeiling: Int,
    val targetTotalUnits: Int,
    val passedUnits: Int,
    val currentTermUnits: Int,
    val remainingUnits: Int,
    val progressFraction: Float,
    val estimatedSemestersLeft: Int,
    val loadLevel: TermLoadLevel,
    val weeklyStudyHours: Int,
    val dailyPomodoros: Int,
    val isOverCreditLimit: Boolean,
    val overdueCount: Int,
    val coreCourseCount: Int,
    val recommendations: List<OnboardingRecommendation>
) {
    fun toSnapshot(): OnboardingPlanSnapshot = OnboardingPlanSnapshot(
        loadLevel = loadLevel,
        currentTermUnits = currentTermUnits,
        creditCeiling = creditCeiling,
        weeklyStudyHours = weeklyStudyHours,
        dailyPomodoros = dailyPomodoros,
        estimatedSemestersLeft = estimatedSemestersLeft,
        remainingUnits = remainingUnits
    )
}

/**
 * Pure offline analyzer that transforms onboarding profile inputs (major, term, units,
 * selected courses, and optional GPA/passed units) into a tailored study and pacing plan.
 */
object OnboardingAnalyzer {

    fun defaultTargetUnits(level: DegreeLevel): Int = when (level) {
        DegreeLevel.ASSOCIATE -> 70
        DegreeLevel.BACHELOR -> 140
        DegreeLevel.MASTER -> 32
        DegreeLevel.PHD -> 36
    }

    fun analyze(
        degreeLevel: DegreeLevel,
        major: ResolvedMajorChart?,
        currentTerm: Int,
        currentTermUnits: Int,
        passedUnits: Int,
        priorGpa: Double?,
        selectedCurrentCodes: Set<String>,
        markedPassedCodes: Set<String>,
        isFinalTerm: Boolean = false
    ): OnboardingAnalysis {
        val safeUnits = currentTermUnits.coerceIn(0, 30)
        val targetTotal = major?.targets?.totalUnits?.takeIf { it > 0 } ?: defaultTargetUnits(degreeLevel)
        val safePassed = passedUnits.coerceIn(0, targetTotal)

        val (creditCeiling, standing) = NextTermPlannerCalculator.creditLimitForGpa(
            gpa = priorGpa,
            isFinalTerm = isFinalTerm
        )
        val isOverLimit = safeUnits > creditCeiling

        val remainingAfterCurrent = (targetTotal - safePassed - safeUnits).coerceAtLeast(0)
        val progressFraction = if (targetTotal > 0) {
            ((safePassed + safeUnits * 0.25f) / targetTotal.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val typicalPace = when (standing) {
            AcademicStanding.PROBATION -> 13.0
            AcademicStanding.HONOR_ROLL -> 19.0
            AcademicStanding.FINAL_TERM -> 18.0
            AcademicStanding.REGULAR -> 17.0
        }
        val estimatedSemestersLeft = if (remainingAfterCurrent == 0) {
            0
        } else {
            ceil(remainingAfterCurrent / typicalPace).toInt().coerceAtLeast(1)
        }

        val loadLevel = when {
            safeUnits <= 14 -> TermLoadLevel.LIGHT
            safeUnits <= 18 -> TermLoadLevel.BALANCED
            safeUnits <= 20 -> TermLoadLevel.HEAVY
            else -> TermLoadLevel.INTENSE
        }

        val selectedCatalogCourses = if (major != null) {
            major.courses.filter { it.code in selectedCurrentCodes }
        } else {
            emptyList()
        }
        val coreCourseCount = selectedCatalogCourses.count {
            it.category == DegreeCategory.CORE || it.category == DegreeCategory.SPECIALIZED
        }
        val overdueCount = if (major != null && currentTerm >= 2) {
            major.courses.count {
                it.recommendedTerm < currentTerm &&
                    it.code !in markedPassedCodes &&
                    it.code !in selectedCurrentCodes
            }
        } else {
            0
        }

        val studyMultiplier = when {
            coreCourseCount >= 4 -> 2.35
            coreCourseCount >= 2 -> 2.1
            else -> 1.85
        }
        val weeklyStudyHours = (safeUnits * studyMultiplier).roundToInt().coerceAtLeast(if (safeUnits > 0) 4 else 0)
        // Spread weekly self-study across 6 active days in 25-minute Pomodoro blocks
        val dailyPomodoros = if (weeklyStudyHours == 0) 2 else {
            ((weeklyStudyHours * 60.0) / (25.0 * 6.0)).roundToInt().coerceIn(2, 10)
        }

        val recs = buildList {
            if (isOverLimit) {
                add(
                    OnboardingRecommendation(
                        kind = RecommendationKind.OVER_CREDIT_LIMIT,
                        isWarning = true,
                        primaryValue = safeUnits - creditCeiling,
                        secondaryValue = creditCeiling
                    )
                )
            }
            if (coreCourseCount >= 3) {
                add(
                    OnboardingRecommendation(
                        kind = RecommendationKind.HEAVY_CORE_LOAD,
                        isWarning = true,
                        primaryValue = coreCourseCount
                    )
                )
            }
            if (overdueCount > 0) {
                add(
                    OnboardingRecommendation(
                        kind = RecommendationKind.OVERDUE_COURSES,
                        isWarning = true,
                        primaryValue = overdueCount
                    )
                )
            }
            add(
                OnboardingRecommendation(
                    kind = RecommendationKind.DAILY_FOCUS_PLAN,
                    primaryValue = dailyPomodoros
                )
            )
            add(
                OnboardingRecommendation(
                    kind = RecommendationKind.STUDY_HOURS_PACE,
                    primaryValue = weeklyStudyHours
                )
            )
            add(
                OnboardingRecommendation(
                    kind = RecommendationKind.GRADUATION_TIMELINE,
                    primaryValue = remainingAfterCurrent,
                    secondaryValue = estimatedSemestersLeft
                )
            )
        }

        return OnboardingAnalysis(
            standing = standing,
            creditCeiling = creditCeiling,
            targetTotalUnits = targetTotal,
            passedUnits = safePassed,
            currentTermUnits = safeUnits,
            remainingUnits = remainingAfterCurrent,
            progressFraction = progressFraction,
            estimatedSemestersLeft = estimatedSemestersLeft,
            loadLevel = loadLevel,
            weeklyStudyHours = weeklyStudyHours,
            dailyPomodoros = dailyPomodoros,
            isOverCreditLimit = isOverLimit,
            overdueCount = overdueCount,
            coreCourseCount = coreCourseCount,
            recommendations = recs
        )
    }

    /** Formats a localized display label for a course code/name list during onboarding. */
    fun majorDisplayName(major: ResolvedMajorChart, language: AppLanguage): String {
        return major.displayName(language)
    }
}
