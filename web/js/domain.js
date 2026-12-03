/**
 * Domain business logic shared across UI and Node unit tests.
 * Matches UniMate Android domain use cases and JSON backup schema v1.
 */

export const BACKUP_SCHEMA_VERSION = 1;
export const BACKUP_APP_ID = 'com.thepoo7an.unimate';
export const DAY_MILLIS = 24 * 60 * 60 * 1000;
export const BACKUP_REMINDER_INTERVAL_MILLIS = 30 * DAY_MILLIS;
export const BACKUP_SNOOZE_DURATION_MILLIS = 7 * DAY_MILLIS;

export function defaultGradingRules() {
  return {
    passingGrade: 10.0,
    maxGrade: 20.0,
    probationThreshold: 12.0,
    totalSessionsPerCourse: 16,
    maxAbsences: 3,
    repeatedCoursePolicy: 'LATEST',
  };
}

export function defaultPreferences() {
  return {
    language: 'PERSIAN',
    calendarType: 'JALALI',
    themeMode: 'SYSTEM',
    gradingRules: defaultGradingRules(),
  };
}

export function validateGradingRules(rules) {
  if (!rules || typeof rules !== 'object') return 'INVALID_MAX_GRADE';
  const { maxGrade, passingGrade, probationThreshold, totalSessionsPerCourse, maxAbsences, repeatedCoursePolicy } = rules;

  if (!Number.isFinite(maxGrade) || maxGrade <= 0 || maxGrade > 1000) {
    return 'INVALID_MAX_GRADE';
  }
  if (!Number.isFinite(passingGrade) || passingGrade <= 0 || passingGrade > maxGrade) {
    return 'INVALID_PASSING_GRADE';
  }
  if (!Number.isFinite(probationThreshold) || probationThreshold <= 0 || probationThreshold > maxGrade) {
    return 'INVALID_PROBATION_THRESHOLD';
  }
  if (!Number.isInteger(totalSessionsPerCourse) || totalSessionsPerCourse < 1 || totalSessionsPerCourse > 100) {
    return 'INVALID_TOTAL_SESSIONS';
  }
  if (!Number.isInteger(maxAbsences) || maxAbsences < 0 || maxAbsences > totalSessionsPerCourse) {
    return 'INVALID_MAX_ABSENCES';
  }
  if (repeatedCoursePolicy !== 'LATEST' && repeatedCoursePolicy !== 'BEST') {
    return 'INVALID_MAX_GRADE';
  }
  return null;
}

function resolveEffectiveGrade(course, hypotheticalGradesByCourseId) {
  if (!course || course.deletedAt != null || !course.countInGpa || course.units <= 0) return null;
  if (course.status === 'DROPPED') return null;

  const hypothetical = hypotheticalGradesByCourseId?.[course.id];
  if (typeof hypothetical === 'number' && Number.isFinite(hypothetical)) {
    return hypothetical;
  }

  if (course.status === 'IN_PROGRESS') return null;
  return typeof course.finalGrade === 'number' && Number.isFinite(course.finalGrade)
    ? course.finalGrade
    : null;
}

function summarizeGpa(gradedPairs, gradingRules) {
  if (gradedPairs.length === 0) {
    return { gpa: null, gradedUnits: 0, gradedCourseCount: 0, isProbation: false };
  }
  let weightedSum = 0;
  let totalUnits = 0;
  for (const [course, grade] of gradedPairs) {
    weightedSum += grade * course.units;
    totalUnits += course.units;
  }
  if (totalUnits <= 0) {
    return { gpa: null, gradedUnits: 0, gradedCourseCount: 0, isProbation: false };
  }
  const gpa = weightedSum / totalUnits;
  return {
    gpa,
    gradedUnits: totalUnits,
    gradedCourseCount: gradedPairs.length,
    isProbation: gpa < gradingRules.probationThreshold,
  };
}

function repeatGroupKey(course) {
  const code = String(course.code || '').trim().toUpperCase();
  if (code) return `CODE:${code}`;
  return `NAME:${String(course.name || '').trim().toLowerCase()}`;
}

function compareChronological(a, b) {
  if (a.semesterStart !== b.semesterStart) return a.semesterStart - b.semesterStart;
  if (a.course.createdAt !== b.course.createdAt) return a.course.createdAt - b.course.createdAt;
  return a.course.updatedAt - b.course.updatedAt;
}

