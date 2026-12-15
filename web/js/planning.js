// Pure student-planning logic: calendar export, countdowns, study plan, grade-needed
// calculator, focus summaries and global search. No DOM or storage access, so it is unit-tested.
import { DAY_MILLIS } from './domain.js';

const MAX_SEARCH_RESULTS = 20;
const COURSE_SEMESTER_WEEKS = 16; // matches totalSessionsPerCourse default

// ---------- calendar-day helpers (local time, DST-safe) ----------

function localParts(ms) {
  const d = new Date(ms);
  return { y: d.getFullYear(), m: d.getMonth(), d: d.getDate() };
}

// Whole calendar days from `fromMs` to `toMs` (local dates, not 24h multiples).
export function calendarDayDiff(fromMs, toMs) {
  const a = localParts(fromMs);
  const b = localParts(toMs);
  return Math.round((Date.UTC(b.y, b.m, b.d) - Date.UTC(a.y, a.m, a.d)) / DAY_MILLIS);
}

// Saturday-first index (0 = Saturday .. 6 = Friday) -> JS getDay() (0 = Sunday).
function jsDayFromAcademic(dayOfWeek) {
  return (dayOfWeek + 6) % 7;
}

// ---------- countdowns ----------

export function daysUntil(examDateMs, nowMs) {
  return calendarDayDiff(nowMs, examDateMs);
}

export function countdownLabel(days) {
  if (days < 0) return { kind: 'PAST' };
  if (days === 0) return { kind: 'TODAY' };
  return { kind: 'DAYS', days };
}

// ---------- study plan ----------

// Spreads `dailyMinutes` across courses that still have an upcoming exam. Courses with a nearer
// exam get a larger share. Study is only planned on days strictly before the exam.
export function buildStudyPlan({ exams, nowMs, dailyMinutes = 60, days = 7, horizonDays = 21, stepMinutes = 5 }) {
  const upcoming = (exams || [])
    .map((e) => ({ ...e, left: daysUntil(e.date, nowMs) }))
    .filter((e) => e.left >= 1 && e.left <= horizonDays);

  const plan = [];
  for (let offset = 0; offset < days; offset += 1) {
    const dayMs = new Date(localParts(nowMs).y, localParts(nowMs).m, localParts(nowMs).d + offset).getTime();
    // Only exams that are still ahead on this day.
    const active = upcoming.filter((e) => e.left - offset >= 1);
    // Nearest exam per course.
    const nearest = new Map();
    for (const e of active) {
      const cur = nearest.get(e.courseId);
      if (!cur || e.left - offset < cur.left - offset) nearest.set(e.courseId, e);
    }
    const items = [];
    if (dailyMinutes > 0 && nearest.size > 0) {
      const weights = [...nearest.values()].map((e) => ({ e, w: 1 / (e.left - offset) }));
      const totalW = weights.reduce((sum, x) => sum + x.w, 0);
      for (const { e, w } of weights) {
        const raw = (dailyMinutes * w) / totalW;
        const minutes = Math.max(stepMinutes, Math.round(raw / stepMinutes) * stepMinutes);
        items.push({ courseId: e.courseId, examId: e.id, minutes, daysLeft: e.left - offset });
      }
    }
    plan.push({ offset, dateMs: dayMs, items });
  }
  return plan;
}

// ---------- grade-needed calculator ----------

// `assessments` belong to one course: [{ score|null, maxScore, weight (percent) }].
// Weights must total 100 so the remaining weight is well defined.
export function requiredScoreForTarget({ assessments, targetGrade, maxGrade }) {
  if (!Number.isFinite(targetGrade) || !Number.isFinite(maxGrade) || maxGrade <= 0) {
    return { status: 'INVALID_INPUT' };
  }
  let weightSum = 0;
  let remainingWeight = 0;
  let earned = 0;
  for (const a of assessments) {
    const w = Number.isFinite(a.weight) ? a.weight : 0;
    weightSum += w;
    if (a.score == null) remainingWeight += w;
    else earned += (a.score / a.maxScore) * maxGrade * (w / 100);
  }
  if (assessments.length === 0 || weightSum === 0) return { status: 'NO_WEIGHTS' };
  if (weightSum !== 100) return { status: 'WEIGHTS_NOT_100', weightSum };
  if (remainingWeight === 0) return { status: 'NO_REMAINING', earned };

  const maxPossible = earned + (remainingWeight / 100) * maxGrade;
  const requiredOnMaxGrade = (targetGrade - earned) / (remainingWeight / 100);
  if (requiredOnMaxGrade <= 0) return { status: 'ALREADY_REACHED', earned, maxPossible };
  if (requiredOnMaxGrade > maxGrade) return { status: 'UNREACHABLE', earned, maxPossible };
  return {
    status: 'OK',
    earned,
    maxPossible,
    requiredOnMaxGrade,
    requiredPercent: (requiredOnMaxGrade / maxGrade) * 100,
  };
}

