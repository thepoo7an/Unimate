import test from 'node:test';
import assert from 'node:assert/strict';

import {
  formatDate,
  formatTimeOfDay,
  gregorianToJalali,
  jalaliToGregorian,
  normalizeDigits,
  saturdayFirstDayIndex,
  toPersianDigits,
} from '../js/jalali.js';

import {
  BACKUP_APP_ID,
  BACKUP_SCHEMA_VERSION,
  DAY_MILLIS,
  calculateCumulativeGpa,
  calculateGpaOverview,
  calculateTargetSemesterGpa,
  computeSemesterIntelligence,
  decodeAndValidateBackup,
  defaultGradingRules,
  defaultPreferences,
  detectClassConflict,
  encodeBackup,
  evaluateAttendance,
  shouldShowBackupReminder,
  validateGradingRules,
} from '../js/domain.js';

test('Jalali conversion matches Nowruz 1405 and 1403 leap day', () => {
  assert.deepEqual(gregorianToJalali(2026, 3, 21), { jy: 1405, jm: 1, jd: 1 });
  assert.deepEqual(jalaliToGregorian(1405, 1, 1), { gy: 2026, gm: 3, gd: 21 });

  // 1403 was a Jalali leap year (Esfand had 30 days on 2025-03-20)
  assert.deepEqual(gregorianToJalali(2025, 3, 20), { jy: 1403, jm: 12, jd: 30 });
  assert.deepEqual(jalaliToGregorian(1403, 12, 30), { gy: 2025, gm: 3, gd: 20 });
});

test('Date formatting, time formatting, and Saturday-first day index work cleanly', () => {
  const nowruzUtc = Date.UTC(2026, 2, 21, 12, 0, 0); // Saturday 2026-03-21
  const fridayUtc = Date.UTC(2026, 2, 20, 12, 0, 0); // Friday 2026-03-20

  assert.equal(saturdayFirstDayIndex(nowruzUtc, true), 0);
  assert.equal(saturdayFirstDayIndex(fridayUtc, true), 6);

  const faJalali = formatDate(nowruzUtc, 'PERSIAN', 'JALALI', true);
  assert.match(faJalali, /فروردین/);
  assert.match(faJalali, /۱۴۰۵/);

  const enGreg = formatDate(nowruzUtc, 'ENGLISH', 'GREGORIAN', true);
  assert.match(enGreg, /March/);
  assert.match(enGreg, /21/);
  assert.match(enGreg, /2026/);

  assert.equal(formatTimeOfDay(510, 'PERSIAN'), '۰۸:۳۰');
  assert.equal(formatTimeOfDay(510, 'ENGLISH'), '08:30');
  assert.equal(toPersianDigits('1405'), '۱۴۰۵');
  assert.equal(normalizeDigits('۱۴۰۵/۰۷/۰۱'), '1405/07/01');
});

test('Grading rules validation catches invalid bounds', () => {
  const valid = defaultGradingRules();
  assert.equal(validateGradingRules(valid), null);

  assert.equal(
    validateGradingRules({ ...valid, passingGrade: 25 }),
    'INVALID_PASSING_GRADE',
  );
  assert.equal(
    validateGradingRules({ ...valid, probationThreshold: 21 }),
    'INVALID_PROBATION_THRESHOLD',
  );
  assert.equal(
    validateGradingRules({ ...valid, maxAbsences: 20 }),
    'INVALID_MAX_ABSENCES',
  );
});

