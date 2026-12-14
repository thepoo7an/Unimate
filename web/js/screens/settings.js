import { clearErrorReports, formatErrorReports, readErrorReports } from '../errorlog.js';
import { formatDate, normalizeDigits, toIsoDateInputValue } from '../jalali.js';
import { cal, esc, fmtNum, iconBadge, lang, t } from '../core/format.js';
import { openModal, render } from '../core/shell.js';
import { attachments, store, ui } from '../core/state.js';
import { reminderPermissionSupported, reminderStatusText } from '../features/task-reminders.js';
import { buildIcs } from '../planning.js';

export function renderSettings(root) {
  const s = t();
  const l = lang();
  const c = cal();
  const prefs = store.state.preferences;
  const r = prefs.gradingRules;
  const lastBackupText = store.state.lastBackupExportAt
    ? `${s.settingsLastBackup} ${formatDate(store.state.lastBackupExportAt, l, c)}`
    : `${s.settingsLastBackup} ${s.settingsLastBackupNever}`;

  root.innerHTML = `
    <div class="stack">
      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('🎨', 'var(--primary)')}
          <h3 class="primary-text">${esc(s.settingsAppearance)}</h3>
        </div>
        <p class="small strong">${esc(s.settingsLanguage)}</p>
        <div class="chip-row">
          <button class="chip ${prefs.language === 'PERSIAN' ? 'selected' : ''}" data-lang="PERSIAN">فارسی (راست‌به‌چپ)</button>
          <button class="chip ${prefs.language === 'ENGLISH' ? 'selected' : ''}" data-lang="ENGLISH">English (LTR)</button>
        </div>
        <p class="small strong">${esc(s.settingsCalendar)}</p>
        <div class="chip-row">
          <button class="chip ${prefs.calendarType === 'JALALI' ? 'selected' : ''}" data-cal="JALALI">جلالی (شمسی)</button>
          <button class="chip ${prefs.calendarType === 'GREGORIAN' ? 'selected' : ''}" data-cal="GREGORIAN">Gregorian</button>
        </div>
        <p class="small strong">${esc(s.settingsTheme)}</p>
        <div class="chip-row">
          <button class="chip ${prefs.themeMode === 'SYSTEM' ? 'selected' : ''}" data-thm="SYSTEM">${esc(s.themeSystem)}</button>
          <button class="chip ${prefs.themeMode === 'DARK' ? 'selected' : ''}" data-thm="DARK">${esc(s.themeDark)}</button>
          <button class="chip ${prefs.themeMode === 'LIGHT' ? 'selected' : ''}" data-thm="LIGHT">${esc(s.themeLight)}</button>
        </div>
      </section>

      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('🎓', 'var(--secondary)')}
          <h3>${esc(s.settingsRules)}</h3>
        </div>
        <div class="grid-2">
          <label class="field">
            <span>${esc(s.settingsRulePassing)}</span>
            <input type="number" step="0.25" id="r-passing" value="${r.passingGrade}" />
          </label>
          <label class="field">
            <span>${esc(s.settingsRuleMax)}</span>
            <input type="number" step="0.5" id="r-max" value="${r.maxGrade}" />
          </label>
        </div>
        <label class="field">
          <span>${esc(s.settingsRuleProbation)}</span>
          <input type="number" step="0.25" id="r-prob" value="${r.probationThreshold}" />
        </label>
        <div class="grid-2">
          <label class="field">
            <span>${esc(s.settingsRuleMaxAbsences)}</span>
            <input type="number" id="r-abs" value="${r.maxAbsences}" />
          </label>
          <label class="field">
            <span>${esc(s.settingsRuleSessions)}</span>
            <input type="number" id="r-sess" value="${r.totalSessionsPerCourse}" />
          </label>
        </div>
        <label class="field">
          <span>${esc(s.settingsRuleRepeated)}</span>
          <select id="r-policy">
            <option value="LATEST" ${r.repeatedCoursePolicy === 'LATEST' ? 'selected' : ''}>${esc(s.settingsRepeatedLatest)}</option>
            <option value="BEST" ${r.repeatedCoursePolicy === 'BEST' ? 'selected' : ''}>${esc(s.settingsRepeatedBest)}</option>
          </select>
        </label>
        ${ui.settingsFeedback ? `<p class="${ui.settingsFeedback.error ? 'error-text' : 'primary-text'} small">${esc(ui.settingsFeedback.text)}</p>` : ''}
        <div class="row-wrap">
          <button class="btn btn-primary" id="r-save">${esc(s.actionSave)}</button>
          <button class="btn btn-ghost" id="r-reset">${esc(s.actionResetDefaults)}</button>
        </div>
      </section>

      <section class="card stack-sm" id="reminders-section">
        <div class="section-header">
          ${iconBadge('⏰', 'var(--tertiary)')}
          <h3>${esc(s.reminderSettingsTitle)}</h3>
        </div>
        <p class="muted small">${esc(reminderStatusText(s))}</p>
        ${reminderPermissionSupported() && Notification.permission === 'default' ? `<div class="row-wrap"><button class="btn btn-primary" id="r-enable-notif">${esc(s.reminderEnableButton)}</button></div>` : ''}
      </section>

      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('🛠️', 'var(--error)')}
          <h3>${esc(s.errorReportTitle)}</h3>
        </div>
        <p class="muted small">${esc(s.errorReportDesc)}</p>
        <p class="small strong">${esc(s.errorReportCount)}: ${esc(fmtNum(readErrorReports(localStorage).length))}</p>
        <div class="row-wrap">
          <button class="btn btn-tonal" id="err-share" ${readErrorReports(localStorage).length ? '' : 'disabled'}>${esc(s.errorReportShare)}</button>
          <button class="btn btn-danger-ghost" id="err-clear" ${readErrorReports(localStorage).length ? '' : 'disabled'}>${esc(s.errorReportClear)}</button>
        </div>
      </section>

      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('📅', 'var(--secondary)')}
          <h3>${esc(s.icsTitle)}</h3>
        </div>
        <p class="muted small">${esc(s.icsDesc)}</p>
        ${ui.icsFeedback ? `<p class="primary-text small">${esc(ui.icsFeedback)}</p>` : ''}
        <div class="row-wrap">
          <button class="btn btn-primary" id="ics-export">${esc(s.icsButton)}</button>
        </div>
      </section>

      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('💾', 'var(--tertiary)')}
          <h3>${esc(s.settingsBackup)}</h3>
        </div>
        <p class="muted small">${esc(s.settingsBackupDesc)}</p>
        <p class="primary-text small strong">${esc(lastBackupText)}</p>
        ${ui.backupFeedback ? `<p class="${ui.backupFeedback.error ? 'error-text' : 'primary-text'} small">${esc(ui.backupFeedback.text)}</p>` : ''}
        <div class="row-wrap">
          <button class="btn btn-primary" id="b-export">${esc(s.settingsExportJson)}</button>
          <label class="btn btn-tonal">
            <span>${esc(s.settingsImportJson)}</span>
            <input type="file" id="b-import-file" accept=".json,application/json" class="sr-only" />
          </label>
        </div>
        <div class="card-between" style="padding-top:8px;border-top:1px solid var(--outline)">
          <span class="badge badge-neutral">${esc(s.settingsWebVersion)}: ${esc(window.UNIMATE_WEB_VERSION || '?')}</span>
          <button class="btn btn-ghost" id="b-force-update">${esc(s.settingsWebForceUpdate)}</button>
        </div>
      </section>
    </div>
  `;

  document.getElementById('r-enable-notif')?.addEventListener('click', async () => {
    if (!reminderPermissionSupported()) return;
    await Notification.requestPermission();
    render();
  });
  document.getElementById('err-share')?.addEventListener('click', shareErrorReports);
  document.getElementById('err-clear')?.addEventListener('click', () => {
    clearErrorReports(localStorage);
    render();
  });

  root.querySelectorAll('[data-lang]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.setLanguage(btn.getAttribute('data-lang'));
      ui.settingsFeedback = null;
      ui.backupFeedback = null;
      render();
    });
  });
  root.querySelectorAll('[data-cal]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.setCalendarType(btn.getAttribute('data-cal'));
      render();
    });
  });
  root.querySelectorAll('[data-thm]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.setThemeMode(btn.getAttribute('data-thm'));
      render();
    });
  });

  document.getElementById('r-save').addEventListener('click', () => {
    const candidate = {
      passingGrade: Number.parseFloat(normalizeDigits(document.getElementById('r-passing').value)),
      maxGrade: Number.parseFloat(normalizeDigits(document.getElementById('r-max').value)),
      probationThreshold: Number.parseFloat(normalizeDigits(document.getElementById('r-prob').value)),
      maxAbsences: Number.parseInt(normalizeDigits(document.getElementById('r-abs').value), 10),
      totalSessionsPerCourse: Number.parseInt(normalizeDigits(document.getElementById('r-sess').value), 10),
      repeatedCoursePolicy: document.getElementById('r-policy').value,
    };
    const res = store.updateGradingRules(candidate);
    ui.settingsFeedback = res.ok
      ? { error: false, text: s.settingsRulesSaved }
      : { error: true, text: s.settingsRulesError };
    render();
  });

  document.getElementById('r-reset').addEventListener('click', () => {
    store.resetGradingRules();
    ui.settingsFeedback = { error: false, text: s.settingsRulesReset };
    render();
  });

  document.getElementById('ics-export').addEventListener('click', () => {
    const ics = buildIcs({
      sessions: store.getActiveSessions(),
      courses: store.getActiveCourses(),
      assessments: store.getActiveAssessments(),
      tasks: store.getActiveTasks(),
      nowMs: Date.now(),
    });
    const blob = new Blob([ics], { type: 'text/calendar;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `unimate-calendar-${toIsoDateInputValue(Date.now())}.ics`;
    a.click();
    URL.revokeObjectURL(url);
    ui.icsFeedback = s.icsDone;
    render();
  });

  document.getElementById('b-export').addEventListener('click', async () => {
    const inlineNotes = await attachments.inline(store.state.studyNotes || []);
    const { json } = store.exportBackupJson(inlineNotes);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `unimate-backup-${toIsoDateInputValue(Date.now())}.json`;
    a.click();
    URL.revokeObjectURL(url);
    ui.backupFeedback = { error: false, text: s.settingsExportSuccess };
    render();
  });

  document.getElementById('b-import-file').addEventListener('change', async (ev) => {
    const file = ev.target.files?.[0];
    if (!file) return;
    const raw = await file.text();
    const inspection = store.inspectBackupJson(raw);
    if (!inspection.valid) {
      ui.backupFeedback = { error: true, text: s.settingsBackupError };
      render();
      return;
    }
    const sm = inspection.summary;
    openModal(`
      <h3>${esc(s.settingsConfirmRestoreTitle)}</h3>
      <p class="muted small">v${esc(fmtNum(sm.schemaVersion))} • ${esc(fmtNum(sm.semesterCount))} ${esc(s.coursesManageSemesters)} • ${esc(fmtNum(sm.courseCount))} ${esc(s.navCourses)} • ${esc(fmtNum(sm.taskCount))} ${esc(s.tabTasks)} • ${esc(fmtNum(sm.noteCount))} ${esc(s.tabNotes)}</p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-confirm">${esc(s.settingsConfirmRestoreAction)}</button>
      </div>
    `, (box, close) => {
      box.querySelector('#m-cancel').addEventListener('click', close);
      box.querySelector('#m-confirm').addEventListener('click', async () => {
        store.restoreFromSnapshot(inspection.snapshot);
        store.state.studyNotes = await attachments.externalize(store.state.studyNotes || []);
        store.save();
        ui.whatIfGrades = {};
        ui.backupFeedback = { error: false, text: s.settingsRestoreSuccess };
        close();
        render();
      });
    });
  });

  document.getElementById('b-force-update').addEventListener('click', async () => {
    try {
      if ('caches' in window) {
        const keys = await caches.keys();
        await Promise.all(keys.map((k) => caches.delete(k)));
      }
      if ('serviceWorker' in navigator) {
        const regs = await navigator.serviceWorker.getRegistrations();
        await Promise.all(regs.map((r) => r.unregister()));
      }
    } catch {
      // Ignore cache API errors on restricted origins
    }
    const url = new URL(window.location.href);
    url.searchParams.set('v', String(Date.now()));
    window.location.replace(url.toString());
  });
}

export async function shareErrorReports() {
  const s = t();
  const reports = readErrorReports(localStorage);
  if (!reports.length) return;
  const text = formatErrorReports(reports);
  if (navigator.share) {
    try {
      await navigator.share({ title: s.errorReportShareSubject, text });
      return;
    } catch {
      // cancelled or unsupported: fall back to download
    }
  }
  const url = URL.createObjectURL(new Blob([text], { type: 'text/plain;charset=utf-8' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = 'unimate-error-report.txt';
  a.click();
  URL.revokeObjectURL(url);
}