// ---------- focus (Pomodoro) summaries ----------

export function summarizeFocus(sessions, nowMs) {
  let todayMinutes = 0;
  let weekMinutes = 0;
  let totalMinutes = 0;
  const perCourse = new Map();
  for (const s of sessions || []) {
    const minutes = Number.isFinite(s.minutes) && s.minutes > 0 ? s.minutes : 0;
    const ago = calendarDayDiff(s.endedAt, nowMs);
    totalMinutes += minutes;
    if (ago === 0) todayMinutes += minutes;
    if (ago >= 0 && ago < 7) weekMinutes += minutes;
    const key = s.courseId || '';
    perCourse.set(key, (perCourse.get(key) || 0) + minutes);
  }
  const perCourseList = [...perCourse.entries()]
    .map(([courseId, minutes]) => ({ courseId: courseId || null, minutes }))
    .sort((a, b) => b.minutes - a.minutes);
  return { todayMinutes, weekMinutes, totalMinutes, perCourse: perCourseList };
}

// ---------- global search ----------

function normalizeQuery(q) {
  return String(q || '')
    .normalize('NFKC')
    .replace(/[\u064A\u0649]/g, '\u06CC') // Arabic yeh / alef maksura -> Persian yeh
    .replace(/\u0643/g, '\u06A9') // Arabic kaf -> Persian kaf
    .trim()
    .toLowerCase();
}

function matches(needle, ...fields) {
  return fields.some((f) => normalizeQuery(f).includes(needle));
}

export function searchEverything(state, query) {
  const needle = normalizeQuery(query);
  const empty = { courses: [], tasks: [], exams: [], notes: [] };
  if (!needle) return empty;
  const live = (arr) => (arr || []).filter((x) => x.deletedAt == null);
  const courses = live(state.courses);
  const courseName = new Map(courses.map((c) => [c.id, c.name]));

  const result = { ...empty };
  result.courses = courses
    .filter((c) => matches(needle, c.name, c.code, c.instructor))
    .slice(0, MAX_SEARCH_RESULTS)
    .map((c) => ({ kind: 'course', id: c.id, title: c.name, subtitle: c.code || '' }));
  result.tasks = live(state.tasks)
    .filter((t) => matches(needle, t.title, t.notes))
    .slice(0, MAX_SEARCH_RESULTS)
    .map((t) => ({ kind: 'task', id: t.id, title: t.title, subtitle: courseName.get(t.courseId) || '' }));
  result.exams = live(state.assessments)
    .filter((e) => matches(needle, e.title, e.location))
    .slice(0, MAX_SEARCH_RESULTS)
    .map((e) => ({ kind: 'exam', id: e.id, title: e.title, subtitle: courseName.get(e.courseId) || '' }));
  result.notes = live(state.studyNotes)
    .filter((n) => matches(needle, n.title, n.content))
    .slice(0, MAX_SEARCH_RESULTS)
    .map((n) => ({ kind: 'note', id: n.id, title: n.title, subtitle: courseName.get(n.courseId) || '' }));
  return result;
}

// ---------- ICS calendar export ----------

const encoder = new TextEncoder();

export function escapeIcsText(value) {
  return String(value ?? '')
    .replace(/\\/g, '\\\\')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,')
    .replace(/\r\n|\r|\n/g, '\\n');
}

// RFC 5545 line folding: at most 75 octets per line, continuation lines start with a space.
export function foldIcsLine(line) {
  const out = [];
  let current = '';
  let bytes = 0;
  for (const ch of line) {
    const size = encoder.encode(ch).length;
    const limit = out.length === 0 ? 75 : 74;
    if (bytes + size > limit) {
      out.push(current);
      current = ch;
      bytes = size;
    } else {
      current += ch;
      bytes += size;
    }
  }
  out.push(current);
  return out.map((part, i) => (i === 0 ? part : ' ' + part)).join('\r\n');
}

