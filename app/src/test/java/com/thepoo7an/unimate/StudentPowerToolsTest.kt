package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.AcademicStanding
import com.thepoo7an.unimate.domain.planning.ExamSurvivalCalculator
import com.thepoo7an.unimate.domain.planning.ExamTopicItem
import com.thepoo7an.unimate.domain.planning.FinalExamSurvivalCalculator
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.MajorCatalogPayload
import com.thepoo7an.unimate.domain.planning.NextTermPlannerCalculator
import com.thepoo7an.unimate.domain.planning.ScoreComponentInput
import com.thepoo7an.unimate.domain.planning.SurvivalStatus
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import kotlinx.coroutines.flow.first
import org.junit.Test
import java.io.File

class StudentPowerToolsTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadMajorCe() = MajorCatalogHelper.resolveMajors(
        json.decodeFromString<MajorCatalogPayload>(
            listOf(
                File("src/main/assets/major_charts.json"),
                File("app/src/main/assets/major_charts.json")
            ).first { it.exists() }.readText()
        )
    ).first { it.id == "ce" }

    // --- #3 Final Exam Survival Calculator ---

    @Test
    fun survivalCalc_achievableAndCriticalAndImpossibleAndSafe() {
        // 30% midterm = 10/20 -> 3.0 pts, 20% quiz = 10/20 -> 2.0 pts, total earned = 5.0, final = 50%
        // To pass (10.0), need 5.0/10.0 -> 10.0/20 on final (ACHIEVABLE)
        val passResult = FinalExamSurvivalCalculator.calculate(
            components = listOf(
                ScoreComponentInput("m", "Midterm", 30.0, 10.0, 20.0),
                ScoreComponentInput("q", "Quiz", 20.0, 10.0, 20.0)
            ),
            targetGrade = 10.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.ACHIEVABLE, passResult.status)
        assertEquals(10.0, passResult.requiredFinalScore, 0.01)
        assertEquals(50.0, passResult.finalWeightPercent, 0.01)

        // Already achieved (midterm 50% with 20/20 -> 10 pts)
        val safeResult = FinalExamSurvivalCalculator.calculate(
            components = listOf(ScoreComponentInput("m", "Midterm", 50.0, 20.0, 20.0)),
            targetGrade = 10.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.SAFE_ALREADY_ACHIEVED, safeResult.status)
        assertEquals(0.0, safeResult.requiredFinalScore, 0.01)

        // Critical (need 16+/20 -> >= 80% of max)
        val criticalResult = FinalExamSurvivalCalculator.calculate(
            components = listOf(ScoreComponentInput("m", "Midterm", 50.0, 4.0, 20.0)),
            targetGrade = 10.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.CRITICAL, criticalResult.status)
        assertEquals(16.0, criticalResult.requiredFinalScore, 0.01)

        // Impossible (need > 20/20)
        val impossibleResult = FinalExamSurvivalCalculator.calculate(
            components = listOf(ScoreComponentInput("m", "Midterm", 60.0, 0.0, 20.0)),
            targetGrade = 10.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.IMPOSSIBLE, impossibleResult.status)
        assertEquals(8.0, impossibleResult.maxAchievableGrade, 0.01)
    }

    @Test
    fun survivalCalc_zeroFinalWeightHandledCleanly() {
        val safeNoFinal = FinalExamSurvivalCalculator.calculate(
            components = listOf(ScoreComponentInput("p", "Project", 100.0, 14.0, 20.0)),
            targetGrade = 12.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.SAFE_ALREADY_ACHIEVED, safeNoFinal.status)
        assertEquals(0.0, safeNoFinal.finalWeightPercent, 0.01)

        val failNoFinal = FinalExamSurvivalCalculator.calculate(
            components = listOf(ScoreComponentInput("p", "Project", 100.0, 8.0, 20.0)),
            targetGrade = 10.0,
            maxGrade = 20.0
        )
        assertEquals(SurvivalStatus.IMPOSSIBLE, failNoFinal.status)
    }

    // --- #4 Exam Survival / Cram Mode ---

    @Test
    fun examSurvival_sortsFlagsBackToBackAndComputesMastery() {
        val now = 1_700_000_000_000L
        val hourMs = 3_600_000L
        val courseA = Course("c1", "s1", "CE101", "ریاضی", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, createdAt = 0L, updatedAt = 0L)
        val courseB = Course("c2", "s1", "CE102", "فیزیک", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, createdAt = 0L, updatedAt = 0L)
        val courseC = Course("c3", "s1", "CE103", "مدار", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, createdAt = 0L, updatedAt = 0L)

        val examEarly = Assessment("e1", "c1", AssessmentType.FINAL, "Final A", now + 20 * hourMs, 0, "", "", null, 20.0, 50.0, 0L, 0L)
        val examClose = Assessment("e2", "c2", AssessmentType.FINAL, "Final B", now + 44 * hourMs, 0, "", "", null, 20.0, 50.0, 0L, 0L)
        val examFar = Assessment("e3", "c3", AssessmentType.MIDTERM, "Mid C", now + 200 * hourMs, 0, "", "", null, 20.0, 30.0, 0L, 0L)
        val pastExam = Assessment("e4", "c3", AssessmentType.QUIZ, "Old Quiz", now - 10 * hourMs, 0, "", "", null, 20.0, 10.0, 0L, 0L)

        val topics = mapOf(
            "e1" to listOf(
                ExamTopicItem("t1", "Ch1", isDone = true),
                ExamTopicItem("t2", "Ch2", isDone = false)
            )
        )

        val plans = ExamSurvivalCalculator.buildPlans(
            assessments = listOf(examFar, examClose, pastExam, examEarly),
            courses = listOf(courseA, courseB, courseC),
            topicsByExamId = topics,
            nowMillis = now
        )

        assertEquals(3, plans.size)
        assertEquals("e1", plans[0].exam.id)
        assertTrue(plans[0].isUrgent)
        assertTrue(plans[0].isBackToBack)
        assertEquals(0.5f, plans[0].masteryFraction, 0.01f)
        assertTrue(plans[0].recommendedPomodoros >= 2)

        assertEquals("e2", plans[1].exam.id)
        assertTrue(plans[1].isBackToBack)

        assertEquals("e3", plans[2].exam.id)
        assertFalse(plans[2].isUrgent)
        assertFalse(plans[2].isBackToBack)
    }

    // --- #5 Next-Term Registration Planner ---

    @Test
    fun nextTermPlanner_enforcesGpaCreditLimits() {
        assertEquals(14 to AcademicStanding.PROBATION, NextTermPlannerCalculator.creditLimitForGpa(11.5, isFinalTerm = false))
        assertEquals(20 to AcademicStanding.REGULAR, NextTermPlannerCalculator.creditLimitForGpa(14.0, isFinalTerm = false))
        assertEquals(24 to AcademicStanding.HONOR_ROLL, NextTermPlannerCalculator.creditLimitForGpa(17.25, isFinalTerm = false))
        assertEquals(24 to AcademicStanding.FINAL_TERM, NextTermPlannerCalculator.creditLimitForGpa(11.0, isFinalTerm = true))
        assertEquals(20 to AcademicStanding.REGULAR, NextTermPlannerCalculator.creditLimitForGpa(null, isFinalTerm = false))
    }

    @Test
    fun nextTermPlanner_prioritizesOverdueChecksPrereqsAndDetectsOverLimit() {
        val ce = loadMajorCe()
        val term1 = ce.courses.filter { it.recommendedTerm == 1 }
        val overdueCourse = term1.first()
        val cleared = term1.drop(1).mapIndexed { idx, c ->
            Course(
                id = "c_$idx",
                semesterId = "s1",
                code = c.code,
                name = c.nameFa,
                units = c.units,
                type = c.type,
                instructor = "",
                status = CourseStatus.PASSED,
                createdAt = 0L,
                updatedAt = 0L
            )
        }

        val summary = NextTermPlannerCalculator.summarize(
            major = ce,
            currentTerm = 1,
            allCourses = cleared,
            selectedCodes = ce.courses.filter { it.recommendedTerm in 2..4 }.sortedByDescending { it.units }.take(6).map { it.code }.toSet(),
            gpa = 11.2, // Probation -> max 14 units
            isFinalTerm = false,
            language = AppLanguage.PERSIAN
        )

        assertEquals(14, summary.creditLimit)
        assertEquals(AcademicStanding.PROBATION, summary.standing)
        assertEquals(overdueCourse.code, summary.candidates.first().course.code)
        assertTrue(summary.candidates.first().isOverdue)
        assertTrue(summary.isOverLimit)

        // Course requiring the unpassed overdue course should be flagged locked
        val dependent = ce.courses.firstOrNull { overdueCourse.code in it.prerequisiteCodes }
        if (dependent != null) {
            val candidate = summary.candidates.first { it.course.code == dependent.code }
            assertFalse(candidate.isUnlocked)
            assertTrue(candidate.missingPrerequisites.isNotEmpty())
        }
    }

    @Test
    fun examEveReminder_prefersSevenPmPreviousDayAndFallsBackToThreeHoursBefore() {
        val zone = java.time.ZoneId.of("UTC")
        val examDate = java.time.LocalDate.of(2026, 6, 15)
        val examDateMillis = examDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val examStartMinutes = 9 * 60 // 09:00

        // Case 1: Now is 2 days earlier -> schedules 2026-06-14 19:00 UTC
        val twoDaysBefore = java.time.ZonedDateTime.of(2026, 6, 13, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val expectedEve = java.time.ZonedDateTime.of(2026, 6, 14, 19, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            expectedEve,
            com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler.computeExamEveReminderMillis(
                examDateMillis, examStartMinutes, twoDaysBefore, zone
            )
        )

        // Case 2: 19:00 already passed (it is 2026-06-15 04:00) -> schedules 3h before = 06:00 UTC
        val examMorning = java.time.ZonedDateTime.of(2026, 6, 15, 4, 0, 0, 0, zone).toInstant().toEpochMilli()
        val expectedThreeHours = java.time.ZonedDateTime.of(2026, 6, 15, 6, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            expectedThreeHours,
            com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler.computeExamEveReminderMillis(
                examDateMillis, examStartMinutes, examMorning, zone
            )
        )

        // Case 3: Exam already passed -> null
        val afterExam = java.time.ZonedDateTime.of(2026, 6, 15, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            null,
            com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler.computeExamEveReminderMillis(
                examDateMillis, examStartMinutes, afterExam, zone
            )
        )
    }

    @Test
    fun studentProfile_persistsAndClearsCustomMajorWhenCatalogSelected() = kotlinx.coroutines.test.runTest {
        val stateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            androidx.datastore.preferences.core.emptyPreferences()
        )
        val inMemoryStore = object : androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> {
            override val data = stateFlow
            override suspend fun updateData(
                transform: suspend (androidx.datastore.preferences.core.Preferences) -> androidx.datastore.preferences.core.Preferences
            ): androidx.datastore.preferences.core.Preferences {
                val updated = transform(stateFlow.value)
                stateFlow.value = updated
                return updated
            }
        }
        val roadmapStore = com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore(inMemoryStore)

        roadmapStore.saveStudentProfile(
            com.thepoo7an.unimate.data.preferences.StudentProfile(
                fullName = "  پویان رضایی ",
                universityName = "دانشگاه آزاد",
                studentId = "402123456",
                entryYear = "1402",
                degreeLevel = com.thepoo7an.unimate.data.preferences.DegreeLevel.MASTER,
                selectedMajorId = null,
                customMajorName = "هوش مصنوعی",
                currentTerm = 3
            )
        )
        val customSaved = roadmapStore.studentProfile.first()
        assertEquals("پویان رضایی", customSaved.fullName)
        assertEquals("پ", customSaved.avatarInitial)
        assertEquals("هوش مصنوعی", customSaved.customMajorName)
        assertEquals(3, customSaved.currentTerm)
        assertEquals(com.thepoo7an.unimate.data.preferences.DegreeLevel.MASTER, customSaved.degreeLevel)
        assertTrue(customSaved.isComplete)

        roadmapStore.saveStudentProfile(
            customSaved.copy(selectedMajorId = "ce_iau", currentTerm = 4)
        )
        val catalogSaved = roadmapStore.studentProfile.first()
        assertEquals("ce_iau", catalogSaved.selectedMajorId)
        assertEquals("", catalogSaved.customMajorName)
        assertEquals(4, catalogSaved.currentTerm)
    }

    @Test
    fun onboardingAnalyzer_detectsOverLimitAndComputesTailoredPlan() {
        val analysis = com.thepoo7an.unimate.domain.planning.OnboardingAnalyzer.analyze(
            degreeLevel = com.thepoo7an.unimate.data.preferences.DegreeLevel.BACHELOR,
            major = null,
            currentTerm = 5,
            currentTermUnits = 22,
            passedUnits = 72,
            priorGpa = 14.5, // regular standing -> max 20
            selectedCurrentCodes = emptySet(),
            markedPassedCodes = emptySet()
        )
        assertEquals(20, analysis.creditCeiling)
        assertTrue(analysis.isOverCreditLimit)
        assertEquals(com.thepoo7an.unimate.domain.planning.TermLoadLevel.INTENSE, analysis.loadLevel)
        assertEquals(46, analysis.remainingUnits)
        assertEquals(3, analysis.estimatedSemestersLeft)
        assertTrue(analysis.dailyPomodoros >= 2)
        assertTrue(
            analysis.recommendations.any {
                it.kind == com.thepoo7an.unimate.domain.planning.RecommendationKind.OVER_CREDIT_LIMIT && it.isWarning
            }
        )
    }

    @Test
    fun curriculumMapBuilder_resolvesStatusesAndBottlenecks() {
        val ce = loadMajorCe()
        val firstTermCourses = ce.courses.filter { it.recommendedTerm == 1 }.mapIndexed { idx, c ->
            Course(
                id = "t1_$idx",
                semesterId = "sem1",
                code = c.code,
                name = c.nameFa,
                units = c.units,
                type = c.type,
                instructor = "",
                status = CourseStatus.PASSED,
                finalGrade = 17.0,
                countInGpa = true,
                createdAt = 0L,
                updatedAt = 0L
            )
        }
        val map = com.thepoo7an.unimate.domain.planning.CurriculumMapBuilder.build(ce, firstTermCourses)
        assertEquals(firstTermCourses.size, map.passedCount)
        assertTrue(map.terms.isNotEmpty())
        assertTrue(map.lockedCount > 0)
        assertTrue(map.availableCount > 0)
    }

    @Test
    fun autoCramScheduleBuilder_distributesPomodorosAndTopicsAcrossDays() {
        val now = 1_750_000_000_000L
        val dayMs = 86_400_000L
        val plans = ExamSurvivalCalculator.buildPlans(
            assessments = listOf(
                Assessment("a1", "c1", AssessmentType.FINAL, "فیزیک", now + 2 * dayMs, 9 * 60, "", "", null, 20.0, 50.0, 0L, 0L),
                Assessment("a2", "c2", AssessmentType.FINAL, "ریاضی", now + 4 * dayMs, 9 * 60, "", "", null, 20.0, 50.0, 0L, 0L)
            ),
            courses = listOf(
                Course("c1", "s1", "P1", "فیزیک ۱", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, createdAt = 0L, updatedAt = 0L),
                Course("c2", "s1", "M1", "ریاضی ۱", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, createdAt = 0L, updatedAt = 0L)
            ),
            topicsByExamId = mapOf(
                "a1" to listOf(ExamTopicItem("t1", "سینماتیک", false), ExamTopicItem("t2", "دینامیک", false)),
                "a2" to listOf(ExamTopicItem("t3", "مشتق", false))
            ),
            nowMillis = now
        )
        val schedule = com.thepoo7an.unimate.domain.planning.AutoCramScheduleBuilder.buildDailySchedule(plans, now, maxDailyPomodoros = 8)
        assertTrue(schedule.isNotEmpty())
        assertTrue(schedule.sumOf { it.totalPomodoros } >= plans.sumOf { it.recommendedPomodoros })
        assertTrue(schedule.flatMap { it.tasks }.any { it.focusTopicTitle == "سینماتیک" })
    }

    @Test
    fun studyStreakCalculator_computesConsecutiveDaysAndBadges() {
        val zone = java.time.ZoneId.of("UTC")
        val dayMs = 86_400_000L
        val today = java.time.ZonedDateTime.of(2026, 6, 15, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        val sessions = listOf(
            com.thepoo7an.unimate.domain.planning.FocusSession("c1", 25, today),
            com.thepoo7an.unimate.domain.planning.FocusSession("c1", 25, today - dayMs),
            com.thepoo7an.unimate.domain.planning.FocusSession("c2", 25, today - 2 * dayMs)
        )
        val summary = com.thepoo7an.unimate.domain.planning.StudyStreakCalculator.compute(
            sessions = sessions,
            activeCourseCount = 4,
            nowMillis = today,
            zone = zone
        )
        assertEquals(3, summary.currentStreakDays)
        assertEquals(3, summary.longestStreakDays)
        assertEquals(75, summary.totalMinutes)
        assertTrue(com.thepoo7an.unimate.domain.planning.StudyBadgeKind.FIRST_FOCUS in summary.earnedBadges)
        assertTrue(com.thepoo7an.unimate.domain.planning.StudyBadgeKind.STREAK_3_DAYS in summary.earnedBadges)
        assertTrue(com.thepoo7an.unimate.domain.planning.StudyBadgeKind.FIFTY_MINUTES in summary.earnedBadges)
        assertTrue(com.thepoo7an.unimate.domain.planning.StudyBadgeKind.ACTIVE_TERM in summary.earnedBadges)
    }
}