export function calculateSemesterGpa(courses, gradingRules, hypotheticalGradesByCourseId = {}) {
  const eligible = [];
  for (const course of courses) {
    const grade = resolveEffectiveGrade(course, hypotheticalGradesByCourseId);
    if (grade != null) eligible.push([course, grade]);
  }
  return summarizeGpa(eligible, gradingRules);
}

export function calculateCumulativeGpa(semesters, allCourses, gradingRules, hypotheticalGradesByCourseId = {}) {
  const semesterStartById = new Map();
  for (const sem of semesters) {
    if (sem.deletedAt == null) semesterStartById.set(sem.id, sem.startDate);
  }

  const grouped = new Map();
  for (const course of allCourses) {
    const effectiveGrade = resolveEffectiveGrade(course, hypotheticalGradesByCourseId);
    if (effectiveGrade == null) continue;
    const candidate = {
      course,
      effectiveGrade,
      semesterStart: semesterStartById.get(course.semesterId) ?? course.createdAt ?? 0,
    };
    const key = repeatGroupKey(course);
    if (!grouped.has(key)) grouped.set(key, []);
    grouped.get(key).push(candidate);
  }

  const resolved = [];
  for (const group of grouped.values()) {
    let best = group[0];
    for (let i = 1; i < group.length; i += 1) {
      const candidate = group[i];
      if (gradingRules.repeatedCoursePolicy === 'BEST') {
        if (
          candidate.effectiveGrade > best.effectiveGrade ||
          (candidate.effectiveGrade === best.effectiveGrade && compareChronological(candidate, best) > 0)
        ) {
          best = candidate;
        }
      } else if (compareChronological(candidate, best) > 0) {
        best = candidate;
      }
    }
    resolved.push([best.course, best.effectiveGrade]);
  }
  return summarizeGpa(resolved, gradingRules);
}

export function calculateGpaOverview({
  semesters,
  allCourses,
  selectedSemesterId,
  gradingRules,
  hypotheticalGradesByCourseId = {},
}) {
  const semesterCourses = selectedSemesterId
    ? allCourses.filter((c) => c.semesterId === selectedSemesterId && c.deletedAt == null)
    : [];

  const officialSemester = calculateSemesterGpa(semesterCourses, gradingRules);
  const officialCumulative = calculateCumulativeGpa(semesters, allCourses, gradingRules);
  const predictedSemester = calculateSemesterGpa(semesterCourses, gradingRules, hypotheticalGradesByCourseId);
  const predictedCumulative = calculateCumulativeGpa(semesters, allCourses, gradingRules, hypotheticalGradesByCourseId);

  const semesterImpactByCourseId = {};
  if (predictedSemester.gpa != null) {
    for (const course of semesterCourses) {
      const effective = resolveEffectiveGrade(course, hypotheticalGradesByCourseId);
      if (effective == null) continue;
      const others = semesterCourses.filter((o) => o.id !== course.id);
      const gpaWithout = calculateSemesterGpa(others, gradingRules, hypotheticalGradesByCourseId).gpa;
      semesterImpactByCourseId[course.id] = gpaWithout != null ? predictedSemester.gpa - gpaWithout : 0;
    }
  }

  return {
    officialSemester,
    officialCumulative,
    predictedSemester,
    predictedCumulative,
    semesterImpactByCourseId,
  };
}

export function calculateTargetSemesterGpa(courses, targetGpa, gradingRules) {
  const eligible = (courses || []).filter(
    (c) => c && c.deletedAt == null && c.countInGpa && c.units > 0 && c.status !== 'DROPPED',
  );

  let completedUnits = 0;
  let completedWeighted = 0;
  let remainingUnits = 0;

  for (const course of eligible) {
    if (course.status === 'IN_PROGRESS') {
      remainingUnits += course.units;
    } else if (typeof course.finalGrade === 'number' && Number.isFinite(course.finalGrade)) {
      completedUnits += course.units;
      completedWeighted += course.finalGrade * course.units;
    }
  }

  if (!Number.isFinite(targetGpa) || targetGpa < 0 || targetGpa > gradingRules.maxGrade) {
    return {
      status: 'INVALID_TARGET',
      targetGpa,
      requiredAverageGrade: null,
      maxAchievableGpa: null,
      remainingUnits,
      completedUnits,
    };
  }

  if (remainingUnits <= 0) {
    return {
      status: 'NO_REMAINING_COURSES',
      targetGpa,
      requiredAverageGrade: null,
      maxAchievableGpa: completedUnits > 0 ? completedWeighted / completedUnits : null,
      remainingUnits: 0,
      completedUnits,
    };
  }

  const totalUnits = completedUnits + remainingUnits;
  const maxAchievableGpa = (completedWeighted + gradingRules.maxGrade * remainingUnits) / totalUnits;
  const rawRequired = (targetGpa * totalUnits - completedWeighted) / remainingUnits;

  let status = 'UNACHIEVABLE';
  let requiredAverageGrade = rawRequired;
  if (rawRequired <= 1e-9) {
    status = 'ALREADY_ACHIEVED';
    requiredAverageGrade = 0;
  } else if (rawRequired <= gradingRules.maxGrade + 1e-9) {
    status = 'ACHIEVABLE';
    requiredAverageGrade = Math.min(gradingRules.maxGrade, Math.max(0, rawRequired));
  }

  return {
    status,
    targetGpa,
    requiredAverageGrade,
    maxAchievableGpa,
    remainingUnits,
    completedUnits,
  };
}