function pad(n, w = 2) {
  return String(n).padStart(w, '0');
}

// Floating local time (no TZID): the device's own zone applies when imported.
function icsLocal(date) {
  return `${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}T${pad(date.getHours())}${pad(date.getMinutes())}00`;
}

function icsUtcStamp(ms) {
  const d = new Date(ms);
  return `${d.getUTCFullYear()}${pad(d.getUTCMonth() + 1)}${pad(d.getUTCDate())}T${pad(d.getUTCHours())}${pad(d.getUTCMinutes())}${pad(d.getUTCSeconds())}Z`;
}

function atMinutes(dayMs, minutes) {
  const p = localParts(dayMs);
  return new Date(p.y, p.m, p.d, Math.floor(minutes / 60), minutes % 60, 0, 0);
}

function nextWeekdayOnOrAfter(nowMs, jsDay) {
  const p = localParts(nowMs);
  const base = new Date(p.y, p.m, p.d);
  const delta = (jsDay - base.getDay() + 7) % 7;
  return new Date(p.y, p.m, p.d + delta);
}

// Builds an .ics document. Classes repeat weekly for one semester (about 16 weeks; 8 for
// odd/even classes, since INTERVAL=2). Exams become 2-hour events. Tasks become VTODOs.
export function buildIcs({ sessions = [], courses = [], assessments = [], tasks = [], nowMs, prodId = '-//UniMate//Web//FA' }) {
  const courseName = new Map(courses.map((c) => [c.id, c]));
  const stamp = icsUtcStamp(nowMs);
  const lines = ['BEGIN:VCALENDAR', 'VERSION:2.0', `PRODID:${prodId}`, 'CALSCALE:GREGORIAN', 'METHOD:PUBLISH'];

  for (const s of sessions) {
    if (s.deletedAt != null) continue;
    const course = courseName.get(s.courseId);
    if (!course || course.deletedAt != null) continue;
    const first = nextWeekdayOnOrAfter(nowMs, jsDayFromAcademic(s.dayOfWeek));
    const start = atMinutes(first.getTime(), s.startTime);
    const end = atMinutes(first.getTime(), s.endTime);
    const odd = s.weekType === 'ODD' || s.weekType === 'EVEN';
    const count = odd ? COURSE_SEMESTER_WEEKS / 2 : COURSE_SEMESTER_WEEKS;
    const rule = odd ? `FREQ=WEEKLY;INTERVAL=2;COUNT=${count}` : `FREQ=WEEKLY;COUNT=${count}`;
    lines.push(
      'BEGIN:VEVENT',
      `UID:class-${s.id}@unimate.web`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${icsLocal(start)}`,
      `DTEND:${icsLocal(end)}`,
      `RRULE:${rule}`,
      `SUMMARY:${escapeIcsText(course.name)}`,
      ...(s.location ? [`LOCATION:${escapeIcsText(s.location)}`] : []),
      'END:VEVENT',
    );
  }

  for (const e of assessments) {
    if (e.deletedAt != null) continue;
    const course = courseName.get(e.courseId);
    if (!course || course.deletedAt != null) continue;
    const start = atMinutes(e.date, e.startTime);
    const end = new Date(start.getTime() + 2 * 60 * 60 * 1000);
    lines.push(
      'BEGIN:VEVENT',
      `UID:exam-${e.id}@unimate.web`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${icsLocal(start)}`,
      `DTEND:${icsLocal(end)}`,
      `SUMMARY:${escapeIcsText(`${course.name}: ${e.title}`)}`,
      ...(e.location ? [`LOCATION:${escapeIcsText(e.location)}`] : []),
      'END:VEVENT',
    );
  }

  for (const t of tasks) {
    if (t.deletedAt != null || t.deadline == null) continue;
    lines.push(
      'BEGIN:VTODO',
      `UID:task-${t.id}@unimate.web`,
      `DTSTAMP:${stamp}`,
      `DUE:${icsUtcStamp(t.deadline)}`,
      `SUMMARY:${escapeIcsText(t.title)}`,
      ...(t.notes ? [`DESCRIPTION:${escapeIcsText(t.notes)}`] : []),
      `STATUS:${t.isDone ? 'COMPLETED' : 'NEEDS-ACTION'}`,
      'END:VTODO',
    );
  }

  lines.push('END:VCALENDAR');
  return lines.map(foldIcsLine).join('\r\n') + '\r\n';
}