test('Cumulative GPA supports LATEST vs BEST repeated course policies', () => {
  const semesters = [
    { id: 's1', title: 'Fall', startDate: 1000, endDate: 2000, deletedAt: null },
    { id: 's2', title: 'Spring', startDate: 3000, endDate: 4000, deletedAt: null },
  ];
  const courses = [
    {
      id: 'c1',
      semesterId: 's1',
      name: 'Algorithms',
      code: 'CS201',
      units: 3,
      type: 'THEORY',
      status: 'PASSED',
      finalGrade: 17,
      countInGpa: true,
      createdAt: 1000,
      updatedAt: 1000,
      deletedAt: null,
    },
    {
      id: 'c2',
      semesterId: 's2',
      name: 'Algorithms',
      code: 'CS201',
      units: 3,
      type: 'THEORY',
      status: 'PASSED',
      finalGrade: 11,
      countInGpa: true,
      createdAt: 3000,
      updatedAt: 3000,
      deletedAt: null,
    },
  ];

  const latest = calculateCumulativeGpa(semesters, courses, {
    ...defaultGradingRules(),
    repeatedCoursePolicy: 'LATEST',
  });
  assert.equal(latest.gpa, 11);
  assert.equal(latest.isProbation, true);

  const best = calculateCumulativeGpa(semesters, courses, {
    ...defaultGradingRules(),
    repeatedCoursePolicy: 'BEST',
  });
  assert.equal(best.gpa, 17);
  assert.equal(best.isProbation, false);
});

test('GPA overview calculates What-If prediction and course impact delta', () => {
  const semesters = [{ id: 's1', title: 'Fall', startDate: 1000, endDate: 2000, deletedAt: null }];
  const courses = [
    {
      id: 'c1',
      semesterId: 's1',
      name: 'Math',
      code: 'M1',
      units: 3,
      type: 'THEORY',
      status: 'PASSED',
      finalGrade: 14,
      countInGpa: true,
      createdAt: 1000,
      updatedAt: 1000,
      deletedAt: null,
    },
    {
      id: 'c2',
      semesterId: 's1',
      name: 'Physics',
      code: 'P1',
      units: 3,
      type: 'THEORY',
      status: 'IN_PROGRESS',
      finalGrade: null,
      countInGpa: true,
      createdAt: 1100,
      updatedAt: 1100,
      deletedAt: null,
    },
  ];

  const overview = calculateGpaOverview({
    semesters,
    allCourses: courses,
    selectedSemesterId: 's1',
    gradingRules: defaultGradingRules(),
    hypotheticalGradesByCourseId: { c2: 18 },
  });

  assert.equal(overview.officialSemester.gpa, 14);
  assert.equal(overview.predictedSemester.gpa, 16);
  assert.equal(overview.semesterImpactByCourseId.c2, 2);
  assert.equal(overview.semesterImpactByCourseId.c1, -2);
});

test('Timetable conflict detection respects ODD/EVEN weeks and editingSessionId', () => {
  const existing = [
    {
      id: 'sess-1',
      courseId: 'c1',
      dayOfWeek: 0,
      startTime: 480,
      endTime: 600,
      weekType: 'ODD',
      deletedAt: null,
    },
  ];

  assert.equal(
    detectClassConflict({
      dayOfWeek: 0,
      startTime: 500,
      endTime: 580,
      weekType: 'EVEN',
      existingSessions: existing,
    }).status,
    'NO_CONFLICT',
  );

  assert.equal(
    detectClassConflict({
      dayOfWeek: 0,
      startTime: 500,
      endTime: 580,
      weekType: 'EVERY',
      existingSessions: existing,
    }).status,
    'CONFLICT',
  );

  assert.equal(
    detectClassConflict({
      dayOfWeek: 0,
      startTime: 500,
      endTime: 580,
      weekType: 'ODD',
      existingSessions: existing,
      editingSessionId: 'sess-1',
    }).status,
    'NO_CONFLICT',
  );

  assert.equal(
    detectClassConflict({
      dayOfWeek: 0,
      startTime: 600,
      endTime: 500,
      weekType: 'EVERY',
      existingSessions: existing,
    }).status,
    'INVALID_TIME_RANGE',
  );
});

