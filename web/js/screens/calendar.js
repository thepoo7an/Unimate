import { formatDate, formatTimeOfDay, fromIsoDateInputValue, normalizeDigits, startOfDayMillis, toIsoDateInputValue } from '../jalali.js';
import { REMINDER_OPTIONS, combineDeadline, isAttachmentTooLarge, toTimeInputValue } from '../reminders.js';
import { cal, courseAccent, esc, fmtNum, fmtTimeInput, lang, parseTimeInput, t, tpl } from '../core/format.js';
import { buildStudyPlan, daysUntil } from '../planning.js';
import { renderFocusTab } from './focus.js';
import { openModal, render } from '../core/shell.js';
import { attachments, store, ui } from '../core/state.js';

export function renderCalendar(root) {
  const s = t();
  root.innerHTML = `
    <div class="stack">
      <div class="chip-row">
        <button class="chip ${ui.calendarTab === 'EXAMS' ? 'selected' : ''}" data-cal-tab="EXAMS">${esc(s.tabExams)}</button>
        <button class="chip ${ui.calendarTab === 'TASKS' ? 'selected' : ''}" data-cal-tab="TASKS">${esc(s.tabTasks)}</button>
        <button class="chip ${ui.calendarTab === 'NOTES' ? 'selected' : ''}" data-cal-tab="NOTES">${esc(s.tabNotes)}</button>
        <button class="chip ${ui.calendarTab === 'FOCUS' ? 'selected' : ''}" data-cal-tab="FOCUS">${esc(s.tabFocus)}</button>
      </div>
      <div id="calendar-tab-body"></div>
    </div>
  `;
  root.querySelectorAll('[data-cal-tab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.calendarTab = btn.getAttribute('data-cal-tab');
      render();
    });
  });

  const body = document.getElementById('calendar-tab-body');
  if (ui.calendarTab === 'EXAMS') renderExamsTab(body);
  else if (ui.calendarTab === 'TASKS') renderTasksTab(body);
  else if (ui.calendarTab === 'FOCUS') renderFocusTab(body);
  else renderNotesTab(body);
}

function renderCountdownAndPlan(s, l, c, allExams, courseMap, nowMs) {
  const upcoming = allExams
    .filter((e) => e.score == null && daysUntil(e.date, nowMs) >= 0)
    .sort((a, b) => a.date - b.date || a.startTime - b.startTime);
  if (upcoming.length === 0) return '';
  const plan = buildStudyPlan({
    exams: upcoming.map((e) => ({ id: e.id, courseId: e.courseId, date: e.date, title: e.title })),
    nowMs,
  });
  const countdownRows = upcoming.slice(0, 5).map((e) => {
    const d = daysUntil(e.date, nowMs);
    const label = d === 0 ? s.countdownToday : tpl(s.countdownDays, { n: fmtNum(d) });
    return `<div class="subcard card-between"><span>${esc(courseMap.get(e.courseId)?.name || '')} — ${esc(e.title)}</span><strong>${esc(label)}</strong></div>`;
  }).join('');
  const planRows = plan.map((day) => `
    <div class="subcard card-between">
      <span>${esc(formatDate(day.dateMs, l, c))}</span>
      <span class="small">${day.items.length === 0 ? esc(s.planNoItems) : day.items.map((i) => `${esc(courseMap.get(i.courseId)?.name || '')} ${esc(fmtNum(i.minutes))} ${esc(s.focusMinutes)}`).join(' • ')}</span>
    </div>`).join('');
  return `
    <section class="card stack-sm">
      <div class="section-header"><h3>${esc(s.countdownTitle)}</h3></div>
      ${countdownRows}
      <div class="section-header"><h3>${esc(s.planTitle)}</h3></div>
      <p class="muted small">${esc(s.planDesc)}</p>
      ${planRows}
    </section>`;
}

