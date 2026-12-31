package com.thepoo7an.unimate.domain.share

import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.WeekType

data class FreeTimeWindow(
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int
) {
    val durationMinutes: Int get() = endMinutes - startMinutes
}

/**
 * Pure offline interval merger that compares the current student's active sessions against
 * a friend's shared QR schedule payload and returns common free time windows per day.
 */
object SharedFreeTimeFinder {

    fun findCommonFreeSlots(
        mySessions: List<ClassSession>,
        friendPayload: SharedSchedulePayload,
        weekParity: WeekType = WeekType.EVERY,
        minDurationMinutes: Int = 60,
        dayStartMinutes: Int = 8 * 60,
        dayEndMinutes: Int = 20 * 60,
        days: List<Int> = listOf(0, 1, 2, 3, 4, 5)
    ): List<FreeTimeWindow> {
        val friendBusyByDay = HashMap<Int, MutableList<IntRange>>()
        for (course in friendPayload.cs) {
            for (session in course.ss) {
                if (!matchesParity(session.w, weekParity)) continue
                friendBusyByDay.getOrPut(session.d) { mutableListOf() }
                    .add(session.s..session.e)
            }
        }

        val myBusyByDay = HashMap<Int, MutableList<IntRange>>()
        for (session in mySessions) {
            if (session.deletedAt != null) continue
            if (!matchesParity(session.weekType.name, weekParity)) continue
            myBusyByDay.getOrPut(session.dayOfWeek) { mutableListOf() }
                .add(session.startTime..session.endTime)
        }

        val results = mutableListOf<FreeTimeWindow>()
        for (day in days) {
            val merged = mergeIntervals(
                (myBusyByDay[day].orEmpty() + friendBusyByDay[day].orEmpty())
                    .mapNotNull { range ->
                        val start = range.first.coerceAtLeast(dayStartMinutes)
                        val end = range.last.coerceAtMost(dayEndMinutes)
                        if (end > start) start..end else null
                    }
            )
            var cursor = dayStartMinutes
            for (busy in merged) {
                if (busy.first - cursor >= minDurationMinutes) {
                    results += FreeTimeWindow(
                        dayOfWeek = day,
                        startMinutes = cursor,
                        endMinutes = busy.first
                    )
                }
                if (busy.last > cursor) {
                    cursor = busy.last
                }
            }
            if (dayEndMinutes - cursor >= minDurationMinutes) {
                results += FreeTimeWindow(
                    dayOfWeek = day,
                    startMinutes = cursor,
                    endMinutes = dayEndMinutes
                )
            }
        }
        return results
    }

    private fun matchesParity(sessionWeek: String, target: WeekType): Boolean {
        if (target == WeekType.EVERY) return true
        return sessionWeek == WeekType.EVERY.name || sessionWeek == target.name
    }

    private fun mergeIntervals(intervals: List<IntRange>): List<IntRange> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedWith(compareBy({ it.first }, { it.last }))
        val merged = mutableListOf(sorted.first())
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            val last = merged.last()
            if (current.first <= last.last) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, current.last)
            } else {
                merged += current
            }
        }
        return merged
    }
}
