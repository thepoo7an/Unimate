import { createAttachmentStore, createIndexedDbBackend } from '../attachments.js';
import { installErrorLogger } from '../errorlog.js';
import { saturdayFirstDayIndex } from '../jalali.js';
import { UniMateStore } from '../store.js';

export const ui = {
  currentRoute: 'dashboard',
  selectedDay: saturdayFirstDayIndex(),
  selectedParity: 'EVERY',
  courseFilter: 'ALL',
  calendarTab: 'EXAMS',
  examFilter: 'ALL',
  taskFilter: 'PENDING',
  whatIfGrades: {},
  targetGpaInput: '',
  noteSearchQuery: '',
  selectedViewSemesterId: null,
  settingsFeedback: null,
  backupFeedback: null,
  icsFeedback: null,
  deferredInstallPrompt: null,
};

export const store = new UniMateStore();

installErrorLogger(window, localStorage, window.UNIMATE_WEB_VERSION || 'unknown');

export const attachments = createAttachmentStore(createIndexedDbBackend());

/** One-time move of attachment file data from localStorage state into IndexedDB. */
export async function migrateInlineAttachments() {
  const notes = store.state.studyNotes || [];
  if (!notes.some((n) => n.attachment && n.attachment.dataUrl)) return;
  store.state.studyNotes = await attachments.externalize(notes);
  store.save();
}
