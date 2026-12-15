import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildIcs,
  buildStudyPlan,
  calendarDayDiff,
  escapeIcsText,
  foldIcsLine,
  requiredScoreForTarget,
  searchEverything,
  summarizeFocus,
} from '../js/planning.js';

const DAY = 24 * 60 * 60 * 1000;
// Fixed local "today": 2026-12-05 10:00 local time.
const NOW = new Date(2026, 11, 5, 10, 0, 0).getTime();
const localDay = (y, m, d) => new Date(y, m, d).getTime();

test('calendarDayDiff counts local calendar days', () => {
  assert.equal(calendarDayDiff(NOW, localDay(2026, 11, 8)), 3);
  assert.equal(calendarDayDiff(NOW, NOW + 3 * DAY - 1000), 3); // still 8 Dec locally
  assert.equal(calendarDayDiff(NOW, NOW + DAY - 1000 - 10 * 3600 * 1000), 0); // same day
  assert.equal(calendarDayDiff(NOW, localDay(2026, 11, 4)), -1);
});

test('requiredScoreForTarget: weights must total 100', () => {
  const r = requiredScoreForTarget({
    assessments: [{ score: 15, maxScore: 20, weight: 40 }, { score: null, maxScore: 20, weight: 40 }],
    targetGrade: 16,
    maxGrade: 20,
  });
  assert.equal(r.status, 'WEIGHTS_NOT_100');
  assert.equal(r.weightSum, 80);
});

test('requiredScoreForTarget: computes the needed score on remaining weight', () => {
  // 40% already earned 15/20 -> contributes 0.4*15 = 6 of 20 scale.
  // Target 16 -> remaining 60% must give 10 on the 20-scale -> required 10/20 = 50%.
  const r = requiredScoreForTarget({
    assessments: [{ score: 15, maxScore: 20, weight: 40 }, { score: null, maxScore: 20, weight: 60 }],
    targetGrade: 16,
    maxGrade: 20,
  });
  assert.equal(r.status, 'OK');
  assert.ok(Math.abs(r.requiredOnMaxGrade - 16.666666) < 0.01 || Math.abs(r.requiredOnMaxGrade - 16.67) < 0.01);
  assert.ok(Math.abs(r.earned - 6) < 1e-9);
});

test('requiredScoreForTarget: unreachable, already reached, no remaining', () => {
  const base = { maxGrade: 20 };
  const unreachable = requiredScoreForTarget({
    ...base,
    assessments: [{ score: 2, maxScore: 20, weight: 50 }, { score: null, maxScore: 20, weight: 50 }],
    targetGrade: 19,
  });
  assert.equal(unreachable.status, 'UNREACHABLE');

  const reached = requiredScoreForTarget({
    ...base,
    assessments: [{ score: 20, maxScore: 20, weight: 50 }, { score: null, maxScore: 20, weight: 50 }],
    targetGrade: 10,
  });
  assert.equal(reached.status, 'ALREADY_REACHED');

  const done = requiredScoreForTarget({
    ...base,
    assessments: [{ score: 12, maxScore: 20, weight: 100 }],
    targetGrade: 10,
  });
  assert.equal(done.status, 'NO_REMAINING');
});

test('buildStudyPlan: nearer exams get more time and past exams are dropped', () => {
  const exams = [
    { id: 'e1', courseId: 'c1', date: localDay(2026, 11, 8) }, // 3 days away
    { id: 'e2', courseId: 'c2', date: localDay(2026, 11, 20) }, // 15 days away
    { id: 'e3', courseId: 'c3', date: localDay(2026, 11, 1) }, // past
  ];
  const plan = buildStudyPlan({ exams, nowMs: NOW, dailyMinutes: 60, days: 3 });
  assert.equal(plan.length, 3);
  const items = plan[0].items;
  assert.equal(items.length, 2);
  const c1 = items.find((i) => i.courseId === 'c1').minutes;
  const c2 = items.find((i) => i.courseId === 'c2').minutes;
  assert.ok(c1 > c2, 'nearer exam should get more minutes');
  assert.ok(items.every((i) => i.minutes % 5 === 0));
  assert.ok(items.every((i) => i.courseId !== 'c3'));
});

test('buildStudyPlan: no study on or after the exam day', () => {
  const exams = [{ id: 'e1', courseId: 'c1', date: localDay(2026, 11, 6) }]; // 1 day away
  const plan = buildStudyPlan({ exams, nowMs: NOW, dailyMinutes: 60, days: 3 });
  assert.equal(plan[0].items.length, 1);
  assert.equal(plan[1].items.length, 0);
});

