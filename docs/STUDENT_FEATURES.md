# Student features (web 2.6.0)

| Feature | Where | Logic | Notes and limits |
|---|---|---|---|
| Calendar export (.ics) | Settings → خروجی تقویم | `web/js/planning.js` `buildIcs` | Classes repeat weekly for about 16 weeks (8 for odd/even classes, `INTERVAL=2`). Times are floating local time. Odd/even phase is not aligned to the semester's week numbering. Exams are 2-hour events. Tasks are VTODOs. |
| Conflict check | Timetable (existing) | `detectClassConflict` in `domain.js` | Already present. Covered by existing domain tests. |
| Grade needed on remaining exams | GPA screen → نمره‌ی لازم | `requiredScoreForTarget` | Uses exam `weight` (%) and `score`/`maxScore`. Weights must total 100. Covers exams only, not attendance or other grades. |
| Target semester GPA | GPA screen (existing) | `calculateTargetSemesterGpa` | Already present. |
| Exam countdown and 7-day study plan | Calendar → امتحانات | `buildStudyPlan`, `daysUntil` | About 60 min/day, split across courses with upcoming exams; nearer exams get more. Plans only on days before the exam. |
| Focus timer (Pomodoro) | Calendar → تمرکز | `web/js/screens/focus.js`, `store.addFocusSession` | 25 min work / 5 min break. Stats per course, today, and this week. Stored in `focusSessions`. **Not included in JSON backups yet.** A page reload resets a running timer. |
| Global search | Top bar 🔍 | `searchEverything` in `planning.js` | Courses, tasks, exams, and notes. Normalizes Arabic and Persian yeh/kaf. Skips deleted items. |

Tests: `web/tests/planning.test.mjs` (ICS, countdown, plan, grade need, focus, search). `web/tests/sw-assets.test.mjs` checks that every shipped file is precached.

Android status:
- Calendar export (.ics): done. `domain/calendar/IcsCalendarBuilder.kt`, export button in Settings.
- Grade needed on remaining exams: done. `domain/usecase/GradeNeedUseCase.kt`, card on the GPA screen.
- Exam countdown and study plan: done. `domain/planning/StudyPlanBuilder.kt`, card at the top of the calendar exams list (`presentation/calendar/ExamCountdownCard.kt`).
- Focus timer: done. `presentation/focus/FocusTimerController.kt` (singleton timer), `FocusTimerCard.kt` (Focus tab in the calendar), sessions in DataStore (`data/preferences/FocusSessionStore.kt`, no Room migration). Like the web, sessions are not in the JSON backup and a restart resets a running timer.
- Global search, Android widget: not yet. The web versions are the reference.

Both finished Android pieces have Kotlin unit tests that mirror the web test cases (`IcsCalendarBuilderTest`, `GradeNeedUseCaseTest`, `StudyPlanBuilderTest`, `FocusSummaryBuilderTest`). Android CI compiles and runs them. Neither has been checked on a device.
