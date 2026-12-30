package com.thepoo7an.unimate.domain.search

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import java.text.Normalizer

enum class SearchKind { COURSE, TASK, EXAM, NOTE }

data class SearchHit(val kind: SearchKind, val id: String, val title: String, val subtitle: String)

data class SearchResults(
    val courses: List<SearchHit> = emptyList(),
    val tasks: List<SearchHit> = emptyList(),
    val exams: List<SearchHit> = emptyList(),
    val notes: List<SearchHit> = emptyList()
) {
    val isEmpty: Boolean get() = courses.isEmpty() && tasks.isEmpty() && exams.isEmpty() && notes.isEmpty()

    companion object {
        val EMPTY = SearchResults()
    }
}

/**
 * Search across courses, tasks, exams, and notes: case-insensitive, Arabic yeh and kaf are
 * mapped to Persian, deleted records are skipped, and each kind is capped at [MAX_RESULTS_PER_KIND].
 */
object GlobalSearch {

    const val MAX_RESULTS_PER_KIND = 20

    fun normalize(text: String): String {
        val base = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .replace('\u064A', '\u06CC') // Arabic yeh -> Persian yeh
            .replace('\u0649', '\u06CC') // Alef maksura -> Persian yeh
            .replace('\u0643', '\u06A9') // Arabic kaf -> Persian kaf
            .trim()
            .lowercase()
        val sb = StringBuilder(base.length)
        for (ch in base) {
            when (ch) {
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun search(
        courses: List<Course>,
        tasks: List<StudyTask>,
        assessments: List<Assessment>,
        notes: List<StudyNote>,
        query: String
    ): SearchResults {
        val needle = normalize(query)
        if (needle.isEmpty()) return SearchResults.EMPTY

        val liveCourses = courses.filter { it.deletedAt == null }
        val courseName = liveCourses.associate { it.id to it.name }
        fun courseNameOf(courseId: String?): String = courseId?.let { courseName[it] }.orEmpty()
        fun matches(vararg fields: String?): Boolean =
            fields.any { normalize(it.orEmpty()).contains(needle) }

        return SearchResults(
            courses = liveCourses
                .filter { matches(it.name, it.code, it.instructor) }
                .take(MAX_RESULTS_PER_KIND)
                .map { SearchHit(SearchKind.COURSE, it.id, it.name, it.code) },
            tasks = tasks
                .filter { it.deletedAt == null && matches(it.title, it.notes) }
                .take(MAX_RESULTS_PER_KIND)
                .map { SearchHit(SearchKind.TASK, it.id, it.title, courseNameOf(it.courseId)) },
            exams = assessments
                .filter { it.deletedAt == null && matches(it.title, it.location) }
                .take(MAX_RESULTS_PER_KIND)
                .map { SearchHit(SearchKind.EXAM, it.id, it.title, courseNameOf(it.courseId)) },
            notes = notes
                .filter { it.deletedAt == null && matches(it.title, it.content) }
                .take(MAX_RESULTS_PER_KIND)
                .map { SearchHit(SearchKind.NOTE, it.id, it.title, courseNameOf(it.courseId)) }
        )
    }
}