export function renderExamsTab(container) {
  const s = t();
  const l = lang();
  const c = cal();
  const courses = store.getActiveCourses();
  const courseMap = new Map(courses.map((x) => [x.id, x]));
  const nowDay = startOfDayMillis(Date.now());
  const allExams = store.getActiveAssessments().filter((e) => courseMap.has(e.courseId));

  const visible = allExams.filter((e) => {
    if (ui.examFilter === 'UPCOMING') return e.date >= nowDay;
    if (ui.examFilter === 'GRADED') return e.score != null;
    return true;
  }).sort((a, b) => a.date - b.date || a.startTime - b.startTime);

  container.innerHTML = `
    <div class="stack-sm">
      ${renderCountdownAndPlan(s, l, c, allExams, courseMap, nowDay)}
      <div class="card-between">
        <div class="chip-row">
          <button class="chip ${ui.examFilter === 'ALL' ? 'selected' : ''}" data-ef="ALL">${esc(s.examFilterAll)}</button>
          <button class="chip ${ui.examFilter === 'UPCOMING' ? 'selected' : ''}" data-ef="UPCOMING">${esc(s.examFilterUpcoming)}</button>
          <button class="chip ${ui.examFilter === 'GRADED' ? 'selected' : ''}" data-ef="GRADED">${esc(s.examFilterGraded)}</button>
        </div>
        ${courses.length > 0 ? `<button class="btn btn-primary" id="cal-add-exam">+ ${esc(s.addExam)}</button>` : ''}
      </div>

      ${visible.length === 0 ? `
        <div class="card center-empty"><p class="muted">${esc(s.examsEmpty)}</p></div>
      ` : visible.map((e) => `
        <div class="card accent-stripe card-between" style="border-inline-start-color:${courseAccent(e.courseId)}">
          <div>
            <div class="row-wrap">
              <span class="badge badge-primary">${esc(s.examTypes[e.type] || e.type)}</span>
              <strong>${esc(fmtNum(`${courseMap.get(e.courseId).name} — ${e.title}`))}</strong>
            </div>
            <p class="muted small">${esc(formatDate(e.date, l, c))} • ${esc(formatTimeOfDay(e.startTime, l))}${e.location ? ` • ${esc(fmtNum(e.location))}` : ''}${e.seatNumber ? ` • ${esc(s.dashboardSeatPrefix)}: ${esc(fmtNum(e.seatNumber))}` : ''}</p>
            ${e.score != null ? `<p class="primary-text small strong">${esc(fmtNum(e.score))} / ${esc(fmtNum(e.maxScore))}</p>` : ''}
          </div>
          <div class="row-wrap">
            <button class="btn btn-ghost" data-edit-exam="${esc(e.id)}">${esc(s.actionEdit)}</button>
            <button class="btn btn-danger-ghost" data-del-exam="${esc(e.id)}">${esc(s.actionDelete)}</button>
          </div>
        </div>
      `).join('')}
    </div>
  `;

  container.querySelectorAll('[data-ef]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.examFilter = btn.getAttribute('data-ef');
      render();
    });
  });
  document.getElementById('cal-add-exam')?.addEventListener('click', () => openExamModal(null, courses));
  container.querySelectorAll('[data-edit-exam]').forEach((btn) => {
    btn.addEventListener('click', () => openExamModal(allExams.find((x) => x.id === btn.getAttribute('data-edit-exam')), courses));
  });
  container.querySelectorAll('[data-del-exam]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.deleteAssessment(btn.getAttribute('data-del-exam'));
      render();
    });
  });
}