export function computeSemesterIntelligence({
  activeSemester,
  allCourses = [],
  sessions = [],
  assessments = [],
  tasks = [],
  nowMillis = Date.now(),
  todayStartMillis,
  todayDayIndex,
  semesterStartDayMillis = null,
}) {
  const HOUR_MILLIS = 60 * 60 * 1000;
  const CLUSTER_THRESHOLD = 48 * HOUR_MILLIS;
  const WINDOW_END = todayStartMillis + 7 * DAY_MILLIS;
  const TOMORROW_START = todayStartMillis + DAY_MILLIS;

  const activeAll = (allCourses || []).filter((c) => c.deletedAt == null);
  const allCourseMap = new Map(activeAll.map((c) => [c.id, c]));
  const activeNonDropped = activeSemester
    ? activeAll.filter((c) => c.semesterId === activeSemester.id && c.status !== 'DROPPED')
    : [];
  const activeCourseMap = new Map(activeNonDropped.map((c) => [c.id, c]));

  let academicWeekNumber = null;
  let academicWeekParity = null;
  let semesterProgressFraction = 0;

  if (activeSemester && activeSemester.deletedAt == null) {
    const startDay = semesterStartDayMillis ?? activeSemester.startDate;
    if (todayStartMillis >= startDay) {
      const daysElapsed = Math.floor((todayStartMillis - startDay) / DAY_MILLIS);
      academicWeekNumber = Math.floor(daysElapsed / 7) + 1;
      academicWeekParity = academicWeekNumber % 2 === 1 ? 'ODD' : 'EVEN';
    }
    const duration = activeSemester.endDate - activeSemester.startDate;
    if (duration > 0) {
      semesterProgressFraction = Math.max(0, Math.min(1, (nowMillis - activeSemester.startDate) / duration));
    }
  }

  const upcomingActiveExams = (assessments || [])
    .filter((a) => a.deletedAt == null && a.date >= todayStartMillis && activeCourseMap.has(a.courseId))
    .map((exam) => ({
      exam,
      ts: exam.date + Math.max(0, Math.min(1439, exam.startTime || 0)) * 60_000,
    }))
    .sort((a, b) => a.ts - b.ts);

  let examClusterAlert = null;
  let clusterPairs = 0;
  for (let i = 0; i < upcomingActiveExams.length - 1; i += 1) {
    const first = upcomingActiveExams[i];
    const second = upcomingActiveExams[i + 1];
    const diff = second.ts - first.ts;
    if (diff >= 0 && diff <= CLUSTER_THRESHOLD) {
      clusterPairs += 1;
      if (!examClusterAlert) {
        examClusterAlert = {
          firstCourseName: activeCourseMap.get(first.exam.courseId)?.name || first.exam.title,
          secondCourseName: activeCourseMap.get(second.exam.courseId)?.name || second.exam.title,
          hoursBetween: Math.max(1, Math.round(diff / HOUR_MILLIS)),
          clusteredPairCount: 1,
        };
      }
    }
  }
  if (examClusterAlert && clusterPairs > 1) {
    examClusterAlert.clusteredPairCount = clusterPairs;
  }

  const smartTimeline = [];
  for (const s of sessions || []) {
    if (
      s.deletedAt == null &&
      s.dayOfWeek === todayDayIndex &&
      activeCourseMap.has(s.courseId) &&
      (academicWeekParity == null || s.weekType === 'EVERY' || s.weekType === academicWeekParity)
    ) {
      const course = activeCourseMap.get(s.courseId);
      smartTimeline.push({
        id: `class_${s.id}`,
        type: 'CLASS',
        title: course.name,
        courseName: course.name,
        sortTimestampMillis: todayStartMillis + Math.max(0, Math.min(1439, s.startTime || 0)) * 60_000,
        minuteOfDay: s.startTime,
        isToday: true,
        isOverdue: false,
        location: s.location || null,
        seatNumber: null,
        taskId: null,
      });
    }
  }

  for (const { exam, ts } of upcomingActiveExams) {
    if (ts < WINDOW_END) {
      smartTimeline.push({
        id: `exam_${exam.id}`,
        type: 'EXAM',
        title: exam.title,
        courseName: activeCourseMap.get(exam.courseId)?.name || null,
        sortTimestampMillis: ts,
        minuteOfDay: exam.startTime,
        isToday: exam.date >= todayStartMillis && exam.date < TOMORROW_START,
        isOverdue: ts < nowMillis,
        location: exam.location || null,
        seatNumber: exam.seatNumber || null,
        taskId: null,
      });
    }
  }

  for (const task of tasks || []) {
    if (task.deletedAt == null && !task.isDone && task.deadline != null && task.deadline < WINDOW_END) {
      const course = task.courseId ? allCourseMap.get(task.courseId) : null;
      smartTimeline.push({
        id: `task_${task.id}`,
        type: 'TASK',
        title: task.title,
        courseName: course?.name || null,
        sortTimestampMillis: task.deadline,
        minuteOfDay: null,
        isToday: task.deadline >= todayStartMillis && task.deadline < TOMORROW_START,
        isOverdue: task.deadline < nowMillis,
        location: null,
        seatNumber: null,
        taskId: task.id,
      });
    }
  }

  smartTimeline.sort((a, b) => a.sortTimestampMillis - b.sortTimestampMillis);

  return {
    academicWeekNumber,
    academicWeekParity,
    semesterProgressFraction,
    examClusterAlert,
    smartTimeline: smartTimeline.slice(0, 6),
  };
}

