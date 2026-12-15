import {
  BACKUP_SNOOZE_DURATION_MILLIS,
  decodeAndValidateBackup,
  defaultGradingRules,
  defaultPreferences,
  encodeBackup,
  validateGradingRules,
} from './domain.js';

const STORAGE_KEY = 'unimate_web_v1_state';

function createId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'id-' + Math.random().toString(36).slice(2) + '-' + Date.now().toString(36);
}

function createInitialState() {
  return {
    preferences: defaultPreferences(),
    lastBackupExportAt: null,
    backupReminderSnoozedUntil: 0,
    semesters: [],
    courses: [],
    classSessions: [],
    assessments: [],
    attendanceRecords: [],
    tasks: [],
    studyNotes: [],
    focusSessions: [],
  };
}

export class UniMateStore {
  constructor() {
    this.listeners = new Set();
    this.state = this.load();
  }

  load() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return createInitialState();
      const parsed = JSON.parse(raw);
      return {
        ...createInitialState(),
        ...parsed,
        preferences: {
          ...defaultPreferences(),
          ...(parsed.preferences || {}),
          gradingRules: {
            ...defaultGradingRules(),
            ...(parsed.preferences?.gradingRules || {}),
          },
        },
      };
    } catch {
      return createInitialState();
    }
  }

  save() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.state));
    } catch {
      // Ignore quota errors cleanly
    }
    for (const listener of this.listeners) listener(this.state);
  }

  subscribe(fn) {
    this.listeners.add(fn);
    return () => this.listeners.delete(fn);
  }

  getActiveSemesters() {
    return this.state.semesters.filter((s) => s.deletedAt == null);
  }

  getActiveSemester() {
    const list = this.getActiveSemesters();
    return list.find((s) => s.isActive) || list[0] || null;
  }

  getActiveCourses() {
    return this.state.courses.filter((c) => c.deletedAt == null);
  }

  getActiveSessions() {
    return this.state.classSessions.filter((s) => s.deletedAt == null);
  }

  getActiveAssessments() {
    return this.state.assessments.filter((a) => a.deletedAt == null);
  }

  getActiveAttendance() {
    return this.state.attendanceRecords.filter((a) => a.deletedAt == null);
  }

  getActiveTasks() {
    return this.state.tasks.filter((t) => t.deletedAt == null);
  }

  getActiveNotes() {
    return this.state.studyNotes.filter((n) => n.deletedAt == null);
  }

  setLanguage(language) {
    this.state.preferences.language = language;
    this.save();
  }

  setCalendarType(calendarType) {
    this.state.preferences.calendarType = calendarType;
    this.save();
  }

  setThemeMode(themeMode) {
    this.state.preferences.themeMode = themeMode;
    this.save();
  }

  updateGradingRules(rules) {
    const err = validateGradingRules(rules);
    if (err) return { ok: false, error: err };
    this.state.preferences.gradingRules = { ...rules };
    this.save();
    return { ok: true };
  }

  resetGradingRules() {
    this.state.preferences.gradingRules = defaultGradingRules();
    this.save();
  }

  snoozeBackupReminder() {
    this.state.backupReminderSnoozedUntil = Date.now() + BACKUP_SNOOZE_DURATION_MILLIS;
    this.save();
  }

  upsertSemester({ id, title, startDate, endDate, makeActive }) {
    const now = Date.now();
    const shouldActivate = Boolean(makeActive) || this.getActiveSemesters().length === 0;
    if (shouldActivate) {
      this.state.semesters = this.state.semesters.map((s) => ({ ...s, isActive: false, updatedAt: now }));
    }
    if (id) {
      this.state.semesters = this.state.semesters.map((s) =>
        s.id === id
          ? { ...s, title, startDate, endDate, isActive: shouldActivate ? true : s.isActive, updatedAt: now }
          : s,
      );
    } else {
      this.state.semesters.push({
        id: createId(),
        title,
        startDate,
        endDate,
        isActive: shouldActivate,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  setActiveSemester(id) {
    const now = Date.now();
    this.state.semesters = this.state.semesters.map((s) => ({
      ...s,
      isActive: s.id === id && s.deletedAt == null,
      updatedAt: now,
    }));
    this.save();
  }

  deleteSemester(id) {
    const now = Date.now();
    const deletedCourseIds = new Set(
      this.state.courses.filter((c) => c.semesterId === id).map((c) => c.id),
    );
    this.state.semesters = this.state.semesters.map((s) =>
      s.id === id ? { ...s, isActive: false, deletedAt: now, updatedAt: now } : s,
    );
    this.state.courses = this.state.courses.map((c) =>
      c.semesterId === id ? { ...c, deletedAt: now, updatedAt: now } : c,
    );
    this.state.classSessions = this.state.classSessions.map((x) =>
      deletedCourseIds.has(x.courseId) ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    this.state.assessments = this.state.assessments.map((x) =>
      deletedCourseIds.has(x.courseId) ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    this.state.attendanceRecords = this.state.attendanceRecords.map((x) =>
      deletedCourseIds.has(x.courseId) ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    const nextActive = this.getActiveSemesters()[0];
    if (nextActive && !this.getActiveSemesters().some((s) => s.isActive)) {
      this.setActiveSemester(nextActive.id);
      return;
    }
    this.save();
  }

  upsertCourse({ id, semesterId, code, name, units, type, instructor, status, finalGrade, countInGpa }) {
    const now = Date.now();
    if (id) {
      this.state.courses = this.state.courses.map((c) =>
        c.id === id
          ? { ...c, semesterId, code, name, units, type, instructor, status, finalGrade, countInGpa, updatedAt: now }
          : c,
      );
    } else {
      this.state.courses.push({
        id: createId(),
        semesterId,
        code,
        name,
        units,
        type,
        instructor,
        status,
        finalGrade,
        countInGpa,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  deleteCourse(id) {
    const now = Date.now();
    this.state.courses = this.state.courses.map((c) => (c.id === id ? { ...c, deletedAt: now, updatedAt: now } : c));
    this.state.classSessions = this.state.classSessions.map((x) =>
      x.courseId === id ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    this.state.assessments = this.state.assessments.map((x) =>
      x.courseId === id ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    this.state.attendanceRecords = this.state.attendanceRecords.map((x) =>
      x.courseId === id ? { ...x, deletedAt: now, updatedAt: now } : x,
    );
    this.save();
  }

  upsertSession({ id, courseId, dayOfWeek, startTime, endTime, location, weekType }) {
    const now = Date.now();
    if (id) {
      this.state.classSessions = this.state.classSessions.map((s) =>
        s.id === id ? { ...s, courseId, dayOfWeek, startTime, endTime, location, weekType, updatedAt: now } : s,
      );
    } else {
      this.state.classSessions.push({
        id: createId(),
        courseId,
        dayOfWeek,
        startTime,
        endTime,
        location,
        weekType,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  deleteSession(id) {
    const now = Date.now();
    this.state.classSessions = this.state.classSessions.map((s) =>
      s.id === id ? { ...s, deletedAt: now, updatedAt: now } : s,
    );
    this.save();
  }

  recordAttendance({ courseId, date, status }) {
    const now = Date.now();
    this.state.attendanceRecords.push({
      id: createId(),
      courseId,
      date,
      status,
      createdAt: now,
      updatedAt: now,
      deletedAt: null,
      syncStatus: 'LOCAL_ONLY',
    });
    this.save();
  }

  deleteAttendance(id) {
    const now = Date.now();
    this.state.attendanceRecords = this.state.attendanceRecords.map((a) =>
      a.id === id ? { ...a, deletedAt: now, updatedAt: now } : a,
    );
    this.save();
  }

  upsertAssessment({ id, courseId, type, title, date, startTime, location, seatNumber, score, maxScore, weight }) {
    const now = Date.now();
    if (id) {
      this.state.assessments = this.state.assessments.map((a) =>
        a.id === id
          ? { ...a, courseId, type, title, date, startTime, location, seatNumber, score, maxScore, weight, updatedAt: now }
          : a,
      );
    } else {
      this.state.assessments.push({
        id: createId(),
        courseId,
        type,
        title,
        date,
        startTime,
        location,
        seatNumber,
        score,
        maxScore,
        weight,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  deleteAssessment(id) {
    const now = Date.now();
    this.state.assessments = this.state.assessments.map((a) =>
      a.id === id ? { ...a, deletedAt: now, updatedAt: now } : a,
    );
    this.save();
  }

  upsertTask({ id, courseId, title, notes, deadline, isDone, reminderMinutesBefore = null }) {
    const now = Date.now();
    const reminder = deadline == null ? null : reminderMinutesBefore;
    if (id) {
      this.state.tasks = this.state.tasks.map((t) =>
        t.id === id
          ? {
              ...t,
              courseId,
              title,
              notes,
              deadline,
              isDone: Boolean(isDone),
              reminderMinutesBefore: reminder,
              updatedAt: now,
            }
          : t,
      );
    } else {
      this.state.tasks.push({
        id: createId(),
        courseId: courseId || null,
        title,
        notes: notes || '',
        deadline: deadline ?? null,
        isDone: Boolean(isDone),
        reminderMinutesBefore: reminder,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  toggleTaskDone(id) {
    const now = Date.now();
    this.state.tasks = this.state.tasks.map((t) =>
      t.id === id ? { ...t, isDone: !t.isDone, updatedAt: now } : t,
    );
    this.save();
  }

  deleteTask(id) {
    const now = Date.now();
    this.state.tasks = this.state.tasks.map((t) =>
      t.id === id ? { ...t, deletedAt: now, updatedAt: now } : t,
    );
    this.save();
  }

  /** Pomodoro/focus session. Not part of the JSON backup (see docs/RELEASE.md). */
  addFocusSession({ courseId, minutes }) {
    if (!Number.isFinite(minutes) || minutes <= 0) return false;
    if (!Array.isArray(this.state.focusSessions)) this.state.focusSessions = [];
    this.state.focusSessions.push({
      id: createId(),
      courseId: courseId || null,
      minutes: Math.round(minutes),
      endedAt: Date.now(),
    });
    this.save();
    return true;
  }

  /**
   * attachment: undefined = keep existing, null = remove, object = replace.
   * Shape: { name, type, size, dataUrl }.
   */
  upsertNote({ id, courseId, title, content, attachment }) {
    const now = Date.now();
    if (id) {
      this.state.studyNotes = this.state.studyNotes.map((n) => {
        if (n.id !== id) return n;
        const nextAttachment = attachment === undefined ? (n.attachment ?? null) : attachment;
        return { ...n, courseId: courseId || null, title, content, attachment: nextAttachment, updatedAt: now };
      });
    } else {
      this.state.studyNotes.push({
        id: createId(),
        courseId: courseId || null,
        title,
        content: content || '',
        attachment: attachment ?? null,
        createdAt: now,
        updatedAt: now,
        deletedAt: null,
        syncStatus: 'LOCAL_ONLY',
      });
    }
    this.save();
  }

  deleteNote(id) {
    const now = Date.now();
    this.state.studyNotes = this.state.studyNotes.map((n) =>
      n.id === id ? { ...n, deletedAt: now, updatedAt: now } : n,
    );
    this.save();
  }

  /** studyNotesOverride: notes with inline attachment data (see attachments.inline). */
  exportBackupJson(studyNotesOverride) {
    const result = encodeBackup(
      studyNotesOverride ? { ...this.state, studyNotes: studyNotesOverride } : this.state,
    );
    this.state.lastBackupExportAt = Date.now();
    this.save();
    return result;
  }

  inspectBackupJson(rawJson) {
    return decodeAndValidateBackup(rawJson);
  }

  restoreFromSnapshot(snapshot) {
    this.state = {
      ...createInitialState(),
      lastBackupExportAt: this.state.lastBackupExportAt,
      backupReminderSnoozedUntil: this.state.backupReminderSnoozedUntil,
      preferences: snapshot.preferences,
      semesters: snapshot.semesters,
      courses: snapshot.courses,
      classSessions: snapshot.classSessions,
      assessments: snapshot.assessments,
      attendanceRecords: snapshot.attendanceRecords,
      tasks: snapshot.tasks,
      studyNotes: snapshot.studyNotes,
    };
    this.save();
  }
}
