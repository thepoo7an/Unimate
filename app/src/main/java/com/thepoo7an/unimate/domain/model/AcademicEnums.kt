package com.thepoo7an.unimate.domain.model

/**
 * Synchronization state stored on all syncable entities for future Phase 6 cloud sync.
 */
enum class SyncStatus {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
    CONFLICT
}

enum class CourseType {
    THEORY,
    PRACTICAL
}

enum class CourseStatus {
    IN_PROGRESS,
    PASSED,
    FAILED,
    DROPPED
}

enum class WeekType {
    EVERY,
    ODD,
    EVEN
}

enum class AssessmentType {
    QUIZ,
    MIDTERM,
    FINAL,
    PROJECT,
    OTHER
}

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    EXCUSED
}

enum class AppLanguage(val tag: String) {
    PERSIAN("fa"),
    ENGLISH("en")
}

enum class CalendarType {
    JALALI,
    GREGORIAN
}

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class RepeatedCoursePolicy {
    LATEST,
    BEST
}

/**
 * User-configurable grading and attendance rules initialized with standard Iranian university defaults.
 */
data class GradingRules(
    val passingGrade: Double = 10.0,
    val maxGrade: Double = 20.0,
    val probationThreshold: Double = 12.0,
    val totalSessionsPerCourse: Int = 16,
    val maxAbsences: Int = 3,
    val repeatedCoursePolicy: RepeatedCoursePolicy = RepeatedCoursePolicy.LATEST
)
