// Pomodoro-style focus timer. The clock uses an end timestamp, so it stays accurate when the
// browser throttles background tabs. Timer state lives in this module, so it keeps running
// when the user switches tabs or screens. A page reload resets it.
import { summarizeFocus } from '../planning.js';
import { esc, fmtNum, t } from '../core/format.js';
import { render } from '../core/shell.js';
import { store, ui } from '../core/state.js';

const WORK_SECONDS = 25 * 60;
const BREAK_SECONDS = 5 * 60;
const MIN_SAVE_MINUTES = 1;

const timer = {
  mode: 'WORK', // 'WORK' | 'BREAK'
  remaining: WORK_SECONDS, // seconds left while paused or idle
  endAt: null, // epoch ms while running
  courseId: null,
  intervalId: null,
};

function secondsLeft() {
  if (timer.endAt == null) return timer.remaining;
  return Math.max(0, Math.ceil((timer.endAt - Date.now()) / 1000));
}

function clockText(totalSeconds) {
  const m = Math.floor(totalSeconds / 60);
  const s = totalSeconds % 60;
  return fmtNum(`${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`);
}

function isRunning() {
  return timer.endAt != null;
}

function stopInterval() {
  if (timer.intervalId != null) {
    clearInterval(timer.intervalId);
    timer.intervalId = null;
  }
}

function startInterval() {
  stopInterval();
  timer.intervalId = setInterval(tick, 1000);
}

function saveWorkMinutes(minutes) {
  if (minutes < MIN_SAVE_MINUTES) return false;
  return store.addFocusSession({ courseId: timer.courseId, minutes });
}

function switchPhase() {
  timer.mode = timer.mode === 'WORK' ? 'BREAK' : 'WORK';
  timer.remaining = timer.mode === 'WORK' ? WORK_SECONDS : BREAK_SECONDS;
  timer.endAt = null;
  stopInterval();
}

function tick() {
  if (!isRunning()) return stopInterval();
  const left = secondsLeft();
  if (left > 0) {
    const clock = document.getElementById('focus-clock');
    if (clock) clock.textContent = clockText(left);
    return undefined;
  }
  // Phase finished.
  const wasWork = timer.mode === 'WORK';
  timer.remaining = 0;
  timer.endAt = null;
  stopInterval();
  if (wasWork) saveWorkMinutes(Math.floor(WORK_SECONDS / 60));
  switchPhase();
  if (ui.currentRoute === 'calendar' && ui.calendarTab === 'FOCUS') render();
  return undefined;
}

export function toggleFocusTimer() {
  if (isRunning()) {
    timer.remaining = secondsLeft();
    timer.endAt = null;
    stopInterval();
  } else {
    timer.endAt = Date.now() + timer.remaining * 1000;
    startInterval();
  }
}

// Saves the worked time of the current work phase (if at least one minute) and resets.
export function finishFocusSession() {
  if (timer.mode === 'WORK') {
    const workedSeconds = WORK_SECONDS - secondsLeft();
    saveWorkMinutes(Math.floor(workedSeconds / 60));
  }
  timer.endAt = null;
  stopInterval();
  timer.mode = 'WORK';
  timer.remaining = WORK_SECONDS;
}

export function resetFocusTimer() {
  timer.endAt = null;
  stopInterval();
  timer.mode = 'WORK';
  timer.remaining = WORK_SECONDS;
}

export function renderFocusTab(container) {
  const s = t();
  const courses = store.getActiveCourses();
  const names = new Map(courses.map((c) => [c.id, c.name]));
  if (timer.courseId && !names.has(timer.courseId)) timer.courseId = null;
  const summary = summarizeFocus(store.state.focusSessions || [], Date.now());
  const left = secondsLeft();
  const running = isRunning();
  const workMode = timer.mode === 'WORK';

  container.innerHTML = `
    <div class="stack-sm">
      <section class="card stack-sm">
        <div class="section-header"><h3>${esc(s.focusTitle)}</h3></div>
        <p class="muted small">${esc(s.focusDesc)}</p>
        <div class="chip-row">
          <span class="chip selected">${esc(workMode ? s.focusWork : s.focusBreak)}</span>
        </div>
        <div id="focus-clock" class="focus-clock" aria-live="off">${esc(clockText(left))}</div>
        <label class="field">
          <span>${esc(s.focusCourseLabel)}</span>
          <select id="focus-course" ${running ? 'disabled' : ''}>
            <option value="">${esc(s.focusNoCourse)}</option>
            ${courses.map((c) => `<option value="${esc(c.id)}" ${timer.courseId === c.id ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
          </select>
        </label>
        <div class="row-wrap">
          <button class="btn btn-primary" id="focus-toggle">${esc(running ? s.focusPause : s.focusStart)}</button>
          <button class="btn btn-tonal" id="focus-finish">${esc(s.focusStop)}</button>
          <button class="btn btn-ghost" id="focus-reset">${esc(s.focusReset)}</button>
        </div>
      </section>

      <section class="card stack-sm">
        <div class="section-header"><h3>${esc(s.focusPerCourse)}</h3></div>
        <div class="row-wrap">
          <span class="badge badge-neutral">${esc(s.focusToday)}: ${esc(fmtNum(summary.todayMinutes))} ${esc(s.focusMinutes)}</span>
          <span class="badge badge-neutral">${esc(s.focusWeek)}: ${esc(fmtNum(summary.weekMinutes))} ${esc(s.focusMinutes)}</span>
          <span class="badge badge-primary">${esc(s.focusTotal)}: ${esc(fmtNum(summary.totalMinutes))} ${esc(s.focusMinutes)}</span>
        </div>
        ${summary.perCourse.length === 0 ? `<p class="muted small">${esc(s.focusEmpty)}</p>` : summary.perCourse.map((row) => `
          <div class="subcard card-between">
            <span>${esc(names.get(row.courseId) || s.focusNoCourse)}</span>
            <strong>${esc(fmtNum(row.minutes))} ${esc(s.focusMinutes)}</strong>
          </div>`).join('')}
      </section>
    </div>
  `;

  container.querySelector('#focus-course')?.addEventListener('change', (ev) => {
    timer.courseId = ev.target.value || null;
  });
  container.querySelector('#focus-toggle')?.addEventListener('click', () => {
    toggleFocusTimer();
    render();
  });
  container.querySelector('#focus-finish')?.addEventListener('click', () => {
    finishFocusSession();
    render();
  });
  container.querySelector('#focus-reset')?.addEventListener('click', () => {
    resetFocusTimer();
    render();
  });

  // If the timer is still running from an earlier visit, keep the display live.
  if (running) startInterval();
}
