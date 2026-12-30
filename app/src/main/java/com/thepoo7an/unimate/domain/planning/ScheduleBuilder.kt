package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.WeekType
import kotlinx.serialization.Serializable

enum class SchedulePreference {
    BALANCED,
    FEWEST_DAYS,
    NO_EARLY_MORNING,
    COMPACT_GAPS
}

@Serializable
data class DraftSlot(
    val dayOfWeek: Int,
    val startTime: Int,
    val endTime: Int,
    val location: String = "",
    val weekType: WeekType = WeekType.EVERY
)

@Serializable
data class DraftSection(
    val id: String,
    val label: String,
    val instructor: String = "",
    val slots: List<DraftSlot> = emptyList()
)

@Serializable
data class DraftCourse(
    val id: String,
    val name: String,
    val units: Int = 3,
    val options: List<DraftSection> = emptyList()
)

data class ChosenSection(
    val course: DraftCourse,
    val section: DraftSection
)

data class ScheduleCombination(
    val selections: List<ChosenSection>,
    val activeDaysCount: Int,
    val totalGapMinutes: Int,
    val earliestStartMinutes: Int,
    val earlyMorningCount: Int,
    val score: Double
)

/**
 * Generates conflict-free course registration combinations and ranks them according
 * to the student's preference (fewest campus days, no early mornings, compact gaps, or balanced).
 */
object ScheduleBuilder {
    const val EARLY_MORNING_CUTOFF_MINUTES = 10 * 60
    const val DEFAULT_MAX_RESULTS = 15
    private const val MAX_SEARCH_NODES = 25_000

    fun generate(
        courses: List<DraftCourse>,
        preference: SchedulePreference = SchedulePreference.BALANCED,
        maxResults: Int = DEFAULT_MAX_RESULTS
    ): List<ScheduleCombination> {
        val eligible = courses.filter { it.options.any { opt -> opt.slots.isNotEmpty() } }
            .map { course -> course.copy(options = course.options.filter { it.slots.isNotEmpty() }) }
        if (eligible.isEmpty()) return emptyList()

        val results = mutableListOf<ScheduleCombination>()
        val chosen = mutableListOf<ChosenSection>()
        val placedSlots = mutableListOf<DraftSlot>()
        var visited = 0

        fun backtrack(index: Int) {
            if (visited++ > MAX_SEARCH_NODES) return
            if (index == eligible.size) {
                results.add(scoreCombination(chosen.toList(), placedSlots, preference))
                return
            }
            val course = eligible[index]
            for (section in course.options) {
                if (hasConflict(section.slots, placedSlots)) continue
                chosen.add(ChosenSection(course, section))
                placedSlots.addAll(section.slots)
                backtrack(index + 1)
                repeat(section.slots.size) { placedSlots.removeAt(placedSlots.lastIndex) }
                chosen.removeAt(chosen.lastIndex)
            }
        }

        backtrack(0)
        return results.sortedBy { it.score }.take(maxResults)
    }

    fun hasConflict(candidate: List<DraftSlot>, existing: List<DraftSlot>): Boolean {
        for (a in candidate) {
            for (b in existing) {
                if (slotsConflict(a, b)) return true
            }
            // Also check self-conflict inside the same section option.
            for (other in candidate) {
                if (a !== other && slotsConflict(a, other)) return true
            }
        }
        return false
    }

    fun slotsConflict(a: DraftSlot, b: DraftSlot): Boolean {
        if (a.dayOfWeek != b.dayOfWeek) return false
        val weekOverlap = a.weekType == WeekType.EVERY || b.weekType == WeekType.EVERY || a.weekType == b.weekType
        if (!weekOverlap) return false
        return a.startTime < b.endTime && b.startTime < a.endTime
    }

    private fun scoreCombination(
        selections: List<ChosenSection>,
        allSlots: List<DraftSlot>,
        preference: SchedulePreference
    ): ScheduleCombination {
        val byDay = allSlots.groupBy { it.dayOfWeek }
        val activeDays = byDay.size
        var totalGap = 0
        for ((_, daySlots) in byDay) {
            val sorted = daySlots.sortedBy { it.startTime }
            for (i in 0 until sorted.lastIndex) {
                val gap = sorted[i + 1].startTime - sorted[i].endTime
                if (gap > 0) totalGap += gap
            }
        }
        val earliest = allSlots.minOfOrNull { it.startTime } ?: 0
        val earlyCount = allSlots.count { it.startTime < EARLY_MORNING_CUTOFF_MINUTES }
        val gapHours = totalGap / 60.0

        val score = when (preference) {
            SchedulePreference.FEWEST_DAYS -> activeDays * 100.0 + gapHours * 4.0 + earlyCount * 2.0
            SchedulePreference.NO_EARLY_MORNING -> earlyCount * 100.0 + activeDays * 8.0 + gapHours * 3.0
            SchedulePreference.COMPACT_GAPS -> gapHours * 40.0 + activeDays * 12.0 + earlyCount * 2.0
            SchedulePreference.BALANCED -> activeDays * 15.0 + gapHours * 10.0 + earlyCount * 8.0
        }

        return ScheduleCombination(
            selections = selections,
            activeDaysCount = activeDays,
            totalGapMinutes = totalGap,
            earliestStartMinutes = earliest,
            earlyMorningCount = earlyCount,
            score = score
        )
    }
}