export function openExamModal(existing, courses) {
  const s = t();
  const dateIso = toIsoDateInputValue(existing?.date ?? Date.now());
  openModal(`
    <h3>${esc(existing ? s.editExam : s.addExam)}</h3>
    <div class="stack-sm">
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.timetableCourseLabel)}</span>
          <select id="m-ex-course">
            ${courses.map((c) => `<option value="${esc(c.id)}" ${c.id === existing?.courseId ? 'selected' : ''}>${esc(fmtNum(c.name))}</option>`).join('')}
          </select>
        </label>
        <label class="field">
          <span>${esc(s.courseTypeLabel)}</span>
          <select id="m-ex-type">
            ${Object.entries(s.examTypes).map(([k, lbl]) => `<option value="${k}" ${(existing?.type || 'FINAL') === k ? 'selected' : ''}>${esc(lbl)}</option>`).join('')}
          </select>
        </label>
      </div>
      <label class="field">
        <span>${esc(s.examTitleLabel)}</span>
        <input type="text" id="m-ex-title" value="${esc(existing?.title || '')}" />
      </label>
      <label class="field">
        <span>${esc(s.examWeightLabel)}</span>
        <input type="number" id="m-ex-weight" min="0" max="100" step="1" value="${esc(existing?.weight ?? 0)}" />
        <span class="muted small">${esc(s.examWeightHint)}</span>
      </label>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.examDateLabel)}</span>
          <input type="date" id="m-ex-date" value="${esc(dateIso)}" />
        </label>
        <label class="field">
          <span>${esc(s.examTimeLabel)}</span>
          <input type="time" id="m-ex-time" value="${esc(fmtTimeInput(existing?.startTime ?? 540))}" />
        </label>
      </div>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.examLocationLabel)}</span>
          <input type="text" id="m-ex-loc" value="${esc(existing?.location || '')}" />
        </label>
        <label class="field">
          <span>${esc(s.examSeatLabel)}</span>
          <input type="text" id="m-ex-seat" value="${esc(existing?.seatNumber || '')}" />
        </label>
      </div>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.examScoreLabel)}</span>
          <input type="number" step="0.25" id="m-ex-score" value="${existing?.score ?? ''}" />
        </label>
        <label class="field">
          <span>${esc(s.examMaxScoreLabel)}</span>
          <input type="number" step="0.5" id="m-ex-max" value="${existing?.maxScore ?? 20}" />
        </label>
      </div>
      <p id="m-ex-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    box.querySelector('#m-save').addEventListener('click', () => {
      const title = box.querySelector('#m-ex-title').value.trim();
      const date = fromIsoDateInputValue(box.querySelector('#m-ex-date').value);
      const startTime = parseTimeInput(box.querySelector('#m-ex-time').value);
      const maxScore = Number.parseFloat(normalizeDigits(box.querySelector('#m-ex-max').value));
      const scoreRaw = normalizeDigits(box.querySelector('#m-ex-score').value.trim());
      const score = scoreRaw === '' ? null : Number.parseFloat(scoreRaw);
      const weightRaw = normalizeDigits(box.querySelector('#m-ex-weight').value.trim());
      const weight = weightRaw === '' ? 0 : Number.parseFloat(weightRaw);
      const errEl = box.querySelector('#m-ex-err');

      if (!title || date == null || startTime == null || !Number.isFinite(maxScore) || maxScore <= 0 || (score != null && (score < 0 || score > maxScore)) || !Number.isFinite(weight) || weight < 0 || weight > 100) {
        errEl.textContent = s.settingsRulesError;
        errEl.classList.remove('hidden');
        return;
      }

      store.upsertAssessment({
        id: existing?.id || null,
        courseId: box.querySelector('#m-ex-course').value,
        type: box.querySelector('#m-ex-type').value,
        title,
        date,
        startTime,
        location: box.querySelector('#m-ex-loc').value.trim(),
        seatNumber: box.querySelector('#m-ex-seat').value.trim(),
        score,
        maxScore,
        weight,
      });
      close();
      render();
    });
  });
}

export function renderTasksTab(container) {
  const s = t();
  const l = lang();
  const c = cal();
  const courses = store.getActiveCourses();
  const courseMap = new Map(courses.map((x) => [x.id, x]));
  const allTasks = store.getActiveTasks();

  const visible = allTasks.filter((tk) => {
    if (ui.taskFilter === 'PENDING') return !tk.isDone;
    if (ui.taskFilter === 'DONE') return tk.isDone;
    return true;
  }).sort((a, b) => (a.deadline ?? Number.MAX_SAFE_INTEGER) - (b.deadline ?? Number.MAX_SAFE_INTEGER));

  container.innerHTML = `
    <div class="stack-sm">
      <div class="card-between">
        <div class="chip-row">
          <button class="chip ${ui.taskFilter === 'ALL' ? 'selected' : ''}" data-tf="ALL">${esc(s.taskFilterAll)}</button>
          <button class="chip ${ui.taskFilter === 'PENDING' ? 'selected' : ''}" data-tf="PENDING">${esc(s.taskFilterPending)}</button>
          <button class="chip ${ui.taskFilter === 'DONE' ? 'selected' : ''}" data-tf="DONE">${esc(s.taskFilterDone)}</button>
        </div>
        <button class="btn btn-primary" id="cal-add-task">+ ${esc(s.addTask)}</button>
      </div>

      ${visible.length === 0 ? `
        <div class="card center-empty"><p class="muted">${esc(s.tasksEmpty)}</p></div>
      ` : visible.map((tk) => {
        const course = tk.courseId ? courseMap.get(tk.courseId) : null;
        const accent = tk.isDone ? 'var(--tertiary)' : tk.courseId ? courseAccent(tk.courseId) : 'var(--primary)';
        return `
          <div class="card accent-stripe card-between" style="border-inline-start-color:${accent}">
            <label class="checkbox-row flex-1">
              <input type="checkbox" data-toggle-task="${esc(tk.id)}" ${tk.isDone ? 'checked' : ''} />
              <div>
                <strong class="${tk.isDone ? 'strike muted' : ''}">${esc(fmtNum(tk.title))}</strong>
                <p class="muted small">${course ? `${esc(fmtNum(course.name))} • ` : ''}${tk.deadline ? esc(formatDate(tk.deadline, l, c)) : ''}${tk.reminderMinutesBefore != null && !tk.isDone ? ` • <span class="badge badge-neutral">${esc(s.taskReminderBadge)}</span>` : ''}</p>
                ${tk.notes ? `<p class="muted small pre-wrap">${esc(tk.notes)}</p>` : ''}
              </div>
            </label>
            <div class="row-wrap">
              <button class="btn btn-ghost" data-edit-task="${esc(tk.id)}">${esc(s.actionEdit)}</button>
              <button class="btn btn-danger-ghost" data-del-task="${esc(tk.id)}">${esc(s.actionDelete)}</button>
            </div>
          </div>
        `;
      }).join('')}
    </div>
  `;

  container.querySelectorAll('[data-tf]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.taskFilter = btn.getAttribute('data-tf');
      render();
    });
  });
  document.getElementById('cal-add-task').addEventListener('click', () => openTaskModal(null, courses));
  container.querySelectorAll('[data-toggle-task]').forEach((cb) => {
    cb.addEventListener('change', () => {
      store.toggleTaskDone(cb.getAttribute('data-toggle-task'));
      render();
    });
  });
  container.querySelectorAll('[data-edit-task]').forEach((btn) => {
    btn.addEventListener('click', () => openTaskModal(allTasks.find((x) => x.id === btn.getAttribute('data-edit-task')), courses));
  });
  container.querySelectorAll('[data-del-task]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.deleteTask(btn.getAttribute('data-del-task'));
      render();
    });
  });
}

export function openTaskModal(existing, courses) {
  const s = t();
  const dateIso = existing?.deadline ? toIsoDateInputValue(existing.deadline) : '';
  openModal(`
    <h3>${esc(existing ? s.editTask : s.addTask)}</h3>
    <div class="stack-sm">
      <label class="field">
        <span>${esc(s.taskTitleLabel)}</span>
        <input type="text" id="m-tk-title" value="${esc(existing?.title || '')}" />
      </label>
      <label class="field">
        <span>${esc(s.taskCourseLabel)}</span>
        <select id="m-tk-course">
          <option value="">${esc(s.taskCourseGeneral)}</option>
          ${courses.map((c) => `<option value="${esc(c.id)}" ${c.id === existing?.courseId ? 'selected' : ''}>${esc(fmtNum(c.name))}</option>`).join('')}
        </select>
      </label>
      <label class="field">
        <span>${esc(s.taskDeadlineDateLabel)}</span>
        <input type="date" id="m-tk-date" value="${esc(dateIso)}" />
      </label>
      <label class="field">
        <span>${esc(s.taskTimeLabel)}</span>
        <input type="time" id="m-tk-time" value="${esc(toTimeInputValue(existing?.deadline))}" />
      </label>
      <label class="field">
        <span>${esc(s.taskReminderLabel)}</span>
        <select id="m-tk-reminder">
          ${REMINDER_OPTIONS.map((o) => `<option value="${o.value ?? ''}" ${(existing?.reminderMinutesBefore ?? null) === o.value ? 'selected' : ''}>${esc(s[o.labelKey])}</option>`).join('')}
        </select>
      </label>
      <label class="field">
        <span>${esc(s.taskNotesLabel)}</span>
        <textarea id="m-tk-notes" rows="3">${esc(existing?.notes || '')}</textarea>
      </label>
      <p id="m-tk-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    box.querySelector('#m-save').addEventListener('click', () => {
      const title = box.querySelector('#m-tk-title').value.trim();
      const errEl = box.querySelector('#m-tk-err');
      if (!title) {
        errEl.textContent = s.taskTitleLabel;
        errEl.classList.remove('hidden');
        return;
      }
      const dateStr = box.querySelector('#m-tk-date').value;
      const deadline = dateStr ? combineDeadline(dateStr, box.querySelector('#m-tk-time').value) : null;
      const reminderRaw = box.querySelector('#m-tk-reminder').value;
      const reminderMinutesBefore = reminderRaw === '' ? null : Number(reminderRaw);
      if (reminderMinutesBefore != null && deadline == null) {
        errEl.textContent = s.taskReminderNeedsDeadline;
        errEl.classList.remove('hidden');
        return;
      }
      store.upsertTask({
        id: existing?.id || null,
        courseId: box.querySelector('#m-tk-course').value || null,
        title,
        notes: box.querySelector('#m-tk-notes').value.trim(),
        deadline,
        isDone: existing?.isDone || false,
        reminderMinutesBefore,
      });
      close();
      render();
    });
  });
}

