import { detectClassConflict } from '../domain.js';
import { formatTimeOfDay } from '../jalali.js';
import { courseAccent, esc, fmtNum, fmtTimeInput, lang, parseTimeInput, t, tpl } from '../core/format.js';
import { navigate, openModal, render } from '../core/shell.js';
import { store, ui } from '../core/state.js';

export function renderTimetable(root) {
  const s = t();
  const l = lang();
  const activeSem = store.getActiveSemester();
  const semCourses = activeSem
    ? store.getActiveCourses().filter((x) => x.semesterId === activeSem.id && x.status !== 'DROPPED')
    : [];
  const courseMap = new Map(semCourses.map((x) => [x.id, x]));
  const sessions = store.getActiveSessions().filter((ss) => courseMap.has(ss.courseId));

  if (semCourses.length === 0) {
    root.innerHTML = `
      <div class="card center-empty">
        <h3>${esc(s.timetableNoCoursesTitle)}</h3>
        <p class="muted">${esc(s.timetableNoCoursesDesc)}</p>
        <button class="btn btn-primary" id="tt-go-courses">${esc(s.navCourses)}</button>
      </div>
    `;
    document.getElementById('tt-go-courses').addEventListener('click', () => navigate('courses'));
    return;
  }

  const visibleSessions = sessions
    .filter((ss) => ss.dayOfWeek === ui.selectedDay && (ui.selectedParity === 'EVERY' || ss.weekType === 'EVERY' || ss.weekType === ui.selectedParity))
    .sort((a, b) => a.startTime - b.startTime);

  root.innerHTML = `
    <div class="stack">
      <div class="card-between">
        <div class="row-wrap">
          <p class="muted">${esc(s.timetableSubtitle)}</p>
          <span class="badge badge-primary">${esc(fmtNum(tpl(s.timetableSessionsCount, { n: visibleSessions.length })))}</span>
        </div>
        <button class="btn btn-primary" id="tt-add-session">+ ${esc(s.timetableAddSession)}</button>
      </div>

      <div class="chip-row" role="tablist">
        ${s.days.map((dayName, idx) => `
          <button class="chip ${ui.selectedDay === idx ? 'selected' : ''}" data-day="${idx}">${esc(dayName)}</button>
        `).join('')}
      </div>

      <div class="chip-row">
        ${[
          ['EVERY', s.parityAll],
          ['ODD', s.parityOdd],
          ['EVEN', s.parityEven],
        ].map(([p, label]) => `
          <button class="chip ${ui.selectedParity === p ? 'selected' : ''}" data-parity="${p}">${esc(label)}</button>
        `).join('')}
      </div>

      ${visibleSessions.length === 0 ? `
        <div class="card center-empty">
          <p class="muted">${esc(s.timetableEmpty)}</p>
        </div>
      ` : `
        <div class="timeline-list">
          ${visibleSessions.map((ss, idx) => {
            const isLast = idx === visibleSessions.length - 1;
            const course = courseMap.get(ss.courseId);
            const accent = courseAccent(ss.courseId);
            const parityText = ss.weekType === 'ODD' ? s.parityOdd : ss.weekType === 'EVEN' ? s.parityEven : s.parityEvery;
            return `
              <div class="timeline-row">
                <div class="timetable-rail-time">${esc(formatTimeOfDay(ss.startTime, l))}</div>
                <div class="timeline-rail">
                  <span class="timeline-dot" style="background:${accent}"></span>
                  ${!isLast ? `<span class="timeline-line"></span>` : ''}
                </div>
                <div class="timeline-content">
                  <div class="card accent-stripe card-between" style="border-inline-start-color:${accent}">
                    <div>
                      <strong>${esc(fmtNum(course.name))}</strong>
                      <p class="muted small">${esc(formatTimeOfDay(ss.startTime, l))} – ${esc(formatTimeOfDay(ss.endTime, l))} • ${esc(parityText)}${ss.location ? ` • ${esc(fmtNum(ss.location))}` : ''}</p>
                    </div>
                    <div class="row-wrap">
                      <button class="btn btn-ghost" data-edit-session="${esc(ss.id)}">${esc(s.actionEdit)}</button>
                      <button class="btn btn-danger-ghost" data-del-session="${esc(ss.id)}">${esc(s.actionDelete)}</button>
                    </div>
                  </div>
                </div>
              </div>
            `;
          }).join('')}
        </div>
      `}
    </div>
  `;

  root.querySelectorAll('[data-day]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.selectedDay = Number(btn.getAttribute('data-day'));
      render();
    });
  });
  root.querySelectorAll('[data-parity]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.selectedParity = btn.getAttribute('data-parity');
      render();
    });
  });
  document.getElementById('tt-add-session').addEventListener('click', () => openSessionModal(null, semCourses, sessions));
  root.querySelectorAll('[data-edit-session]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const id = btn.getAttribute('data-edit-session');
      openSessionModal(sessions.find((x) => x.id === id), semCourses, sessions);
    });
  });
  root.querySelectorAll('[data-del-session]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.deleteSession(btn.getAttribute('data-del-session'));
      render();
    });
  });
}

