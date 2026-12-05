# Shared academic test cases

`shared/fixtures/academic.json` holds cases that both the Android app (Kotlin) and the web app (JavaScript) must pass. The expected values come from the documented rules, not from either implementation.

## What is covered
- Semester GPA: weighted average, dropped and excluded courses, probation threshold.
- Attendance: SAFE, WARNING, EXCEEDED thresholds.
- Jalali calendar conversion for Nowruz and a leap-year day.
- Default grading rules.

## Status
- **Web:** `web/tests/shared-fixtures.test.mjs` runs every case. It runs in CI on each PR and on `main`.
- **Android:** not wired yet. The unit tests in `app/src/test` should read the same JSON (copy it into `app/src/test/resources/` in the build, or read it from `shared/fixtures/` through a Gradle task) and assert the same values through `CalculateGpaUseCase`, the attendance use case, and the calendar helper. This needs a Gradle run to verify, which was not possible in the environment where this was written.

## Adding a case
1. Work out the expected value by hand from the rule.
2. Add it to `academic.json`.
3. Run `node --test web/tests/shared-fixtures.test.mjs`.
4. Make sure the Android test reads the new case too.
