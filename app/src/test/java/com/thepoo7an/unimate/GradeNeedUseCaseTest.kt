package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.usecase.GradeNeedResult
import com.thepoo7an.unimate.domain.usecase.GradeNeedUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeNeedUseCaseTest {

    private val useCase = GradeNeedUseCase()

    private fun exam(id: String, score: Double?, maxScore: Double = 20.0, weight: Double, deletedAt: Long? = null) =
        Assessment(
            id = id,
            courseId = "c1",
            type = AssessmentType.MIDTERM,
            title = id,
            date = 0L,
            startTime = 540,
            location = "",
            seatNumber = "",
            score = score,
            maxScore = maxScore,
            weight = weight,
            createdAt = 0L,
            updatedAt = 0L,
            deletedAt = deletedAt,
        )

    @Test
    fun `weights that do not total 100 are reported`() {
        val result = useCase(
            listOf(exam("a", 15.0, weight = 40.0), exam("b", null, weight = 40.0)),
            targetGrade = 16.0,
            maxGrade = 20.0,
        )
        assertEquals(GradeNeedResult.WeightsNotHundred(80.0), result)
    }

    @Test
    fun `computes the required score on the remaining weight`() {
        // 40% already earned 15/20 -> 6 of 20. Target 16 -> remaining 60% must give 10 of 20.
        val result = useCase(
            listOf(exam("a", 15.0, weight = 40.0), exam("b", null, weight = 60.0)),
            targetGrade = 16.0,
            maxGrade = 20.0,
        ) as GradeNeedResult.Ok
        assertEquals(6.0, result.earned, 1e-9)
        assertEquals(16.6666666, result.requiredOnMaxGrade, 1e-5)
        assertEquals(83.333333, result.requiredPercent, 1e-4)
    }

    @Test
    fun `unreachable, already reached and no remaining are distinct`() {
        val unreachable = useCase(
            listOf(exam("a", 2.0, weight = 50.0), exam("b", null, weight = 50.0)),
            targetGrade = 19.0,
            maxGrade = 20.0,
        )
        assertTrue(unreachable is GradeNeedResult.Unreachable)

        val reached = useCase(
            listOf(exam("a", 20.0, weight = 50.0), exam("b", null, weight = 50.0)),
            targetGrade = 10.0,
            maxGrade = 20.0,
        )
        assertTrue(reached is GradeNeedResult.AlreadyReached)

        val done = useCase(
            listOf(exam("a", 12.0, weight = 100.0)),
            targetGrade = 10.0,
            maxGrade = 20.0,
        )
        assertTrue(done is GradeNeedResult.NoRemaining)
    }

    @Test
    fun `empty list and zero weights report no weights`() {
        assertEquals(GradeNeedResult.NoWeights, useCase(emptyList(), 10.0, 20.0))
        assertEquals(
            GradeNeedResult.NoWeights,
            useCase(listOf(exam("a", null, weight = 0.0)), 10.0, 20.0),
        )
    }

    @Test
    fun `deleted exams are ignored and invalid input is rejected`() {
        val result = useCase(
            listOf(
                exam("a", null, weight = 100.0),
                exam("gone", 0.0, weight = 70.0, deletedAt = 1L),
            ),
            targetGrade = 15.0,
            maxGrade = 20.0,
        )
        assertTrue(result is GradeNeedResult.Ok)

        assertEquals(GradeNeedResult.InvalidInput, useCase(listOf(exam("a", null, weight = 100.0)), Double.NaN, 20.0))
        assertEquals(GradeNeedResult.InvalidInput, useCase(listOf(exam("a", null, weight = 100.0)), 10.0, 0.0))
        assertEquals(
            GradeNeedResult.InvalidInput,
            useCase(listOf(exam("a", null, maxScore = 0.0, weight = 100.0)), 10.0, 20.0),
        )
    }
}