export function renderNotesTab(container) {
  const s = t();
  const courses = store.getActiveCourses();
  const courseMap = new Map(courses.map((x) => [x.id, x]));
  const notes = store.getActiveNotes().sort((a, b) => b.updatedAt - a.updatedAt);

  container.innerHTML = `
    <div class="stack-sm">
      <div class="card-between">
        <span class="badge badge-neutral" id="notes-count-badge">${esc(fmtNum(notes.length))}</span>
        <button class="btn btn-primary" id="cal-add-note">+ ${esc(s.addNote)}</button>
      </div>
      ${notes.length > 0 ? `
        <input type="search" id="notes-search-input" class="search-box" value="${esc(ui.noteSearchQuery)}" placeholder="${esc(s.notesSearchPlaceholder)}" aria-label="${esc(s.notesSearchPlaceholder)}" />
      ` : ''}
      <div id="notes-list-container" class="stack-sm"></div>
    </div>
  `;

  const paintNotes = () => {
    const q = ui.noteSearchQuery.trim().toLowerCase();
    const filteredNotes = !q
      ? notes
      : notes.filter((n) => {
          const courseName = n.courseId && courseMap.has(n.courseId) ? courseMap.get(n.courseId).name : '';
          return (
            n.title.toLowerCase().includes(q) ||
            (n.content || '').toLowerCase().includes(q) ||
            courseName.toLowerCase().includes(q)
          );
        });
    const listBox = document.getElementById('notes-list-container');
    const countBadge = document.getElementById('notes-count-badge');
    if (countBadge) countBadge.textContent = fmtNum(filteredNotes.length);

    if (notes.length === 0) {
      listBox.innerHTML = `<div class="card center-empty"><p class="muted">${esc(s.notesEmpty)}</p></div>`;
    } else if (filteredNotes.length === 0) {
      listBox.innerHTML = `<div class="card center-empty"><p class="muted">${esc(s.notesSearchEmpty)}</p></div>`;
    } else {
      listBox.innerHTML = filteredNotes.map((n) => {
        const accent = n.courseId ? courseAccent(n.courseId) : 'var(--secondary)';
        return `
          <div class="card accent-stripe stack-sm" style="border-inline-start-color:${accent}">
            <div class="card-between">
              <div class="row-wrap">
                <strong>${esc(fmtNum(n.title))}</strong>
                ${n.courseId && courseMap.has(n.courseId) ? `<span class="badge badge-neutral">${esc(fmtNum(courseMap.get(n.courseId).name))}</span>` : ''}
              </div>
              <div class="row-wrap">
                <button class="btn btn-ghost" data-edit-note="${esc(n.id)}">${esc(s.actionEdit)}</button>
                <button class="btn btn-danger-ghost" data-del-note="${esc(n.id)}">${esc(s.actionDelete)}</button>
              </div>
            </div>
            ${n.content ? `<p class="muted small pre-wrap">${esc(n.content)}</p>` : ''}
            ${n.attachment ? `<p class="small"><button class="btn btn-ghost" data-open-att="${esc(n.attachment.id || '')}">📎 ${esc(s.noteAttachOpen)}: ${esc(n.attachment.name)}</button></p>` : ''}
          </div>
        `;
      }).join('');
    }

    listBox.querySelectorAll('[data-edit-note]').forEach((btn) => {
      btn.addEventListener('click', () => openNoteModal(notes.find((x) => x.id === btn.getAttribute('data-edit-note')), courses));
    });
    listBox.querySelectorAll('[data-del-note]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const note = notes.find((x) => x.id === btn.getAttribute('data-del-note'));
        store.deleteNote(btn.getAttribute('data-del-note'));
        if (note?.attachment?.id) await attachments.remove(note.attachment.id);
        render();
      });
    });
    listBox.querySelectorAll('[data-open-att]').forEach((btn) => {
      btn.addEventListener('click', () => openStoredAttachment(btn.getAttribute('data-open-att')));
    });
  };

  paintNotes();

  document.getElementById('notes-search-input')?.addEventListener('input', (ev) => {
    ui.noteSearchQuery = ev.target.value;
    paintNotes();
  });
  document.getElementById('cal-add-note').addEventListener('click', () => openNoteModal(null, courses));
}