export function weeksOverlap(first, second) {
  return first === 'EVERY' || second === 'EVERY' || first === second;
}

export function timesOverlap(aStart, aEnd, bStart, bEnd) {
  return aStart < bEnd && aEnd > bStart;
}

export function detectClassConflict({
  dayOfWeek,
  startTime,
  endTime,
  weekType,
  existingSessions,
  editingSessionId = null,
}) {
  if (dayOfWeek < 0 || dayOfWeek > 6 || startTime < 0 || endTime > 1440 || endTime <= startTime) {
    return { status: 'INVALID_TIME_RANGE', conflicts: [] };
  }
  const conflicts = existingSessions.filter(
    (s) =>
      s.deletedAt == null &&
      s.id !== editingSessionId &&
      s.dayOfWeek === dayOfWeek &&
      weeksOverlap(weekType, s.weekType) &&
      timesOverlap(startTime, endTime, s.startTime, s.endTime),
  );
  return {
    status: conflicts.length === 0 ? 'NO_CONFLICT' : 'CONFLICT',
    conflicts,
  };
}

export function evaluateAttendance(records, gradingRules) {
  const active = records.filter((r) => r.deletedAt == null);
  const presentCount = active.filter((r) => r.status === 'PRESENT').length;
  const absentCount = active.filter((r) => r.status === 'ABSENT').length;
  const excusedCount = active.filter((r) => r.status === 'EXCUSED').length;
  const maxAbsences = Math.max(0, gradingRules.maxAbsences || 0);
  const remainingAbsences = Math.max(0, maxAbsences - absentCount);

  let alertLevel = 'SAFE';
  if (maxAbsences === 0) {
    alertLevel = absentCount > 0 ? 'EXCEEDED' : 'SAFE';
  } else if (absentCount > maxAbsences) {
    alertLevel = 'EXCEEDED';
  } else if (absentCount === maxAbsences || (maxAbsences >= 2 && absentCount === maxAbsences - 1)) {
    alertLevel = 'WARNING';
  }

  return {
    presentCount,
    absentCount,
    excusedCount,
    recordedSessions: active.length,
    maxAbsences,
    totalSessionsPerCourse: gradingRules.totalSessionsPerCourse,
    remainingAbsences,
    alertLevel,
  };
}