export function openSessionModal(existing, semCourses, allSessions) {
  const s = t();
  const l = lang();
  const courseMap = new Map(semCourses.map((x) => [x.id, x]));
  const initCourseId = existing?.courseId || semCourses[0].id;
  const initDay = existing?.dayOfWeek ?? ui.selectedDay;
  const initParity = existing?.weekType || 'EVERY';
  const initStart = fmtTimeInput(existing?.startTime ?? 540);
  const initEnd = fmtTimeInput(existing?.endTime ?? 630);
  const initLoc = existing?.location || '';

  openModal(`
    <h3>${esc(existing ? s.timetableEditSession : s.timetableAddSession)}</h3>
    <div class="stack-sm">
      <label class="field">
        <span>${esc(s.timetableCourseLabel)}</span>
        <select id="m-ss-course">
          ${semCourses.map((c) => `<option value="${esc(c.id)}" ${c.id === initCourseId ? 'selected' : ''}>${esc(fmtNum(c.name))}</option>`).join('')}
        </select>
      </label>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.timetableDayLabel)}</span>
          <select id="m-ss-day">
            ${s.days.map((d, idx) => `<option value="${idx}" ${idx === initDay ? 'selected' : ''}>${esc(d)}</option>`).join('')}
          </select>
        </label>
        <label class="field">
          <span>${esc(s.timetableParityLabel)}</span>
          <select id="m-ss-parity">
            <option value="EVERY" ${initParity === 'EVERY' ? 'selected' : ''}>${esc(s.parityEvery)}</option>
            <option value="ODD" ${initParity === 'ODD' ? 'selected' : ''}>${esc(s.parityOdd)}</option>
            <option value="EVEN" ${initParity === 'EVEN' ? 'selected' : ''}>${esc(s.parityEven)}</option>
          </select>
        </label>
      </div>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.timetableStartLabel)}</span>
          <input type="time" id="m-ss-start" value="${esc(initStart)}" />
        </label>
        <label class="field">
          <span>${esc(s.timetableEndLabel)}</span>
          <input type="time" id="m-ss-end" value="${esc(initEnd)}" />
        </label>
      </div>
      <label class="field">
        <span>${esc(s.timetableLocationLabel)}</span>
        <input type="text" id="m-ss-loc" value="${esc(initLoc)}" />
      </label>
      <div id="m-ss-conflict-box" class="alert-warn hidden">
        <p class="strong" id="m-ss-conflict-text"></p>
        <label class="checkbox-row">
          <input type="checkbox" id="m-ss-override" />
          <span>${esc(s.timetableConflictOverride)}</span>
        </label>
      </div>
      <p id="m-ss-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    box.querySelector('#m-save').addEventListener('click', () => {
      const courseId = box.querySelector('#m-ss-course').value;
      const dayOfWeek = Number(box.querySelector('#m-ss-day').value);
      const weekType = box.querySelector('#m-ss-parity').value;
      const startTime = parseTimeInput(box.querySelector('#m-ss-start').value);
      const endTime = parseTimeInput(box.querySelector('#m-ss-end').value);
      const location = box.querySelector('#m-ss-loc').value.trim();
      const errEl = box.querySelector('#m-ss-err');
      const conflictBox = box.querySelector('#m-ss-conflict-box');
      const overrideEl = box.querySelector('#m-ss-override');

      if (startTime == null || endTime == null || endTime <= startTime) {
        errEl.textContent = s.timetableErrorTime;
        errEl.classList.remove('hidden');
        return;
      }
      errEl.classList.add('hidden');

      const check = detectClassConflict({
        dayOfWeek,
        startTime,
        endTime,
        weekType,
        existingSessions: allSessions,
        editingSessionId: existing?.id || null,
      });

      if (check.status === 'CONFLICT' && !overrideEl.checked) {
        const names = check.conflicts
          .map((cf) => `${courseMap.get(cf.courseId)?.name || ''} (${formatTimeOfDay(cf.startTime, l)}–${formatTimeOfDay(cf.endTime, l)})`)
          .join('، ');
        box.querySelector('#m-ss-conflict-text').textContent = `${s.timetableConflictWarning} ${names}`;
        conflictBox.classList.remove('hidden');
        return;
      }

      store.upsertSession({
        id: existing?.id || null,
        courseId,
        dayOfWeek,
        startTime,
        endTime,
        location,
        weekType,
      });
      ui.selectedDay = dayOfWeek;
      close();
      render();
    });
  });
}
