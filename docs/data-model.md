# UniMate — Data Model Specification

## Sync-Ready Conventions (Room)
- `exportSchema = true` with schemas stored in `app/schemas/`.
- Explicit Room migrations only (`fallbackToDestructiveMigration` is strictly prohibited).
- All timestamps are stored in **UTC** (`Long` epoch milliseconds).
- Every syncable entity includes:
  - `id: String` (UUID primary key)
  - `createdAt: Long` (UTC)
  - `updatedAt: Long` (UTC)
  - `deletedAt: Long?` (nullable soft-delete timestamp; **all queries filter `WHERE deletedAt IS NULL`**)
  - `syncStatus: SyncStatus` (`LOCAL_ONLY`, `PENDING`, `SYNCED`, `CONFLICT`)

## Entities

### 1. `Semester`
- `title: String` (e.g., `پاییز ۱۴۰۵` / `Fall 1405`)
- `startDate: Long` (UTC)
- `endDate: Long` (UTC)
- `isActive: Boolean`

### 2. `Course`
- `semesterId: String` (FK -> `Semester.id`)
- `code: String`
- `name: String`
- `units: Int`
- `type: CourseType` (`THEORY`, `PRACTICAL`)
- `instructor: String`
- `status: CourseStatus` (`IN_PROGRESS`, `PASSED`, `FAILED`, `DROPPED`)
- `finalGrade: Double?`
- `countInGpa: Boolean`

### 3. `ClassSession`
- `courseId: String` (FK -> `Course.id`)
- `dayOfWeek: Int` (Saturday-first academic week)
- `startTime: Int` (minutes from midnight, e.g., `480` = `08:00`)
- `endTime: Int`
- `location: String`
- `weekType: WeekType` (`EVERY`, `ODD`, `EVEN`)

### 4. `Assessment`
- `courseId: String` (FK -> `Course.id`)
- `type: AssessmentType` (`QUIZ`, `MIDTERM`, `FINAL`, `PROJECT`, `OTHER`)
- `title: String`
- `date: Long` (UTC)
- `startTime: Int`
- `location: String`
- `seatNumber: String`
- `score: Double?`
- `maxScore: Double`
- `weight: Double`

### 5. `Attendance`
- `courseId: String` (FK -> `Course.id`)
- `date: Long` (UTC)
- `status: AttendanceStatus` (`PRESENT`, `ABSENT`, `EXCUSED`)

### 6. `Task`
- `courseId: String?` (optional FK -> `Course.id`)
- `title: String`
- `notes: String`
- `deadline: Long?` (UTC)
- `isDone: Boolean`
- `reminderMinutesBefore: Int?`

### 7. `StudyNote`
- `courseId: String?` (optional FK -> `Course.id`)
- `title: String`
- `content: String`
- `fileUri: String?`

## Preferences (DataStore)
- `language`: `PERSIAN` (default) | `ENGLISH`
- `calendar`: `JALALI` (default) | `GREGORIAN`
- `theme`: `SYSTEM` (default) | `DARK` | `LIGHT`
- `passingGrade`: `Double` (default `10.0`)
- `maxGrade`: `Double` (default `20.0`)
- `probationThreshold`: `Double` (default `12.0`)
- `totalSessionsPerCourse`: `Int` (default `16`)
- `maxAbsences`: `Int` (default `3`)
- `repeatedCoursePolicy`: `LATEST` (default) | `BEST`