test('summarizeFocus aggregates today, week, and per course', () => {
  const sessions = [
    { courseId: 'a', minutes: 25, endedAt: NOW - 1000 },
    { courseId: 'a', minutes: 50, endedAt: NOW - 3 * DAY },
    { courseId: 'b', minutes: 25, endedAt: NOW - 10 * DAY },
    { courseId: 'b', minutes: -5, endedAt: NOW },
  ];
  const s = summarizeFocus(sessions, NOW);
  assert.equal(s.todayMinutes, 25);
  assert.equal(s.weekMinutes, 75);
  assert.equal(s.totalMinutes, 100);
  assert.deepEqual(s.perCourse[0], { courseId: 'a', minutes: 75 });
});

test('searchEverything matches across kinds, skips deleted, normalizes Arabic yeh', () => {
  const state = {
    courses: [{ id: 'c1', name: 'ریاضی عمومی', code: 'MATH101' }, { id: 'c2', name: 'فیزیک', deletedAt: 1 }],
    tasks: [{ id: 't1', title: 'تمرین ریاضی', courseId: 'c1' }],
    assessments: [{ id: 'e1', title: 'میان‌ترم', courseId: 'c1' }],
    studyNotes: [{ id: 'n1', title: 'خلاصه', content: 'مشتق و انتگرال', courseId: 'c1' }],
  };
  const r = searchEverything(state, 'رياضي'); // Arabic yeh
  assert.equal(r.courses.length, 1);
  assert.equal(r.tasks.length, 1);
  assert.equal(r.tasks[0].subtitle, 'ریاضی عمومی');
  assert.equal(searchEverything(state, 'فیزیک').courses.length, 0);
  assert.equal(searchEverything(state, 'انتگرال').notes.length, 1);
  assert.deepEqual(searchEverything(state, '   '), { courses: [], tasks: [], exams: [], notes: [] });
});

test('escapeIcsText escapes separators and newlines', () => {
  assert.equal(escapeIcsText('a,b;c\\d\ne'), 'a\\,b\\;c\\\\d\\ne');
});

test('foldIcsLine keeps lines at or under 75 octets, including multibyte text', () => {
  const folded = foldIcsLine('SUMMARY:' + 'ا'.repeat(80));
  for (const part of folded.split('\r\n')) {
    assert.ok(new TextEncoder().encode(part).length <= 75, 'line too long');
  }
  assert.equal(folded.replace(/\r\n /g, ''), 'SUMMARY:' + 'ا'.repeat(80));
});

test('buildIcs: classes repeat weekly, exams and tasks are exported, deleted items are skipped', () => {
  const courses = [{ id: 'c1', name: 'ریاضی', deletedAt: null }];
  const sessions = [
    { id: 's1', courseId: 'c1', dayOfWeek: 0, startTime: 540, endTime: 630, weekType: 'EVERY', location: 'A1' },
    { id: 's2', courseId: 'c1', dayOfWeek: 1, startTime: 600, endTime: 690, weekType: 'ODD' },
    { id: 's3', courseId: 'c1', dayOfWeek: 2, startTime: 600, endTime: 690, weekType: 'EVERY', deletedAt: 5 },
  ];
  const assessments = [{ id: 'e1', courseId: 'c1', title: 'میان‌ترم', date: localDay(2026, 11, 20), startTime: 540, location: 'Hall, 2' }];
  const tasks = [
    { id: 't1', title: 'تحویل, پروژه', deadline: NOW + DAY, isDone: false, notes: 'a;b' },
    { id: 't2', title: 'بدون مهلت', deadline: null, isDone: false },
  ];
  const ics = buildIcs({ sessions, courses, assessments, tasks, nowMs: NOW });

  assert.ok(ics.startsWith('BEGIN:VCALENDAR\r\n'));
  assert.ok(ics.trimEnd().endsWith('END:VCALENDAR'));
  assert.equal((ics.match(/BEGIN:VEVENT/g) || []).length, 3); // s1, s2, e1 (s3 deleted)
  assert.equal((ics.match(/BEGIN:VTODO/g) || []).length, 1); // t2 has no deadline
  assert.ok(ics.includes('RRULE:FREQ=WEEKLY;COUNT=16'));
  assert.ok(ics.includes('RRULE:FREQ=WEEKLY;INTERVAL=2;COUNT=8'));
  assert.ok(ics.includes('LOCATION:Hall\\, 2'));
  assert.ok(ics.includes('DESCRIPTION:a\\;b'));
  assert.ok(ics.includes('STATUS:NEEDS-ACTION'));
  // Floating local start for the exam: 540 minutes = 09:00.
  assert.ok(ics.includes('DTSTART:20261220T090000'));
});

test('buildIcs: class start date lands on the requested weekday', () => {
  const sessions = [{ id: 's1', courseId: 'c1', dayOfWeek: 0, startTime: 540, endTime: 600, weekType: 'EVERY' }]; // Saturday
  const ics = buildIcs({ sessions, courses: [{ id: 'c1', name: 'x' }], nowMs: NOW });
  const m = ics.match(/DTSTART:(\d{4})(\d{2})(\d{2})T/);
  const d = new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
  assert.equal(d.getDay(), 6); // JS Saturday
  assert.ok(d.getTime() >= new Date(2026, 11, 5).getTime());
});