test('Attendance evaluation reports SAFE, WARNING, and EXCEEDED thresholds', () => {
  const rules = { ...defaultGradingRules(), maxAbsences: 3 };
  const makeAbsences = (count) =>
    Array.from({ length: count }, (_, idx) => ({
      id: `a${idx}`,
      courseId: 'c1',
      status: 'ABSENT',
      deletedAt: null,
    }));

  assert.equal(evaluateAttendance(makeAbsences(1), rules).alertLevel, 'SAFE');
  assert.equal(evaluateAttendance(makeAbsences(2), rules).alertLevel, 'WARNING');
  assert.equal(evaluateAttendance(makeAbsences(3), rules).alertLevel, 'WARNING');
  const exceeded = evaluateAttendance(makeAbsences(4), rules);
  assert.equal(exceeded.alertLevel, 'EXCEEDED');
  assert.equal(exceeded.remainingAbsences, 0);
});

test('Backup reminder rule matches empty, 29 vs 31 days, never exported, and snoozed states', () => {
  const now = 100 * DAY_MILLIS;

  assert.equal(
    shouldShowBackupReminder({
      hasCourseOrTask: false,
      lastBackupExportAt: null,
      snoozedUntil: 0,
      now,
    }),
    false,
  );

  assert.equal(
    shouldShowBackupReminder({
      hasCourseOrTask: true,
      lastBackupExportAt: null,
      snoozedUntil: 0,
      now,
    }),
    true,
  );

  assert.equal(
    shouldShowBackupReminder({
      hasCourseOrTask: true,
      lastBackupExportAt: now - 29 * DAY_MILLIS,
      snoozedUntil: 0,
      now,
    }),
    false,
  );

  assert.equal(
    shouldShowBackupReminder({
      hasCourseOrTask: true,
      lastBackupExportAt: now - 31 * DAY_MILLIS,
      snoozedUntil: 0,
      now,
    }),
    true,
  );

  assert.equal(
    shouldShowBackupReminder({
      hasCourseOrTask: true,
      lastBackupExportAt: null,
      snoozedUntil: now + 3 * DAY_MILLIS,
      now,
    }),
    false,
  );
});

test('Backup encode/decode validates schema v1 compatibility and referential integrity', () => {
  const state = {
    preferences: defaultPreferences(),
    semesters: [{ id: 's1', title: '1405-1', startDate: 1000, endDate: 2000, isCurrent: true, deletedAt: null }],
    courses: [
      {
        id: 'c1',
        semesterId: 's1',
        name: 'OS',
        code: 'CS301',
        units: 3,
        type: 'THEORY',
        status: 'IN_PROGRESS',
        finalGrade: null,
        countInGpa: true,
        colorHex: 0xff3b82f6,
        createdAt: 1000,
        updatedAt: 1000,
        deletedAt: null,
      },
    ],
    classSessions: [
      {
        id: 'cs1',
        courseId: 'c1',
        dayOfWeek: 0,
        startTime: 480,
        endTime: 570,
        weekType: 'EVERY',
        location: 'Room 101',
        deletedAt: null,
      },
    ],
    assessments: [],
    attendanceRecords: [],
    tasks: [],
    studyNotes: [],
  };

  const { json, summary } = encodeBackup(state, 5000);
  assert.equal(summary.schemaVersion, BACKUP_SCHEMA_VERSION);
  assert.equal(summary.courseCount, 1);

  const parsed = JSON.parse(json);
  assert.equal(parsed.appId, BACKUP_APP_ID);
  assert.equal('lastBackupExportAt' in parsed.preferences, false);

  const decoded = decodeAndValidateBackup(json);
  assert.equal(decoded.valid, true);
  assert.equal(decoded.snapshot.courses[0].name, 'OS');

  assert.equal(decodeAndValidateBackup('{bad').error, 'INVALID_JSON');

  const wrongApp = JSON.stringify({ ...parsed, appId: 'com.example.other' });
  assert.equal(decodeAndValidateBackup(wrongApp).error, 'UNSUPPORTED_APP_ID');

  const futureSchema = JSON.stringify({ ...parsed, schemaVersion: 99 });
  assert.equal(decodeAndValidateBackup(futureSchema).error, 'UNSUPPORTED_SCHEMA_VERSION');

  const brokenFk = JSON.stringify({
    ...parsed,
    classSessions: [{ ...state.classSessions[0], courseId: 'missing-course' }],
  });
  assert.equal(decodeAndValidateBackup(brokenFk).error, 'REFERENTIAL_INTEGRITY_ERROR');
});