export function shouldShowBackupReminder({
  hasCourseOrTask,
  lastBackupExportAt,
  snoozedUntil,
  now = Date.now(),
}) {
  if (!hasCourseOrTask) return false;
  if (now < (snoozedUntil || 0)) return false;
  if (lastBackupExportAt == null) return true;
  return now - lastBackupExportAt > BACKUP_REMINDER_INTERVAL_MILLIS;
}

const VALID_LANGUAGES = new Set(['PERSIAN', 'ENGLISH']);
const VALID_CALENDARS = new Set(['JALALI', 'GREGORIAN']);
const VALID_THEMES = new Set(['SYSTEM', 'DARK', 'LIGHT']);
const VALID_COURSE_TYPES = new Set(['THEORY', 'PRACTICAL']);
const VALID_COURSE_STATUSES = new Set(['IN_PROGRESS', 'PASSED', 'FAILED', 'DROPPED']);
const VALID_WEEK_TYPES = new Set(['EVERY', 'ODD', 'EVEN']);
const VALID_ASSESSMENT_TYPES = new Set(['QUIZ', 'MIDTERM', 'FINAL', 'PROJECT', 'OTHER']);
const VALID_ATTENDANCE_STATUSES = new Set(['PRESENT', 'ABSENT', 'EXCUSED']);

export function encodeBackup(state, exportedAtUtc = Date.now()) {
  const envelope = {
    schemaVersion: BACKUP_SCHEMA_VERSION,
    appId: BACKUP_APP_ID,
    exportedAtUtc,
    preferences: {
      language: state.preferences.language,
      calendarType: state.preferences.calendarType,
      themeMode: state.preferences.themeMode,
      gradingRules: { ...state.preferences.gradingRules },
    },
    semesters: state.semesters || [],
    courses: state.courses || [],
    classSessions: state.classSessions || [],
    assessments: state.assessments || [],
    attendanceRecords: state.attendanceRecords || [],
    tasks: state.tasks || [],
    studyNotes: state.studyNotes || [],
  };

  const summary = {
    schemaVersion: envelope.schemaVersion,
    exportedAtUtc,
    semesterCount: envelope.semesters.filter((x) => x.deletedAt == null).length,
    courseCount: envelope.courses.filter((x) => x.deletedAt == null).length,
    sessionCount: envelope.classSessions.filter((x) => x.deletedAt == null).length,
    assessmentCount: envelope.assessments.filter((x) => x.deletedAt == null).length,
    attendanceCount: envelope.attendanceRecords.filter((x) => x.deletedAt == null).length,
    taskCount: envelope.tasks.filter((x) => x.deletedAt == null).length,
    noteCount: envelope.studyNotes.filter((x) => x.deletedAt == null).length,
  };

  return { json: JSON.stringify(envelope, null, 2), summary };
}

