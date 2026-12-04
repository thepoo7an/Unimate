import { test } from 'node:test';
import assert from 'node:assert/strict';
import { combineDeadline, dueReminders, reminderFireAt, reminderKey, toTimeInputValue, DAY_MILLIS, isAttachmentTooLarge } from '../js/reminders.js';
import { appendErrorReport, readErrorReports, clearErrorReports, formatErrorReports, MAX_ERROR_REPORTS, installErrorLogger, ERROR_LOG_KEY } from '../js/errorlog.js';

function memStorage() {
  const m = new Map();
  return {
    getItem: (k) => (m.has(k) ? m.get(k) : null),
    setItem: (k, v) => m.set(k, String(v)),
    removeItem: (k) => m.delete(k),
  };
}

test('combineDeadline uses local time and defaults to 23:59', () => {
  const d = new Date(combineDeadline('2026-12-10', '08:30'));
  assert.equal(d.getFullYear(), 2026);
  assert.equal(d.getMonth(), 11);
  assert.equal(d.getDate(), 10);
  assert.equal(d.getHours(), 8);
  assert.equal(d.getMinutes(), 30);
  const def = new Date(combineDeadline('2026-12-10', ''));
  assert.equal(def.getHours(), 23);
  assert.equal(def.getMinutes(), 59);
  assert.equal(combineDeadline('', '10:00'), null);
});

test('toTimeInputValue hides exact midnight (legacy date-only tasks)', () => {
  assert.equal(toTimeInputValue(new Date(2026, 11, 10, 0, 0).getTime()), '');
  assert.equal(toTimeInputValue(new Date(2026, 11, 10, 14, 5).getTime()), '14:05');
  assert.equal(toTimeInputValue(null), '');
});

test('reminderFireAt subtracts the offset and ignores done/deleted/none', () => {
  const deadline = new Date(2026, 11, 10, 12, 0).getTime();
  assert.equal(reminderFireAt({ deadline, reminderMinutesBefore: 60 }), deadline - 3600000);
  assert.equal(reminderFireAt({ deadline, reminderMinutesBefore: 0 }), deadline);
  assert.equal(reminderFireAt({ deadline, reminderMinutesBefore: null }), null);
  assert.equal(reminderFireAt({ deadline, reminderMinutesBefore: 0, isDone: true }), null);
  assert.equal(reminderFireAt({ deadline, reminderMinutesBefore: 0, deletedAt: 1 }), null);
  assert.equal(reminderFireAt({ deadline: null, reminderMinutesBefore: 0 }), null);
});

test('dueReminders fires once per key, skips future and very old reminders', () => {
  const now = new Date(2026, 11, 10, 12, 0).getTime();
  const soon = { id: 'a', deadline: now + 30 * 60000, reminderMinutesBefore: 60, isDone: false };
  const future = { id: 'b', deadline: now + 5 * 3600000, reminderMinutesBefore: 60, isDone: false };
  const ancient = { id: 'c', deadline: now - 3 * DAY_MILLIS, reminderMinutesBefore: 0, isDone: false };
  const announced = new Set();
  assert.deepEqual(dueReminders([soon, future, ancient], now, announced).map((t) => t.id), ['a']);
  announced.add(reminderKey(soon));
  assert.deepEqual(dueReminders([soon], now, announced), []);
  // Changing the reminder setting re-arms it.
  assert.equal(dueReminders([{ ...soon, reminderMinutesBefore: 1440 }], now, announced).length, 1);
});

test('attachment size limit is 512 KB', () => {
  assert.equal(isAttachmentTooLarge(512 * 1024), false);
  assert.equal(isAttachmentTooLarge(512 * 1024 + 1), true);
});

test('error log keeps only the newest reports and can be cleared', () => {
  const s = memStorage();
  for (let i = 0; i < 8; i++) appendErrorReport(s, { at: String(i), kind: 'error', message: `m${i}` });
  const list = readErrorReports(s);
  assert.equal(list.length, MAX_ERROR_REPORTS);
  assert.equal(list[0].message, 'm7');
  assert.match(formatErrorReports(list), /m7/);
  clearErrorReports(s);
  assert.deepEqual(readErrorReports(s), []);
});

test('readErrorReports tolerates corrupt storage', () => {
  const s = memStorage();
  s.setItem(ERROR_LOG_KEY, '{not json');
  assert.deepEqual(readErrorReports(s), []);
});

test('installErrorLogger records errors and rejections and can be removed', () => {
  const listeners = {};
  const win = {
    addEventListener: (type, fn) => (listeners[type] = fn),
    removeEventListener: (type) => delete listeners[type],
  };
  const s = memStorage();
  const remove = installErrorLogger(win, s, '2.3.0', () => 'T');
  listeners.error({ message: 'boom', error: { stack: 'stack-1' } });
  listeners.unhandledrejection({ reason: new Error('nope') });
  const list = readErrorReports(s);
  assert.equal(list.length, 2);
  assert.equal(list[0].kind, 'unhandledrejection');
  assert.equal(list[1].message, 'boom');
  assert.equal(list[1].version, '2.3.0');
  remove();
  assert.deepEqual(Object.keys(listeners), []);
});
