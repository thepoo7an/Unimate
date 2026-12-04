// Pure helpers for task deadlines and reminders (no DOM, testable in Node).

export const DAY_MILLIS = 24 * 60 * 60 * 1000;
export const MAX_NOTE_ATTACHMENT_BYTES = 512 * 1024;

// Same options as Android (task_reminder_*): null = none, 0 = at deadline time.
export const REMINDER_OPTIONS = [
  { value: null, labelKey: 'taskReminderNone' },
  { value: 0, labelKey: 'taskReminderAtTime' },
  { value: 15, labelKey: 'taskReminder15m' },
  { value: 60, labelKey: 'taskReminder1h' },
  { value: 1440, labelKey: 'taskReminder1d' },
];

const DEFAULT_DEADLINE_TIME = '23:59';

/** Combine a yyyy-mm-dd date and an optional HH:mm time into epoch millis (local time). */
export function combineDeadline(dateIso, timeHm) {
  if (!dateIso) return null;
  const [y, m, d] = dateIso.split('-').map(Number);
  if (![y, m, d].every(Number.isFinite)) return null;
  const [hh, mm] = (timeHm || DEFAULT_DEADLINE_TIME).split(':').map(Number);
  const hour = Number.isFinite(hh) ? hh : 23;
  const minute = Number.isFinite(mm) ? mm : 59;
  return new Date(y, m - 1, d, hour, minute, 0, 0).getTime();
}

/** HH:mm of a deadline, or '' when it is exactly local midnight (date-only legacy tasks). */
export function toTimeInputValue(epochMillis) {
  if (epochMillis == null) return '';
  const d = new Date(epochMillis);
  if (d.getHours() === 0 && d.getMinutes() === 0) return '';
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

/** Epoch millis at which a reminder should fire, or null if the task has no active reminder. */
export function reminderFireAt(task) {
  if (!task || task.deletedAt != null || task.isDone) return null;
  if (task.deadline == null || task.reminderMinutesBefore == null) return null;
  return task.deadline - task.reminderMinutesBefore * 60 * 1000;
}

/** Stable key so each reminder fires at most once per deadline/setting combination. */
export function reminderKey(task) {
  return `${task.id}|${task.deadline}|${task.reminderMinutesBefore}`;
}

/**
 * Tasks whose reminder is due now and not yet announced.
 * Ignores reminders for deadlines more than one day in the past (avoids a flood on first open).
 */
export function dueReminders(tasks, nowMillis, announcedKeys) {
  return (tasks || []).filter((task) => {
    const fireAt = reminderFireAt(task);
    if (fireAt == null) return false;
    if (fireAt > nowMillis) return false;
    if (task.deadline < nowMillis - DAY_MILLIS) return false;
    return !announcedKeys.has(reminderKey(task));
  });
}

export function isAttachmentTooLarge(byteLength) {
  return byteLength > MAX_NOTE_ATTACHMENT_BYTES;
}
