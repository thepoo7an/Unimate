import { formatDate } from '../jalali.js';
import { dueReminders, reminderKey } from '../reminders.js';
import { cal, lang, t } from '../core/format.js';
import { store } from '../core/state.js';

// ---------- Task reminders ----------
export const ANNOUNCED_KEY = 'unimate_web_announced_reminders';

export function reminderPermissionSupported() {
  return typeof window.Notification !== 'undefined';
}

export function reminderStatusText(s) {
  if (!reminderPermissionSupported()) return s.reminderUnsupportedText;
  if (Notification.permission === 'granted') return s.reminderEnabledText;
  if (Notification.permission === 'denied') return s.reminderDeniedText;
  return s.reminderNotSetText;
}

export function loadAnnouncedReminders() {
  try {
    return new Set(JSON.parse(localStorage.getItem(ANNOUNCED_KEY) || '[]'));
  } catch {
    return new Set();
  }
}

export function saveAnnouncedReminders(set) {
  localStorage.setItem(ANNOUNCED_KEY, JSON.stringify([...set].slice(-500)));
}

export async function deliverReminder(task) {
  const s = t();
  const body = `${task.title} — ${formatDate(task.deadline, lang(), cal())}`;
  if (reminderPermissionSupported() && Notification.permission === 'granted' && 'serviceWorker' in navigator) {
    try {
      const reg = await navigator.serviceWorker.getRegistration();
      if (reg) {
        await reg.showNotification(s.reminderNotifTitle, { body, tag: reminderKey(task), icon: './icons/icon-192.png' });
        return true;
      }
    } catch {
      // fall through to the in-app toast
    }
  }
  if (!document.hidden) {
    showToast(`${s.reminderInAppText}: ${body}`);
    return true;
  }
  return false; // hidden tab without permission: retry once the app is visible
}

export async function checkReminders() {
  const announced = loadAnnouncedReminders();
  const due = dueReminders(store.getActiveTasks(), Date.now(), announced);
  if (!due.length) return;
  let changed = false;
  for (const task of due) {
    if (await deliverReminder(task)) {
      announced.add(reminderKey(task));
      changed = true;
    }
  }
  if (changed) saveAnnouncedReminders(announced);
}

export function showToast(text) {
  const toast = document.getElementById('toast');
  toast.textContent = text;
  toast.classList.remove('hidden');
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => toast.classList.add('hidden'), 8000);
}

export function startReminderLoop() {
  checkReminders();
  setInterval(checkReminders, 30000);
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) checkReminders();
  });
}