export async function openStoredAttachment(id) {
  const data = await attachments.load(id);
  if (!data) return;
  const a = document.createElement('a');
  a.href = data.dataUrl;
  a.download = data.name;
  a.click();
}

export function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}

export function openNoteModal(existing, courses) {
  const s = t();
  openModal(`
    <h3>${esc(existing ? s.editNote : s.addNote)}</h3>
    <div class="stack-sm">
      <label class="field">
        <span>${esc(s.noteTitleLabel)}</span>
        <input type="text" id="m-nt-title" value="${esc(existing?.title || '')}" />
      </label>
      <label class="field">
        <span>${esc(s.taskCourseLabel)}</span>
        <select id="m-nt-course">
          <option value="">${esc(s.taskCourseGeneral)}</option>
          ${courses.map((c) => `<option value="${esc(c.id)}" ${c.id === existing?.courseId ? 'selected' : ''}>${esc(fmtNum(c.name))}</option>`).join('')}
        </select>
      </label>
      <label class="field">
        <span>${esc(s.noteContentLabel)}</span>
        <textarea id="m-nt-content" rows="5">${esc(existing?.content || '')}</textarea>
      </label>
      <label class="field">
        <span>${esc(s.noteAttachLabel)}</span>
        <input type="file" id="m-nt-file" />
      </label>
      ${existing?.attachment ? `<p class="small muted" id="m-nt-current">${esc(s.noteAttachCurrent)}: ${esc(existing.attachment.name)} <button type="button" class="btn btn-ghost" id="m-nt-remove-att">${esc(s.noteAttachRemove)}</button></p>` : ''}
      <p id="m-nt-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    // undefined = keep existing attachment, null = remove, object = replace.
    let attachment;
    let pendingRead = null;
    const errEl = box.querySelector('#m-nt-err');
    box.querySelector('#m-nt-file').addEventListener('change', (ev) => {
      const file = ev.target.files?.[0];
      attachment = undefined;
      pendingRead = null;
      errEl.classList.add('hidden');
      if (!file) return;
      if (isAttachmentTooLarge(file.size)) {
        errEl.textContent = s.noteAttachTooBig;
        errEl.classList.remove('hidden');
        ev.target.value = '';
        return;
      }
      pendingRead = readFileAsDataUrl(file).then((dataUrl) => {
        attachment = { name: file.name, type: file.type || 'application/octet-stream', size: file.size, dataUrl };
        box.querySelector('#m-nt-current')?.classList.add('hidden');
      });
    });
    box.querySelector('#m-nt-remove-att')?.addEventListener('click', (ev) => {
      attachment = null;
      ev.currentTarget.parentElement.classList.add('hidden');
    });
    box.querySelector('#m-save').addEventListener('click', async () => {
      const title = box.querySelector('#m-nt-title').value.trim();
      if (!title) return;
      if (pendingRead) await pendingRead;
      const previousId = existing?.attachment?.id || null;
      let nextAttachment = attachment;
      if (attachment && attachment.dataUrl) {
        nextAttachment = await attachments.save(attachment);
      }
      store.upsertNote({
        id: existing?.id || null,
        courseId: box.querySelector('#m-nt-course').value || null,
        title,
        content: box.querySelector('#m-nt-content').value.trim(),
        attachment: nextAttachment,
      });
      // Remove the old file only after the note has been saved with the new one.
      if (previousId && nextAttachment !== undefined && (nextAttachment === null || nextAttachment.id !== previousId)) {
        await attachments.remove(previousId);
      }
      close();
      render();
    });
  });
}
