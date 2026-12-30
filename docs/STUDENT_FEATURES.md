# Student features (Android)

| Feature | Where | Logic | Notes and limits |
|---|---|---|---|
| Calendar export (.ics) | Settings → خروجی تقویم | `domain/calendar/IcsCalendarBuilder.kt` | Classes repeat weekly for about 16 weeks (8 for odd/even classes, `INTERVAL=2`). Times are floating local time. Exams are 2-hour events. Tasks with deadlines are VTODOs. |
| Conflict check | Timetable | `DetectClassConflictUseCase` | Respects `EVERY` / `ODD` / `EVEN` weeks. |
| Grade needed on remaining exams | GPA screen → نمره‌ی لازم | `domain/usecase/GradeNeedUseCase.kt` | Uses exam `weight` (%) and `score`/`maxScore`. Weights must total 100. Covers exams only, not attendance or other grades. |
| Target semester GPA | GPA screen | `CalculateGpaUseCase` / `TargetGpaSolver` | Supports What-If prediction and target semester GPA. |
| Exam countdown and 7-day study plan | Calendar → امتحانات | `domain/planning/StudyPlanBuilder.kt`, `presentation/calendar/ExamCountdownCard.kt` | About 60 min/day, split across courses with upcoming exams; nearer exams get more. Plans only on days before the exam. |
| Focus timer (Pomodoro) | Calendar → تمرکز | `presentation/focus/FocusTimerController.kt`, `FocusTimerCard.kt`, `data/preferences/FocusSessionStore.kt` | 25 min work / 5 min break. Stats per course, today, and this week. Stored in DataStore (no Room migration). **Not included in JSON backups yet.** Process death resets a running timer. |
| Global search | Top bar | `domain/search/GlobalSearch.kt`, `presentation/search/GlobalSearchDialog.kt` | Courses, tasks, exams, and notes. Normalizes Arabic and Persian yeh/kaf. Skips deleted items. |

Unit tests covering these features: `IcsCalendarBuilderTest`, `GradeNeedUseCaseTest`, `StudyPlanBuilderTest`, `FocusSummaryBuilderTest`, `GlobalSearchTest`. Android CI compiles and runs them.