export function decodeAndValidateBackup(rawJson) {
  let envelope;
  try {
    envelope = JSON.parse(rawJson);
  } catch {
    return { valid: false, error: 'INVALID_JSON' };
  }

  if (!envelope || typeof envelope !== 'object') {
    return { valid: false, error: 'INVALID_JSON' };
  }
  if (envelope.appId !== BACKUP_APP_ID) {
    return { valid: false, error: 'UNSUPPORTED_APP_ID' };
  }
  if (!Number.isInteger(envelope.schemaVersion) || envelope.schemaVersion < 1 || envelope.schemaVersion > BACKUP_SCHEMA_VERSION) {
    return { valid: false, error: 'UNSUPPORTED_SCHEMA_VERSION', version: envelope.schemaVersion };
  }

  const prefs = envelope.preferences;
  if (
    !prefs ||
    !VALID_LANGUAGES.has(prefs.language) ||
    !VALID_CALENDARS.has(prefs.calendarType) ||
    !VALID_THEMES.has(prefs.themeMode)
  ) {
    return { valid: false, error: 'INVALID_ENTITY_DATA' };
  }

  const rulesError = validateGradingRules(prefs.gradingRules);
  if (rulesError) {
    return { valid: false, error: 'INVALID_GRADING_RULES', rulesError };
  }

  const semesters = Array.isArray(envelope.semesters) ? envelope.semesters : [];
  const courses = Array.isArray(envelope.courses) ? envelope.courses : [];
  const classSessions = Array.isArray(envelope.classSessions) ? envelope.classSessions : [];
  const assessments = Array.isArray(envelope.assessments) ? envelope.assessments : [];
  const attendanceRecords = Array.isArray(envelope.attendanceRecords) ? envelope.attendanceRecords : [];
  const tasks = Array.isArray(envelope.tasks) ? envelope.tasks : [];
  const studyNotes = Array.isArray(envelope.studyNotes) ? envelope.studyNotes : [];

  const semesterIds = new Set();
  for (const s of semesters) {
    if (!s.id || !String(s.title || '').trim() || s.endDate < s.startDate || semesterIds.has(s.id)) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    semesterIds.add(s.id);
  }

  const courseIds = new Set();
  for (const c of courses) {
    if (
      !c.id ||
      !String(c.name || '').trim() ||
      !Number.isInteger(c.units) ||
      c.units <= 0 ||
      !VALID_COURSE_TYPES.has(c.type) ||
      !VALID_COURSE_STATUSES.has(c.status) ||
      courseIds.has(c.id)
    ) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (c.finalGrade != null && (!Number.isFinite(c.finalGrade) || c.finalGrade < 0)) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (!semesterIds.has(c.semesterId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    courseIds.add(c.id);
  }

  const sessionIds = new Set();
  for (const s of classSessions) {
    if (
      !s.id ||
      sessionIds.has(s.id) ||
      !Number.isInteger(s.dayOfWeek) ||
      s.dayOfWeek < 0 ||
      s.dayOfWeek > 6 ||
      !Number.isInteger(s.startTime) ||
      s.startTime < 0 ||
      s.startTime > 1439 ||
      !Number.isInteger(s.endTime) ||
      s.endTime < 1 ||
      s.endTime > 1440 ||
      s.startTime >= s.endTime ||
      !VALID_WEEK_TYPES.has(s.weekType)
    ) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (!courseIds.has(s.courseId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    sessionIds.add(s.id);
  }

  const assessmentIds = new Set();
  for (const a of assessments) {
    if (
      !a.id ||
      !String(a.title || '').trim() ||
      assessmentIds.has(a.id) ||
      !VALID_ASSESSMENT_TYPES.has(a.type) ||
      !Number.isFinite(a.maxScore) ||
      a.maxScore <= 0 ||
      !Number.isFinite(a.weight) ||
      a.weight < 0 ||
      (a.score != null && (!Number.isFinite(a.score) || a.score < 0 || a.score > a.maxScore))
    ) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (!courseIds.has(a.courseId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    assessmentIds.add(a.id);
  }

  const attendanceIds = new Set();
  for (const r of attendanceRecords) {
    if (!r.id || attendanceIds.has(r.id) || !VALID_ATTENDANCE_STATUSES.has(r.status)) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (!courseIds.has(r.courseId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    attendanceIds.add(r.id);
  }

  const taskIds = new Set();
  for (const t of tasks) {
    if (!t.id || !String(t.title || '').trim() || taskIds.has(t.id)) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (t.courseId != null && !courseIds.has(t.courseId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    taskIds.add(t.id);
  }

  const noteIds = new Set();
  for (const n of studyNotes) {
    if (!n.id || !String(n.title || '').trim() || noteIds.has(n.id)) {
      return { valid: false, error: 'INVALID_ENTITY_DATA' };
    }
    if (n.courseId != null && !courseIds.has(n.courseId)) {
      return { valid: false, error: 'REFERENTIAL_INTEGRITY_ERROR' };
    }
    noteIds.add(n.id);
  }

  const summary = {
    schemaVersion: envelope.schemaVersion,
    exportedAtUtc: envelope.exportedAtUtc,
    semesterCount: semesters.filter((x) => x.deletedAt == null).length,
    courseCount: courses.filter((x) => x.deletedAt == null).length,
    sessionCount: classSessions.filter((x) => x.deletedAt == null).length,
    assessmentCount: assessments.filter((x) => x.deletedAt == null).length,
    attendanceCount: attendanceRecords.filter((x) => x.deletedAt == null).length,
    taskCount: tasks.filter((x) => x.deletedAt == null).length,
    noteCount: studyNotes.filter((x) => x.deletedAt == null).length,
  };

  return {
    valid: true,
    summary,
    snapshot: {
      preferences: {
        language: prefs.language,
        calendarType: prefs.calendarType,
        themeMode: prefs.themeMode,
        gradingRules: { ...prefs.gradingRules },
      },
      semesters,
      courses,
      classSessions,
      assessments,
      attendanceRecords,
      tasks,
      studyNotes,
    },
  };
}