test('Target GPA solver computes achievable, already achieved, and unachievable cases', () => {
  const courses = [
    { id: 'c1', semesterId: 's1', units: 3, status: 'PASSED', finalGrade: 14, countInGpa: true, deletedAt: null },
    { id: 'c2', semesterId: 's1', units: 3, status: 'IN_PROGRESS', finalGrade: null, countInGpa: true, deletedAt: null },
  ];

  const achievable = calculateTargetSemesterGpa(courses, 16, defaultGradingRules());
  assert.equal(achievable.status, 'ACHIEVABLE');
  assert.equal(achievable.requiredAverageGrade, 18);
  assert.equal(achievable.maxAchievableGpa, 17);

  const unreachable = calculateTargetSemesterGpa(courses, 18, defaultGradingRules());
  assert.equal(unreachable.status, 'UNACHIEVABLE');

  const alreadyMet = calculateTargetSemesterGpa(
    [
      { id: 'c1', semesterId: 's1', units: 4, status: 'PASSED', finalGrade: 20, countInGpa: true, deletedAt: null },
      { id: 'c2', semesterId: 's1', units: 2, status: 'IN_PROGRESS', finalGrade: null, countInGpa: true, deletedAt: null },
    ],
    12,
    defaultGradingRules(),
  );
  assert.equal(alreadyMet.status, 'ALREADY_ACHIEVED');
});

test('Semester intelligence detects odd/even week parity, exam cluster alerts, and unified timeline', () => {
  const todayStart = 50_000_000_000;
  const semStart = todayStart - 7 * DAY_MILLIS; // Week 2 -> EVEN
  const activeSemester = {
    id: 's1',
    title: '1405-1',
    startDate: semStart,
    endDate: todayStart + 60 * DAY_MILLIS,
    deletedAt: null,
  };
  const courses = [{ id: 'c1', semesterId: 's1', name: 'OS', status: 'IN_PROGRESS', deletedAt: null }];
  const sessions = [
    { id: 'se', courseId: 'c1', dayOfWeek: 0, startTime: 480, endTime: 570, weekType: 'EVEN', location: '201', deletedAt: null },
    { id: 'so', courseId: 'c1', dayOfWeek: 0, startTime: 600, endTime: 690, weekType: 'ODD', location: '202', deletedAt: null },
  ];
  const assessments = [
    { id: 'e1', courseId: 'c1', title: 'Exam 1', date: todayStart + DAY_MILLIS, startTime: 540, location: 'Hall', seatNumber: '4', deletedAt: null },
    { id: 'e2', courseId: 'c1', title: 'Exam 2', date: todayStart + 2 * DAY_MILLIS, startTime: 540, location: 'Hall', seatNumber: '8', deletedAt: null },
  ];
  const tasks = [
    { id: 't1', courseId: 'c1', title: 'Lab', deadline: todayStart + 10 * 3_600_000, isDone: false, deletedAt: null },
  ];

  const intel = computeSemesterIntelligence({
    activeSemester,
    allCourses: courses,
    sessions,
    assessments,
    tasks,
    nowMillis: todayStart + 7 * 3_600_000,
    todayStartMillis: todayStart,
    todayDayIndex: 0,
    semesterStartDayMillis: semStart,
  });

  assert.equal(intel.academicWeekNumber, 2);
  assert.equal(intel.academicWeekParity, 'EVEN');
  assert.equal(intel.examClusterAlert.hoursBetween, 24);
  assert.equal(intel.smartTimeline.length, 4);
  assert.equal(intel.smartTimeline[0].type, 'CLASS');
  assert.equal(intel.smartTimeline[1].type, 'TASK');
  assert.equal(intel.smartTimeline[2].type, 'EXAM');
});
