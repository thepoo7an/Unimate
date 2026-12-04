import {
  calculateGpaOverview,
  calculateSemesterGpa,
  calculateTargetSemesterGpa,
  computeSemesterIntelligence,
  detectClassConflict,
  evaluateAttendance,
  shouldShowBackupReminder,
} from './domain.js';
import { STRINGS } from './i18n.js';
import { createAttachmentStore, createIndexedDbBackend } from './attachments.js';
import { clearErrorReports, formatErrorReports, installErrorLogger, readErrorReports } from './errorlog.js';
import {
  REMINDER_OPTIONS,
  combineDeadline,
  dueReminders,
  isAttachmentTooLarge,
  reminderKey,
  toTimeInputValue,
} from './reminders.js';
import {
  formatDate,
  formatDigits,
  formatTimeOfDay,
  fromIsoDateInputValue,
  normalizeDigits,
  saturdayFirstDayIndex,
  startOfDayMillis,
  toIsoDateInputValue,
} from './jalali.js';
import { UniMateStore } from './store.js';

const store = new UniMateStore();
installErrorLogger(window, localStorage, window.UNIMATE_WEB_VERSION || 'unknown');
const attachments = createAttachmentStore(createIndexedDbBackend());

/** One-time move of attachment file data from localStorage state into IndexedDB. */
async function migrateInlineAttachments() {
  const notes = store.state.studyNotes || [];
  if (!notes.some((n) => n.attachment && n.attachment.dataUrl)) return;
  store.state.studyNotes = await attachments.externalize(notes);
  store.save();
}

let currentRoute = 'dashboard';
let selectedDay = saturdayFirstDayIndex();
let selectedParity = 'EVERY';
let courseFilter = 'ALL';
let calendarTab = 'EXAMS';
let examFilter = 'ALL';
let taskFilter = 'PENDING';
let whatIfGrades = {};
let targetGpaInput = '';
let noteSearchQuery = '';
let selectedViewSemesterId = null;
let settingsFeedback = null;
let backupFeedback = null;
let deferredInstallPrompt = null;

function resolveSelectedSemester(semesters) {
  return semesters.find((s) => s.id === selectedViewSemesterId)
    || semesters.find((s) => s.isActive)
    || semesters[0]
    || null;
}

const ACCENT_PALETTE_DARK = ['#38bdf8', '#818cf8', '#34d399', '#fbbf24', '#c084fc', '#fb7185'];
const ACCENT_PALETTE_LIGHT = ['#0284c7', '#4f46e5', '#059669', '#d97706', '#9333ea', '#e11d48'];

function isDarkTheme() {
  return document.documentElement.dataset.theme !== 'light';
}

function courseAccent(key) {
  const str = String(key || 'default');
  let hash = 0;
  for (let i = 0; i < str.length; i += 1) {
    hash = ((hash << 5) - hash + str.charCodeAt(i)) | 0;
  }
  const palette = isDarkTheme() ? ACCENT_PALETTE_DARK : ACCENT_PALETTE_LIGHT;
  return palette[Math.abs(hash) % palette.length];
}

function tpl(template, vars) {
  return String(template || '').replace(/\{(\w+)\}/g, (_, k) => (vars[k] != null ? String(vars[k]) : ''));
}

function timeGreeting(s) {
  const hour = new Date().getHours();
  if (hour >= 5 && hour < 12) return s.greetingMorning;
  if (hour >= 12 && hour < 17) return s.greetingAfternoon;
  if (hour >= 17 && hour < 21) return s.greetingEvening;
  return s.greetingNight;
}

function iconBadge(symbol, color, bgAlpha = '0.16') {
  return `<span class="icon-badge" style="color:${color};background:var(--surface-container-high);background:color-mix(in srgb, ${color} ${Math.round(Number(bgAlpha) * 100)}%, transparent)" aria-hidden="true">${symbol}</span>`;
}

function renderCircularRingSvg(percent, valueText, subText, strokeColor = 'var(--tertiary)', large = false) {
  const clamped = Math.max(0, Math.min(100, Number(percent) || 0));
  const r = 34;
  const circ = 2 * Math.PI * r;
  const offset = circ * (1 - clamped / 100);
  return `
    <div class="ring-wrap ${large ? 'ring-lg' : ''}">
      <svg class="ring-svg" viewBox="0 0 84 84" aria-hidden="true">
        <circle cx="42" cy="42" r="${r}" fill="none" stroke="var(--ring-track)" stroke-width="8"></circle>
        <circle cx="42" cy="42" r="${r}" fill="none" stroke="${strokeColor}" stroke-width="8" stroke-linecap="round"
          stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}"></circle>
      </svg>
      <div class="ring-label">
        <span class="ring-value">${esc(valueText)}</span>
        ${subText ? `<span class="ring-sub">${esc(subText)}</span>` : ''}
      </div>
    </div>
  `;
}

function buildTrendPoints(semesters, allCourses, rules, selectedSemesterId, hypotheticalGrades) {
  return [...semesters]
    .filter((sem) => sem.deletedAt == null)
    .sort((a, b) => a.startDate - b.startDate)
    .map((sem) => {
      const semCourses = allCourses.filter((c) => c.semesterId === sem.id && c.deletedAt == null);
      const sim = sem.id === selectedSemesterId ? hypotheticalGrades : {};
      const summary = calculateSemesterGpa(semCourses, rules, sim);
      return summary.gpa != null ? { id: sem.id, label: sem.title, gpa: summary.gpa } : null;
    })
    .filter(Boolean);
}

function renderGpaTrendSvg(points, maxGrade, probationThreshold, l) {
  if (!points || points.length === 0) return '';
  const w = 360;
  const h = 165;
  const padX = 28;
  const padTop = 24;
  const padBot = 30;
  const chartW = w - padX * 2;
  const chartH = h - padTop - padBot;
  const safeMax = Math.max(1, maxGrade || 20);
  const minVal = Math.max(0, Math.min(...points.map((p) => p.gpa), probationThreshold) - safeMax * 0.12);
  const range = Math.max(1, safeMax - minVal);
  const yFor = (val) => padTop + chartH * (1 - Math.max(0, Math.min(1, (val - minVal) / range)));

  const coords = points.map((pt, idx) => {
    const x = points.length === 1 ? padX + chartW / 2 : padX + (idx * chartW) / (points.length - 1);
    return { x, y: yFor(pt.gpa), pt };
  });

  let linePath = `M ${coords[0].x.toFixed(1)} ${coords[0].y.toFixed(1)}`;
  for (let i = 1; i < coords.length; i += 1) {
    const p0 = coords[i - 1];
    const p1 = coords[i];
    const midX = ((p0.x + p1.x) / 2).toFixed(1);
    linePath += ` C ${midX} ${p0.y.toFixed(1)}, ${midX} ${p1.y.toFixed(1)}, ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`;
  }

  const bottomY = (padTop + chartH).toFixed(1);
  const areaPath = coords.length > 1
    ? `${linePath} L ${coords[coords.length - 1].x.toFixed(1)} ${bottomY} L ${coords[0].x.toFixed(1)} ${bottomY} Z`
    : '';
  const probY = yFor(probationThreshold);

  return `
    <div class="trend-chart-wrap">
      <svg class="trend-svg" viewBox="0 0 ${w} ${h}" dir="ltr" role="img" aria-label="GPA Trend Chart">
        <defs>
          <linearGradient id="gpa-area-grad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="var(--tertiary)" stop-opacity="0.34"></stop>
            <stop offset="100%" stop-color="var(--tertiary)" stop-opacity="0.02"></stop>
          </linearGradient>
        </defs>
        ${[0, 0.5, 1].map((frac) => {
          const gy = (padTop + chartH * frac).toFixed(1);
          return `<line x1="${padX}" y1="${gy}" x2="${w - padX}" y2="${gy}" stroke="var(--outline)" stroke-opacity="0.4" stroke-width="1" />`;
        }).join('')}
        ${probThresholdLine(probThresholdYData(probY, padTop, chartH, padX, w))}
        ${areaPath ? `<path d="${areaPath}" fill="url(#gpa-area-grad)" />` : ''}
        ${coords.length > 1 ? `<path d="${linePath}" fill="none" stroke="var(--tertiary)" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" />` : ''}
        ${coords.map((c) => {
          const shortTitle = c.pt.label.length > 10 ? `${c.pt.label.slice(0, 9)}…` : c.pt.label;
          return `
            <circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="6" fill="var(--surface)" stroke="var(--tertiary)" stroke-width="2.5" />
            <text x="${c.x.toFixed(1)}" y="${(c.y - 10).toFixed(1)}" text-anchor="middle" fill="var(--text)" font-size="11" font-weight="700">${esc(formatDigits(c.pt.gpa.toFixed(2), l))}</text>
            <text x="${c.x.toFixed(1)}" y="${(h - 8).toFixed(1)}" text-anchor="middle" fill="var(--muted)" font-size="10">${esc(formatDigits(shortTitle, l))}</text>
          `;
        }).join('')}
      </svg>
    </div>
  `;
}

function probThresholdYData(probY, padTop, chartH, padX, w) {
  return { probY, padTop, chartH, padX, w };
}

function probThresholdLine({ probY, padTop, chartH, padX, w }) {
  if (probY < padTop || probY > padTop + chartH) return '';
  return `<line x1="${padX}" y1="${probY.toFixed(1)}" x2="${w - padX}" y2="${probY.toFixed(1)}" stroke="var(--error)" stroke-opacity="0.6" stroke-dasharray="4 4" stroke-width="1.2" />`;
}

function esc(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function t() {
  return STRINGS[store.state.preferences.language] || STRINGS.PERSIAN;
}

function lang() {
  return store.state.preferences.language || 'PERSIAN';
}

function cal() {
  return store.state.preferences.calendarType || 'JALALI';
}

function fmtNum(n) {
  return formatDigits(n, lang());
}

function fmtTimeInput(minutes) {
  const clamped = Math.max(0, Math.min(1439, Math.trunc(minutes || 0)));
  const hh = String(Math.floor(clamped / 60)).padStart(2, '0');
  const mm = String(clamped % 60).padStart(2, '0');
  return `${hh}:${mm}`;
}

function parseTimeInput(str) {
  const parts = String(str || '').split(':').map(Number);
  if (parts.length !== 2 || parts.some((x) => !Number.isInteger(x))) return null;
  const [h, m] = parts;
  if (h < 0 || h > 23 || m < 0 || m > 59) return null;
  return h * 60 + m;
}

function applyThemeAndLocale() {
  const prefs = store.state.preferences;
  const isFa = prefs.language === 'PERSIAN';
  document.documentElement.lang = isFa ? 'fa' : 'en';
  document.documentElement.dir = isFa ? 'rtl' : 'ltr';

  let dark = true;
  if (prefs.themeMode === 'LIGHT') dark = false;
  else if (prefs.themeMode === 'DARK') dark = true;
  else dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;

  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
  const themeMeta = document.querySelector('meta[name="theme-color"]');
  if (themeMeta) {
    themeMeta.setAttribute('content', dark ? '#090c12' : '#f4f7fc');
  }
}

function navigate(route) {
  currentRoute = route;
  render();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function openModal(html, onBind) {
  const backdrop = document.getElementById('modal-backdrop');
  const body = document.getElementById('modal-content');
  body.innerHTML = html;
  backdrop.classList.remove('hidden');
  onBind?.(body, closeModal);
}

function closeModal() {
  const backdrop = document.getElementById('modal-backdrop');
  backdrop.classList.add('hidden');
  document.getElementById('modal-content').innerHTML = '';
}

function render() {
  applyThemeAndLocale();
  const s = t();
  const l = lang();
  const c = cal();
  const prefs = store.state.preferences;

  // Update header
  const titles = {
    dashboard: s.navDashboard,
    timetable: s.timetableTitle,
    courses: s.coursesTitle,
    gpa: s.gpaTitle,
    calendar: s.calendarTitle,
    settings: s.settingsTitle,
  };
  document.getElementById('topbar-title').textContent = titles[currentRoute] || s.appName;
  const subtitleEl = document.getElementById('topbar-subtitle');
  if (currentRoute === 'dashboard') {
    subtitleEl.textContent = formatDate(Date.now(), l, c);
    subtitleEl.classList.remove('hidden');
  } else {
    subtitleEl.classList.add('hidden');
  }
  document.getElementById('offline-badge').textContent = s.badgeOffline;

  const installBtn = document.getElementById('install-pwa-btn');
  if (deferredInstallPrompt) {
    installBtn.textContent = s.installPwa;
    installBtn.classList.remove('hidden');
  } else {
    installBtn.classList.add('hidden');
  }

  // Update nav items
  const navItems = [
    ['dashboard', s.navDashboard],
    ['timetable', s.navTimetable],
    ['courses', s.navCourses],
    ['gpa', s.navGpa],
    ['calendar', s.navCalendar],
  ];
  document.querySelectorAll('[data-nav-route]').forEach((btn) => {
    const route = btn.getAttribute('data-nav-route');
    btn.classList.toggle('active', route === currentRoute);
    const labelSpan = btn.querySelector('.nav-label');
    if (labelSpan) {
      const pair = navItems.find(([r]) => r === route);
      labelSpan.textContent = pair ? pair[1] : s.navSettings;
    }
  });

  const backBtn = document.getElementById('topbar-back-btn');
  const settingsBtn = document.getElementById('topbar-settings-btn');
  if (currentRoute === 'settings') {
    backBtn.classList.remove('hidden');
    settingsBtn.classList.add('hidden');
  } else {
    backBtn.classList.add('hidden');
    settingsBtn.classList.remove('hidden');
  }

  const main = document.getElementById('main-view');
  if (currentRoute === 'dashboard') renderDashboard(main);
  else if (currentRoute === 'timetable') renderTimetable(main);
  else if (currentRoute === 'courses') renderCourses(main);
  else if (currentRoute === 'gpa') renderGpa(main);
  else if (currentRoute === 'calendar') renderCalendar(main);
  else if (currentRoute === 'settings') renderSettings(main);
}

function renderDashboard(root) {
  const s = t();
  const l = lang();
  const c = cal();
  const activeSem = store.getActiveSemester();
  const allCourses = store.getActiveCourses();
  const sessions = store.getActiveSessions();
  const assessments = store.getActiveAssessments();
  const tasks = store.getActiveTasks();
  const rules = store.state.preferences.gradingRules;

  const activeSemCourses = activeSem ? allCourses.filter((x) => x.semesterId === activeSem.id) : [];
  const activeNonDropped = activeSemCourses.filter((x) => x.status !== 'DROPPED');
  const activeCourseMap = new Map(activeNonDropped.map((x) => [x.id, x]));
  const allCourseMap = new Map(allCourses.map((x) => [x.id, x]));

  const todayStart = startOfDayMillis(Date.now());
  const todayIndex = saturdayFirstDayIndex();

  const upcomingExams = assessments
    .filter((a) => a.date >= todayStart && activeCourseMap.has(a.courseId))
    .sort((a, b) => a.date - b.date || a.startTime - b.startTime)
    .slice(0, 3);

  const upcomingTasks = tasks
    .filter((tk) => !tk.isDone)
    .sort((a, b) => (a.deadline ?? Number.MAX_SAFE_INTEGER) - (b.deadline ?? Number.MAX_SAFE_INTEGER))
    .slice(0, 3);

  const todayClasses = sessions
    .filter((ss) => ss.dayOfWeek === todayIndex && activeCourseMap.has(ss.courseId))
    .sort((a, b) => a.startTime - b.startTime);

  const showReminder = shouldShowBackupReminder({
    hasCourseOrTask: allCourses.length > 0 || tasks.length > 0,
    lastBackupExportAt: store.state.lastBackupExportAt,
    snoozedUntil: store.state.backupReminderSnoozedUntil,
  });

  const intelligence = computeSemesterIntelligence({
    activeSemester: activeSem,
    allCourses,
    sessions,
    assessments,
    tasks,
    nowMillis: Date.now(),
    todayStartMillis: todayStart,
    todayDayIndex: todayIndex,
    semesterStartDayMillis: activeSem ? startOfDayMillis(activeSem.startDate) : null,
  });

  const cluster = intelligence.examClusterAlert;
  const pct = Math.max(0, Math.min(100, Math.round((intelligence.semesterProgressFraction || 0) * 100)));
  const totalUnits = activeNonDropped.reduce((acc, x) => acc + x.units, 0);
  const pendingTaskCount = tasks.filter((tk) => !tk.isDone).length;

  root.innerHTML = `
    <div class="stack">
      <section class="card greeting-card">
        <div class="greeting-body">
          <div class="stack-sm">
            <div class="row-wrap">
              <span class="badge badge-tertiary">${esc(s.termStandingBadge)}</span>
              ${intelligence.academicWeekNumber != null && intelligence.academicWeekParity ? `
                <span class="badge badge-primary">${esc(s.dashboardWeekLabel)} ${esc(fmtNum(intelligence.academicWeekNumber))} • ${esc(intelligence.academicWeekParity === 'ODD' ? s.dashboardWeekOdd : s.dashboardWeekEven)}</span>
              ` : ''}
            </div>
            <h2 class="greeting-title">${esc(timeGreeting(s))}</h2>
            ${activeSem ? `
              <p class="primary-text strong">${esc(fmtNum(activeSem.title))}</p>
            ` : `
              <p class="muted small">${esc(s.dashboardSemesterNone)}</p>
            `}
            <div class="row-wrap">
              <span class="badge badge-neutral">${esc(fmtNum(tpl(s.coursesUnitsPill, { c: activeSemCourses.length, u: totalUnits })))}</span>
              <span class="badge badge-primary">${esc(fmtNum(tpl(s.pendingTasksPill, { n: pendingTaskCount })))}</span>
            </div>
          </div>
          ${activeSem ? renderCircularRingSvg(pct, `${fmtNum(pct)}٪`, s.dashboardProgressLabel, 'var(--tertiary)') : ''}
        </div>
      </section>

      ${showReminder ? `
        <section class="card banner-secondary">
          <div class="section-header">
            ${iconBadge('💾', 'var(--secondary)')}
            <h3>${esc(s.backupBannerTitle)}</h3>
          </div>
          <p class="muted" style="margin-top:8px">${esc(s.backupBannerDesc)}</p>
          <div class="row-wrap" style="margin-top:10px">
            <button class="btn btn-primary" id="dash-backup-cta">${esc(s.backupBannerCta)}</button>
            <button class="btn btn-ghost" id="dash-backup-dismiss">${esc(s.backupBannerDismiss)}</button>
          </div>
        </section>
      ` : ''}

      ${cluster ? `
        <section class="alert-error clickable" id="dash-cluster-alert">
          <strong>⚠️ ${esc(s.dashboardExamClusterTitle)}</strong>
          <p class="small">${esc(fmtNum(`${cluster.firstCourseName} / ${cluster.secondCourseName} (${cluster.hoursBetween} ${s.dashboardExamClusterHours})`))}</p>
        </section>
      ` : ''}

      <section class="card hero-card stack-sm">
        <div class="section-header">
          ${iconBadge('🗓️', 'var(--primary)')}
          <h3>${esc(s.dashboardUpcomingTitle)}</h3>
        </div>
        ${upcomingExams.length === 0 && upcomingTasks.length === 0 ? `
          <p class="strong">${esc(s.dashboardUpcomingEmptyTitle)}</p>
          <p class="muted">${esc(s.dashboardUpcomingEmptyDesc)}</p>
        ` : `
          <div class="stack-sm">
            ${upcomingExams.map((exam) => {
              const course = activeCourseMap.get(exam.courseId);
              const seat = exam.seatNumber ? ` • ${s.dashboardSeatPrefix}: ${fmtNum(exam.seatNumber)}` : '';
              return `
                <div class="subcard accent-stripe" style="border-inline-start-color: var(--primary)">
                  <div class="row-wrap">
                    <span class="badge badge-primary">${esc(s.dashboardExamBadge)}</span>
                    <strong>${esc(fmtNum(`${course.name} — ${exam.title}`))}</strong>
                  </div>
                  <p class="muted small">${esc(formatDate(exam.date, l, c))} • ${esc(fmtNum(exam.location || '-'))} • ${esc(formatTimeOfDay(exam.startTime, l))}${esc(seat)}</p>
                </div>
              `;
            }).join('')}
            ${upcomingTasks.map((task) => {
              const course = task.courseId ? allCourseMap.get(task.courseId) : null;
              const prefix = course ? `${course.name} — ` : '';
              const due = task.deadline ? formatDate(task.deadline, l, c) : '-';
              return `
                <div class="subcard accent-stripe" style="border-inline-start-color: var(--tertiary)">
                  <div class="row-wrap">
                    <span class="badge badge-tertiary">${esc(s.dashboardTaskBadge)}</span>
                    <strong>${esc(fmtNum(prefix + task.title))}</strong>
                  </div>
                  <p class="muted small">${esc(due)}</p>
                </div>
              `;
            }).join('')}
          </div>
        `}
        <div>
          <button class="btn btn-primary" id="dash-open-calendar">${esc(s.dashboardUpcomingCta)}</button>
        </div>
      </section>

      <section class="card stack-sm">
        <div class="card-between">
          <div class="section-header">
            ${iconBadge('⚡', 'var(--tertiary)')}
            <h3>${esc(s.dashboardTimelineTitle)}</h3>
          </div>
          <button class="btn btn-ghost" id="dash-open-timeline-cal">${esc(s.dashboardUpcomingCta)}</button>
        </div>
        ${intelligence.smartTimeline.length === 0 ? `
          <p class="muted">${esc(s.dashboardTimelineEmpty)}</p>
        ` : `
          <div class="timeline-list">
            ${intelligence.smartTimeline.map((item, idx) => {
              const isLast = idx === intelligence.smartTimeline.length - 1;
              const accent = item.isOverdue
                ? 'var(--error)'
                : item.type === 'EXAM'
                  ? 'var(--secondary)'
                  : item.type === 'TASK'
                    ? 'var(--tertiary)'
                    : 'var(--primary)';
              const badgeLabel = item.type === 'CLASS'
                ? s.dashboardTimelineClass
                : item.type === 'EXAM'
                  ? s.dashboardExamBadge
                  : item.isOverdue
                    ? s.dashboardTimelineOverdue
                    : s.dashboardTaskBadge;
              const badgeCls = item.isOverdue
                ? 'badge-error'
                : item.type === 'EXAM'
                  ? 'badge-primary'
                  : item.type === 'TASK'
                    ? 'badge-tertiary'
                    : 'badge-neutral';
              const dObj = new Date(item.sortTimestampMillis);
              const minuteVal = item.minuteOfDay != null ? item.minuteOfDay : dObj.getHours() * 60 + dObj.getMinutes();
              const timeStr = formatTimeOfDay(minuteVal, l);
              const dayStr = item.isToday ? s.dashboardTimelineToday : formatDate(item.sortTimestampMillis, l, c);
              const titleText = item.type === 'CLASS'
                ? item.title
                : `${item.courseName ? `${item.courseName} — ` : ''}${item.title}`;
              const locStr = item.location ? ` • ${fmtNum(item.location)}` : '';
              const seatStr = item.seatNumber ? ` • ${s.dashboardSeatPrefix}: ${fmtNum(item.seatNumber)}` : '';
              return `
                <div class="timeline-row">
                  <div class="timeline-rail">
                    <span class="timeline-dot" style="background:${accent}"></span>
                    ${!isLast ? `<span class="timeline-line"></span>` : ''}
                  </div>
                  <div class="timeline-content">
                    <div class="subcard accent-stripe card-between" style="border-inline-start-color:${accent}">
                      <div>
                        <div class="row-wrap">
                          <span class="badge ${badgeCls}">${esc(badgeLabel)}</span>
                          <strong>${esc(fmtNum(titleText))}</strong>
                        </div>
                        <p class="muted small">${esc(dayStr)} • ${esc(timeStr)}${esc(locStr)}${esc(seatStr)}</p>
                      </div>
                      ${item.type === 'TASK' && item.taskId ? `
                        <button class="btn btn-tonal" data-tl-done="${esc(item.taskId)}">${esc(s.dashboardTimelineMarkDone)}</button>
                      ` : ''}
                    </div>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        `}
      </section>

      <section class="card stack-sm">
        <div class="card-between">
          <div class="section-header">
            ${iconBadge('🕒', 'var(--primary)')}
            <h3>${esc(s.dashboardTodayClassesTitle)}</h3>
          </div>
          <button class="btn btn-ghost" id="dash-open-timetable">${esc(s.dashboardTodayClassesCta)}</button>
        </div>
        ${todayClasses.length === 0 ? `
          <p class="muted">${esc(s.dashboardTodayClassesEmpty)}</p>
        ` : `
          <div class="stack-sm">
            ${todayClasses.map((ss) => {
              const course = activeCourseMap.get(ss.courseId);
              const accent = courseAccent(ss.courseId);
              const parityText = ss.weekType === 'ODD' ? s.parityOdd : ss.weekType === 'EVEN' ? s.parityEven : s.parityEvery;
              const loc = ss.location ? ` • ${fmtNum(ss.location)}` : '';
              return `
                <div class="subcard card-between">
                  <div class="row-wrap">
                    <span class="dot-indicator" style="background:${accent}"></span>
                    <div>
                      <strong>${esc(fmtNum(course.name))}</strong>
                      <p class="muted small">${esc(parityText)}${esc(loc)}</p>
                    </div>
                  </div>
                  <span class="badge badge-primary">${esc(formatTimeOfDay(ss.startTime, l))} – ${esc(formatTimeOfDay(ss.endTime, l))}</span>
                </div>
              `;
            }).join('')}
          </div>
        `}
      </section>

      <section class="card clickable stack-sm" id="dash-semester-card">
        <div class="section-header">
          ${iconBadge('🎓', 'var(--secondary)')}
          <h4>${esc(s.dashboardSemesterTitle)}</h4>
        </div>
        ${activeSem ? `
          <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          <p class="muted small">${esc(s.dashboardProgressLabel)}: ${esc(fmtNum(pct))}٪</p>
        ` : ''}
        <p class="muted small">${esc(fmtNum(`${s.settingsRulePassing}: ${rules.passingGrade}/${rules.maxGrade} • ${s.settingsRuleProbation}: ${rules.probationThreshold} • ${s.settingsRuleMaxAbsences}: ${rules.maxAbsences}/${rules.totalSessionsPerCourse}`))}</p>
      </section>

      <section class="stack-sm">
        <h3>${esc(s.dashboardQuickTitle)}</h3>
        <div class="grid-2">
          <button class="tile" data-quick="courses">${iconBadge('📚', 'var(--primary)')}<span>${esc(s.navCourses)}</span></button>
          <button class="tile" data-quick="gpa">${iconBadge('📊', 'var(--tertiary)')}<span>${esc(s.navGpa)}</span></button>
          <button class="tile" data-quick="timetable">${iconBadge('🗓️', 'var(--secondary)')}<span>${esc(s.navTimetable)}</span></button>
          <button class="tile" data-quick="settings">${iconBadge('⚙️', 'var(--muted)')}<span>${esc(s.navSettings)}</span></button>
        </div>
      </section>
    </div>
  `;

  document.getElementById('dash-backup-cta')?.addEventListener('click', () => navigate('settings'));
  document.getElementById('dash-backup-dismiss')?.addEventListener('click', () => {
    store.snoozeBackupReminder();
    render();
  });
  document.getElementById('dash-cluster-alert')?.addEventListener('click', () => navigate('calendar'));
  document.getElementById('dash-open-calendar')?.addEventListener('click', () => navigate('calendar'));
  document.getElementById('dash-open-timeline-cal')?.addEventListener('click', () => navigate('calendar'));
  root.querySelectorAll('[data-tl-done]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.toggleTaskDone(btn.getAttribute('data-tl-done'));
      render();
    });
  });
  document.getElementById('dash-open-timetable')?.addEventListener('click', () => navigate('timetable'));
  document.getElementById('dash-semester-card')?.addEventListener('click', () => navigate('courses'));
  root.querySelectorAll('[data-quick]').forEach((el) => {
    el.addEventListener('click', () => navigate(el.getAttribute('data-quick')));
  });
}

function renderTimetable(root) {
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
    .filter((ss) => ss.dayOfWeek === selectedDay && (selectedParity === 'EVERY' || ss.weekType === 'EVERY' || ss.weekType === selectedParity))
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
          <button class="chip ${selectedDay === idx ? 'selected' : ''}" data-day="${idx}">${esc(dayName)}</button>
        `).join('')}
      </div>

      <div class="chip-row">
        ${[
          ['EVERY', s.parityAll],
          ['ODD', s.parityOdd],
          ['EVEN', s.parityEven],
        ].map(([p, label]) => `
          <button class="chip ${selectedParity === p ? 'selected' : ''}" data-parity="${p}">${esc(label)}</button>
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
      selectedDay = Number(btn.getAttribute('data-day'));
      render();
    });
  });
  root.querySelectorAll('[data-parity]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectedParity = btn.getAttribute('data-parity');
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

function openSessionModal(existing, semCourses, allSessions) {
  const s = t();
  const l = lang();
  const courseMap = new Map(semCourses.map((x) => [x.id, x]));
  const initCourseId = existing?.courseId || semCourses[0].id;
  const initDay = existing?.dayOfWeek ?? selectedDay;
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
      selectedDay = dayOfWeek;
      close();
      render();
    });
  });
}

function renderCourses(root) {
  const s = t();
  const l = lang();
  const c = cal();
  const semesters = store.getActiveSemesters();
  const activeSem = resolveSelectedSemester(semesters);
  const allAttendance = store.getActiveAttendance();
  const rules = store.state.preferences.gradingRules;

  if (!activeSem) {
    root.innerHTML = `
      <div class="card center-empty">
        <h3>${esc(s.coursesNoSemesterTitle)}</h3>
        <p class="muted">${esc(s.coursesNoSemesterDesc)}</p>
        <button class="btn btn-primary" id="c-create-first-sem">${esc(s.coursesCreateFirstSemester)}</button>
      </div>
    `;
    document.getElementById('c-create-first-sem').addEventListener('click', () => openSemesterEditModal(null));
    return;
  }

  const semCourses = store.getActiveCourses().filter((x) => x.semesterId === activeSem.id);
  const nonDroppedCourses = semCourses.filter((x) => x.status !== 'DROPPED');
  let totalPresent = 0;
  let totalAbsent = 0;
  let totalExcused = 0;
  for (const cItem of nonDroppedCourses) {
    const att = evaluateAttendance(allAttendance.filter((r) => r.courseId === cItem.id), rules);
    totalPresent += att.presentCount;
    totalAbsent += att.absentCount;
    totalExcused += att.excusedCount;
  }
  const totalRecorded = totalPresent + totalAbsent + totalExcused;
  const presentPct = totalRecorded > 0 ? Math.round(((totalPresent + totalExcused) * 100) / totalRecorded) : 100;

  const filtered = semCourses.filter((x) => {
    if (courseFilter === 'IN_PROGRESS') return x.status === 'IN_PROGRESS';
    if (courseFilter === 'PASSED') return x.status === 'PASSED';
    if (courseFilter === 'OTHER') return x.status === 'FAILED' || x.status === 'DROPPED';
    return true;
  });

  root.innerHTML = `
    <div class="stack">
      <section class="card card-between">
        <div>
          <div class="row-wrap">
            <strong>${esc(fmtNum(activeSem.title))}</strong>
            ${activeSem.isActive ? `<span class="badge badge-primary">${esc(s.coursesActiveBadge)}</span>` : ''}
          </div>
          <p class="muted small">${esc(formatDate(activeSem.startDate, l, c))} – ${esc(formatDate(activeSem.endDate, l, c))}</p>
        </div>
        <div class="row-wrap">
          <button class="btn btn-tonal" id="c-manage-sems">${esc(s.coursesManageSemesters)}</button>
          <button class="btn btn-primary" id="c-add-course">+ ${esc(s.coursesAddCourse)}</button>
        </div>
      </section>

      ${semesters.length > 1 ? `
        <div class="chip-row">
          ${semesters.map((sem) => `
            <button class="chip ${sem.id === activeSem.id ? 'selected' : ''}" data-csem="${esc(sem.id)}">${esc(fmtNum(sem.title))}</button>
          `).join('')}
        </div>
      ` : ''}

      <section class="card card-between">
        <div class="stack-sm">
          <div class="section-header">
            ${iconBadge('✔️', 'var(--tertiary)')}
            <h4>${esc(s.attendanceOverviewTitle)}</h4>
          </div>
          ${totalRecorded === 0 ? `
            <p class="muted small">${esc(s.attendanceNoRecords)}</p>
          ` : `
            <div class="stat-pills">
              <div class="stat-item"><span class="stat-num tertiary-text">${esc(fmtNum(totalPresent))}</span><span class="muted small">${esc(s.attendancePresent)}</span></div>
              <div class="stat-item"><span class="stat-num error-text">${esc(fmtNum(totalAbsent))}</span><span class="muted small">${esc(s.attendanceAbsent)}</span></div>
              <div class="stat-item"><span class="stat-num primary-text">${esc(fmtNum(totalExcused))}</span><span class="muted small">${esc(s.attendanceExcused)}</span></div>
            </div>
          `}
        </div>
        ${renderCircularRingSvg(presentPct, `${fmtNum(presentPct)}٪`, s.attendancePercentLabel, presentPct >= 80 ? 'var(--tertiary)' : presentPct >= 65 ? '#fbbf24' : 'var(--error)', true)}
      </section>

      <div class="chip-row">
        ${[
          ['ALL', s.coursesFilterAll],
          ['IN_PROGRESS', s.coursesFilterInProgress],
          ['PASSED', s.coursesFilterPassed],
          ['OTHER', s.coursesFilterOther],
        ].map(([f, label]) => `
          <button class="chip ${courseFilter === f ? 'selected' : ''}" data-cfilter="${f}">${esc(label)}</button>
        `).join('')}
      </div>

      ${filtered.length === 0 ? `
        <div class="card center-empty">
          <p class="muted">${esc(s.coursesEmpty)}</p>
        </div>
      ` : `
        <div class="stack-sm">
          ${filtered.map((course) => {
            const accent = courseAccent(course.id);
            const att = evaluateAttendance(allAttendance.filter((r) => r.courseId === course.id), rules);
            const attBadgeClass = att.alertLevel === 'EXCEEDED' ? 'badge-error' : att.alertLevel === 'WARNING' ? 'badge-warn' : 'badge-neutral';
            const absRatio = att.maxAbsences > 0 ? Math.min(100, Math.round((att.absentCount / att.maxAbsences) * 100)) : 0;
            const barColor = att.alertLevel === 'EXCEEDED' ? 'var(--error)' : att.alertLevel === 'WARNING' ? '#fbbf24' : 'var(--tertiary)';
            return `
              <div class="card accent-stripe stack-sm" style="border-inline-start-color:${accent}">
                <div class="card-between">
                  <div>
                    <strong>${esc(fmtNum(course.name))}</strong>
                    <p class="muted small">
                      ${course.code ? `${esc(fmtNum(course.code))} • ` : ''}${esc(fmtNum(course.units))} ${esc(s.gpaUnits)} • ${esc(course.type === 'PRACTICAL' ? s.courseTypePractical : s.courseTypeTheory)}${course.instructor ? ` • ${esc(course.instructor)}` : ''}
                    </p>
                  </div>
                  ${course.finalGrade != null ? `<span class="badge badge-primary">${esc(fmtNum(course.finalGrade))} / ${esc(fmtNum(rules.maxGrade))}</span>` : ''}
                </div>
                <div class="progress-track" style="height:5px"><div class="progress-fill" style="width:${absRatio}%;background:${barColor}"></div></div>
                <div class="row-wrap">
                  <button class="badge ${attBadgeClass} clickable" data-att-course="${esc(course.id)}">
                    ${esc(s.attendanceTitle)}: ${esc(fmtNum(att.absentCount))}/${esc(fmtNum(att.maxAbsences))}
                  </button>
                  ${!course.countInGpa ? `<span class="badge badge-neutral">${esc(s.courseExcludedBadge)}</span>` : ''}
                  <button class="btn btn-ghost" data-edit-course="${esc(course.id)}">${esc(s.actionEdit)}</button>
                  <button class="btn btn-danger-ghost" data-del-course="${esc(course.id)}">${esc(s.actionDelete)}</button>
                </div>
              </div>
            `;
          }).join('')}
        </div>
      `}
    </div>
  `;

  root.querySelectorAll('[data-csem]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectedViewSemesterId = btn.getAttribute('data-csem');
      render();
    });
  });
  document.getElementById('c-manage-sems').addEventListener('click', () => openSemestersListModal(semesters));
  document.getElementById('c-add-course').addEventListener('click', () => openCourseModal(null, activeSem.id, rules.maxGrade));
  root.querySelectorAll('[data-cfilter]').forEach((btn) => {
    btn.addEventListener('click', () => {
      courseFilter = btn.getAttribute('data-cfilter');
      render();
    });
  });
  root.querySelectorAll('[data-att-course]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const course = semCourses.find((x) => x.id === btn.getAttribute('data-att-course'));
      if (course) openAttendanceModal(course);
    });
  });
  root.querySelectorAll('[data-edit-course]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const course = semCourses.find((x) => x.id === btn.getAttribute('data-edit-course'));
      if (course) openCourseModal(course, activeSem.id, rules.maxGrade);
    });
  });
  root.querySelectorAll('[data-del-course]').forEach((btn) => {
    btn.addEventListener('click', () => {
      store.deleteCourse(btn.getAttribute('data-del-course'));
      render();
    });
  });
}

function openSemestersListModal(semesters) {
  const s = t();
  const l = lang();
  const c = cal();
  openModal(`
    <div class="card-between">
      <h3>${esc(s.semesterSheetTitle)}</h3>
      <button class="btn btn-primary" id="m-sem-new">+ ${esc(s.semesterNew)}</button>
    </div>
    <div class="stack-sm">
      ${semesters.map((sem) => `
        <div class="subcard card-between">
          <div>
            <strong>${esc(fmtNum(sem.title))}</strong> ${sem.isActive ? `<span class="badge badge-primary">${esc(s.coursesActiveBadge)}</span>` : ''}
            <p class="muted small">${esc(formatDate(sem.startDate, l, c))} – ${esc(formatDate(sem.endDate, l, c))}</p>
          </div>
          <div class="row-wrap">
            ${!sem.isActive ? `<button class="btn btn-tonal" data-act-sem="${esc(sem.id)}">${esc(s.semesterActivate)}</button>` : ''}
            <button class="btn btn-ghost" data-ed-sem="${esc(sem.id)}">${esc(s.actionEdit)}</button>
            <button class="btn btn-danger-ghost" data-rm-sem="${esc(sem.id)}">${esc(s.actionDelete)}</button>
          </div>
        </div>
      `).join('')}
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" id="m-close">${esc(s.actionClose)}</button>
    </div>
  `, (box, close) => {
    box.querySelector('#m-close').addEventListener('click', close);
    box.querySelector('#m-sem-new').addEventListener('click', () => openSemesterEditModal(null));
    box.querySelectorAll('[data-act-sem]').forEach((btn) => {
      btn.addEventListener('click', () => {
        store.setActiveSemester(btn.getAttribute('data-act-sem'));
        close();
        render();
      });
    });
    box.querySelectorAll('[data-ed-sem]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const target = semesters.find((x) => x.id === btn.getAttribute('data-ed-sem'));
        openSemesterEditModal(target);
      });
    });
    box.querySelectorAll('[data-rm-sem]').forEach((btn) => {
      btn.addEventListener('click', () => {
        store.deleteSemester(btn.getAttribute('data-rm-sem'));
        close();
        render();
      });
    });
  });
}

function openSemesterEditModal(existing) {
  const s = t();
  const now = Date.now();
  const startIso = toIsoDateInputValue(existing?.startDate ?? now);
  const endIso = toIsoDateInputValue(existing?.endDate ?? now + 120 * 86_400_000);

  openModal(`
    <h3>${esc(existing ? s.semesterEdit : s.semesterNew)}</h3>
    <div class="stack-sm">
      <label class="field">
        <span>${esc(s.semesterTitleLabel)}</span>
        <input type="text" id="m-sem-title" value="${esc(existing?.title || '')}" />
      </label>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.semesterStartLabel)}</span>
          <input type="date" id="m-sem-start" value="${esc(startIso)}" />
        </label>
        <label class="field">
          <span>${esc(s.semesterEndLabel)}</span>
          <input type="date" id="m-sem-end" value="${esc(endIso)}" />
        </label>
      </div>
      <label class="checkbox-row">
        <input type="checkbox" id="m-sem-active" ${existing?.isActive !== false ? 'checked' : ''} />
        <span>${esc(s.semesterMakeActive)}</span>
      </label>
      <p id="m-sem-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    box.querySelector('#m-save').addEventListener('click', () => {
      const title = box.querySelector('#m-sem-title').value.trim();
      const startDate = fromIsoDateInputValue(box.querySelector('#m-sem-start').value);
      const endDate = fromIsoDateInputValue(box.querySelector('#m-sem-end').value);
      const makeActive = box.querySelector('#m-sem-active').checked;
      const errEl = box.querySelector('#m-sem-err');

      if (!title) {
        errEl.textContent = s.semesterErrorTitle;
        errEl.classList.remove('hidden');
        return;
      }
      if (startDate == null || endDate == null || endDate < startDate) {
        errEl.textContent = s.semesterErrorDates;
        errEl.classList.remove('hidden');
        return;
      }
      store.upsertSemester({ id: existing?.id || null, title, startDate, endDate, makeActive });
      close();
      render();
    });
  });
}

function openCourseModal(existing, semesterId, maxGrade) {
  const s = t();
  openModal(`
    <h3>${esc(existing ? s.coursesEditCourse : s.coursesAddCourse)}</h3>
    <div class="stack-sm">
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.courseNameLabel)}</span>
          <input type="text" id="m-c-name" value="${esc(existing?.name || '')}" />
        </label>
        <label class="field">
          <span>${esc(s.courseCodeLabel)}</span>
          <input type="text" id="m-c-code" value="${esc(existing?.code || '')}" />
        </label>
      </div>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.courseUnitsLabel)}</span>
          <input type="number" min="1" max="20" id="m-c-units" value="${esc(existing?.units ?? 3)}" />
        </label>
        <label class="field">
          <span>${esc(s.courseTypeLabel)}</span>
          <select id="m-c-type">
            <option value="THEORY" ${existing?.type !== 'PRACTICAL' ? 'selected' : ''}>${esc(s.courseTypeTheory)}</option>
            <option value="PRACTICAL" ${existing?.type === 'PRACTICAL' ? 'selected' : ''}>${esc(s.courseTypePractical)}</option>
          </select>
        </label>
      </div>
      <label class="field">
        <span>${esc(s.courseInstructorLabel)}</span>
        <input type="text" id="m-c-instructor" value="${esc(existing?.instructor || '')}" />
      </label>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.courseStatusLabel)}</span>
          <select id="m-c-status">
            <option value="IN_PROGRESS" ${existing?.status === 'IN_PROGRESS' ? 'selected' : ''}>${esc(s.courseStatusInProgress)}</option>
            <option value="PASSED" ${existing?.status === 'PASSED' ? 'selected' : ''}>${esc(s.courseStatusPassed)}</option>
            <option value="FAILED" ${existing?.status === 'FAILED' ? 'selected' : ''}>${esc(s.courseStatusFailed)}</option>
            <option value="DROPPED" ${existing?.status === 'DROPPED' ? 'selected' : ''}>${esc(s.courseStatusDropped)}</option>
          </select>
        </label>
        <label class="field">
          <span>${esc(s.courseGradeLabel)} (0–${esc(fmtNum(maxGrade))})</span>
          <input type="number" step="0.25" min="0" max="${maxGrade}" id="m-c-grade" value="${existing?.finalGrade ?? ''}" />
        </label>
      </div>
      <label class="checkbox-row">
        <input type="checkbox" id="m-c-gpa" ${existing?.countInGpa !== false ? 'checked' : ''} />
        <span>${esc(s.courseCountInGpa)}</span>
      </label>
      <p id="m-c-err" class="error-text hidden"></p>
      <div class="modal-actions">
        <button class="btn btn-ghost" id="m-cancel">${esc(s.actionCancel)}</button>
        <button class="btn btn-primary" id="m-save">${esc(s.actionSave)}</button>
      </div>
    </div>
  `, (box, close) => {
    box.querySelector('#m-cancel').addEventListener('click', close);
    box.querySelector('#m-save').addEventListener('click', () => {
      const name = box.querySelector('#m-c-name').value.trim();
      const code = box.querySelector('#m-c-code').value.trim();
      const units = Number.parseInt(normalizeDigits(box.querySelector('#m-c-units').value), 10);
      const type = box.querySelector('#m-c-type').value;
      const instructor = box.querySelector('#m-c-instructor').value.trim();
      const status = box.querySelector('#m-c-status').value;
      const gradeRaw = normalizeDigits(box.querySelector('#m-c-grade').value.trim());
      const finalGrade = gradeRaw === '' ? null : Number.parseFloat(gradeRaw);
      const countInGpa = box.querySelector('#m-c-gpa').checked;
      const errEl = box.querySelector('#m-c-err');

      if (!name || !Number.isInteger(units) || units <= 0 || (finalGrade != null && (!Number.isFinite(finalGrade) || finalGrade < 0 || finalGrade > maxGrade))) {
        errEl.textContent = s.settingsRulesError;
        errEl.classList.remove('hidden');
        return;
      }

      store.upsertCourse({
        id: existing?.id || null,
        semesterId: existing?.semesterId || semesterId,
        code,
        name,
        units,
        type,
        instructor,
        status,
        finalGrade,
        countInGpa,
      });
      close();
      render();
    });
  });
}

function openAttendanceModal(course) {
  const s = t();
  const l = lang();
  const c = cal();
  const rules = store.state.preferences.gradingRules;

  const paint = () => {
    const records = store.getActiveAttendance().filter((r) => r.courseId === course.id).sort((a, b) => b.date - a.date);
    const summary = evaluateAttendance(records, rules);
    const alertText = summary.alertLevel === 'EXCEEDED'
      ? s.attendanceExceeded
      : summary.alertLevel === 'WARNING'
        ? s.attendanceWarning
        : s.attendanceSafe;

    openModal(`
      <h3>${esc(s.attendanceTitle)} — ${esc(fmtNum(course.name))}</h3>
      <div class="stack-sm">
        <div class="${summary.alertLevel === 'EXCEEDED' ? 'alert-error' : summary.alertLevel === 'WARNING' ? 'alert-warn' : 'subcard'}">
          <strong>${esc(alertText)}</strong>
          <p class="small">${esc(fmtNum(`${summary.absentCount}/${summary.maxAbsences}`))} • ${esc(s.attendancePresent)}: ${esc(fmtNum(summary.presentCount))} • ${esc(s.attendanceExcused)}: ${esc(fmtNum(summary.excusedCount))}</p>
        </div>
        <label class="field">
          <span>${esc(s.attendanceDateLabel)}</span>
          <input type="date" id="m-att-date" value="${esc(toIsoDateInputValue(Date.now()))}" />
        </label>
        <div class="row-wrap">
          <button class="btn btn-tonal" data-att-log="PRESENT">${esc(s.attendancePresent)}</button>
          <button class="btn btn-danger" data-att-log="ABSENT">${esc(s.attendanceAbsent)}</button>
          <button class="btn btn-ghost" data-att-log="EXCUSED">${esc(s.attendanceExcused)}</button>
        </div>
        <div class="stack-sm max-scroll">
          ${records.length === 0 ? `<p class="muted small">${esc(s.attendanceEmpty)}</p>` : records.map((rec) => `
            <div class="subcard card-between">
              <span>${esc(formatDate(rec.date, l, c))} — <strong>${esc(rec.status === 'ABSENT' ? s.attendanceAbsent : rec.status === 'EXCUSED' ? s.attendanceExcused : s.attendancePresent)}</strong></span>
              <button class="btn btn-danger-ghost" data-del-att="${esc(rec.id)}">${esc(s.actionDelete)}</button>
            </div>
          `).join('')}
        </div>
        <div class="modal-actions">
          <button class="btn btn-ghost" id="m-close">${esc(s.actionClose)}</button>
        </div>
      </div>
    `, (box, close) => {
      box.querySelector('#m-close').addEventListener('click', () => {
        close();
        render();
      });
      box.querySelectorAll('[data-att-log]').forEach((btn) => {
        btn.addEventListener('click', () => {
          const dateVal = fromIsoDateInputValue(box.querySelector('#m-att-date').value) ?? Date.now();
          store.recordAttendance({ courseId: course.id, date: dateVal, status: btn.getAttribute('data-att-log') });
          paint();
        });
      });
      box.querySelectorAll('[data-del-att]').forEach((btn) => {
        btn.addEventListener('click', () => {
          store.deleteAttendance(btn.getAttribute('data-del-att'));
          paint();
        });
      });
    });
  };
  paint();
}

function renderGpa(root) {
  const s = t();
  const l = lang();
  const semesters = store.getActiveSemesters();
  const activeSem = resolveSelectedSemester(semesters);
  const allCourses = store.getActiveCourses();
  const rules = store.state.preferences.gradingRules;

  const overview = calculateGpaOverview({
    semesters,
    allCourses,
    selectedSemesterId: activeSem?.id || null,
    gradingRules: rules,
    hypotheticalGradesByCourseId: whatIfGrades,
  });

  const trendPoints = buildTrendPoints(semesters, allCourses, rules, activeSem?.id || null, whatIfGrades);
  const peakGpa = trendPoints.length > 0 ? Math.max(...trendPoints.map((p) => p.gpa)) : null;

  const semCoursesAll = activeSem ? allCourses.filter((c) => c.semesterId === activeSem.id) : [];
  const inProgress = semCoursesAll.filter((c) => c.status === 'IN_PROGRESS' && c.countInGpa && c.units > 0);

  const fmtGpa = (val) => (val == null ? '--.--' : fmtNum(val.toFixed(2)));

  root.innerHTML = `
    <div class="stack">
      ${semesters.length > 1 ? `
        <div class="chip-row">
          ${semesters.map((sem) => `
            <button class="chip ${sem.id === activeSem?.id ? 'selected' : ''}" data-gpasem="${esc(sem.id)}">${esc(fmtNum(sem.title))}</button>
          `).join('')}
        </div>
      ` : ''}

      <div class="grid-2">
        <section class="card">
          <p class="muted small">${esc(s.gpaSemesterLabel)}</p>
          <p class="gpa-big">${esc(fmtGpa(overview.officialSemester.gpa))}</p>
          <p class="muted small">${esc(fmtNum(overview.officialSemester.gradedUnits))} ${esc(s.gpaUnits)}</p>
        </section>
        <section class="card">
          <p class="muted small">${esc(s.gpaCumulativeLabel)}</p>
          <p class="gpa-big tertiary-text">${esc(fmtGpa(overview.officialCumulative.gpa))}</p>
          <p class="muted small">${esc(fmtNum(overview.officialCumulative.gradedUnits))} ${esc(s.gpaUnits)}</p>
        </section>
      </div>

      ${overview.officialSemester.isProbation ? `
        <div class="alert-error"><strong>${esc(s.gpaProbationAlert)}</strong></div>
      ` : ''}

      <p class="muted small">${esc(rules.repeatedCoursePolicy === 'BEST' ? s.gpaPolicyBest : s.gpaPolicyLatest)}</p>

      <section class="card stack-sm">
        <div class="card-between">
          <div class="section-header">
            ${iconBadge('📈', 'var(--tertiary)')}
            <h3>${esc(s.gpaTrendTitle)}</h3>
          </div>
          <span id="gpa-trend-peak-badge" class="badge badge-tertiary ${peakGpa == null ? 'hidden' : ''}">${peakGpa != null ? esc(fmtNum(tpl(s.gpaTrendPeak, { v: peakGpa.toFixed(2) }))) : ''}</span>
        </div>
        <div id="gpa-trend-container">
          ${trendPoints.length === 0
            ? `<p class="muted small">${esc(s.gpaTrendEmpty)}</p>`
            : renderGpaTrendSvg(trendPoints, rules.maxGrade, rules.probationThreshold, l)}
        </div>
      </section>

      <section class="card stack-sm">
        <div class="card-between">
          <div class="section-header">
            ${iconBadge('🎛️', 'var(--primary)')}
            <h3>${esc(s.gpaWhatIfTitle)}</h3>
          </div>
          <button class="btn btn-ghost" id="gpa-reset-sim">${esc(s.gpaWhatIfReset)}</button>
        </div>
        <p class="muted small">${esc(s.gpaWhatIfDesc)}</p>
        <div class="row-wrap">
          <span class="badge badge-primary">${esc(s.gpaPredictedSemester)}: <strong id="gpa-pred-sem">${esc(fmtGpa(overview.predictedSemester.gpa))}</strong></span>
          <span class="badge badge-tertiary">${esc(s.gpaPredictedCumulative)}: <strong id="gpa-pred-cum">${esc(fmtGpa(overview.predictedCumulative.gpa))}</strong></span>
        </div>

        ${inProgress.length === 0 ? `
          <p class="muted">${esc(s.gpaWhatIfEmpty)}</p>
        ` : inProgress.map((c) => {
          const val = whatIfGrades[c.id] ?? rules.passingGrade;
          const impact = overview.semesterImpactByCourseId[c.id];
          const impactStr = impact == null ? '' : ` • ${s.gpaImpact}: ${impact >= 0 ? '+' : ''}${fmtNum(impact.toFixed(2))}`;
          return `
            <div class="subcard stack-sm">
              <div class="card-between">
                <strong>${esc(fmtNum(c.name))} (${esc(fmtNum(c.units))} ${esc(s.gpaUnits)})</strong>
                <span class="primary-text strong" id="sim-val-${esc(c.id)}">${esc(fmtNum(Number(val).toFixed(2)))} / ${esc(fmtNum(rules.maxGrade))}${esc(impactStr)}</span>
              </div>
              <input type="range" min="0" max="${rules.maxGrade}" step="0.25" value="${val}" data-sim-course="${esc(c.id)}" />
            </div>
          `;
        }).join('')}
      </section>

      <section class="card stack-sm">
        <div class="section-header">
          ${iconBadge('🎯', 'var(--secondary)')}
          <h3>${esc(s.gpaTargetTitle)}</h3>
        </div>
        <p class="muted small">${esc(s.gpaTargetDesc)}</p>
        <div class="chip-row">
          ${[rules.probationThreshold, 15, 17, 18.5].filter((v, idx, arr) => v <= rules.maxGrade && arr.indexOf(v) === idx).map((preset) => `
            <button class="chip" data-target-preset="${preset}">${esc(fmtNum(preset))}</button>
          `).join('')}
        </div>
        <label class="field">
          <span>${esc(s.gpaTargetInputLabel)} (0–${esc(fmtNum(rules.maxGrade))})</span>
          <input type="text" inputmode="decimal" id="gpa-target-input" value="${esc(targetGpaInput)}" placeholder="17" />
        </label>
        <div id="gpa-target-result"></div>
      </section>

      ${semCoursesAll.length > 0 ? `
        <section class="card stack-sm">
          <div class="section-header">
            ${iconBadge('📚', 'var(--primary)')}
            <h3>${esc(s.gpaBreakdownTitle)}</h3>
          </div>
          <div class="stack-sm">
            ${semCoursesAll.map((c) => {
              const eff = c.status === 'IN_PROGRESS' ? whatIfGrades[c.id] : c.finalGrade;
              const impact = overview.semesterImpactByCourseId[c.id];
              const gradeTxt = eff != null ? `${fmtNum(Number(eff).toFixed(2))} / ${fmtNum(rules.maxGrade)}` : s.gpaBreakdownNoGrade;
              return `
                <div class="subcard accent-stripe card-between" style="border-inline-start-color:${courseAccent(c.id)}">
                  <div>
                    <strong>${esc(fmtNum(c.name))}</strong>
                    <p class="muted small">${esc(fmtNum(c.units))} ${esc(s.gpaUnits)}${!c.countInGpa ? ` • ${esc(s.courseExcludedBadge)}` : ''}${impact != null ? ` • ${esc(s.gpaImpact)}: ${impact >= 0 ? '+' : ''}${esc(fmtNum(impact.toFixed(2)))}` : ''}</p>
                  </div>
                  <span class="badge ${eff != null ? 'badge-primary' : 'badge-neutral'}">${esc(gradeTxt)}</span>
                </div>
              `;
            }).join('')}
          </div>
        </section>
      ` : ''}
    </div>
  `;

  root.querySelectorAll('[data-gpasem]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectedViewSemesterId = btn.getAttribute('data-gpasem');
      render();
    });
  });

  const semCourses = activeSem ? allCourses.filter((c) => c.semesterId === activeSem.id) : [];
  const updateTargetBox = () => {
    const box = document.getElementById('gpa-target-result');
    const trimmed = String(targetGpaInput || '').trim();
    if (!trimmed) {
      box.innerHTML = '';
      return;
    }
    const parsed = Number.parseFloat(normalizeDigits(trimmed).replace(/[٫،]/g, '.'));
    const res = Number.isFinite(parsed)
      ? calculateTargetSemesterGpa(semCourses, parsed, rules)
      : { status: 'INVALID_TARGET' };
    if (res.status === 'ACHIEVABLE') {
      box.innerHTML = `<div class="alert-info"><strong>${esc(s.gpaTargetNeed)} ${esc(fmtNum(res.requiredAverageGrade.toFixed(2)))} / ${esc(fmtNum(rules.maxGrade))}</strong> (${esc(fmtNum(res.remainingUnits))} ${esc(s.gpaUnits)} • ${esc(s.gpaTargetMaxPossible)} ${esc(fmtNum(res.maxAchievableGpa.toFixed(2)))})</div>`;
    } else if (res.status === 'ALREADY_ACHIEVED') {
      box.innerHTML = `<div class="alert-info"><strong>${esc(s.gpaTargetAlreadyMet)}</strong> (${esc(s.gpaTargetMaxPossible)} ${esc(fmtNum(res.maxAchievableGpa.toFixed(2)))})</div>`;
    } else if (res.status === 'UNACHIEVABLE') {
      box.innerHTML = `<div class="alert-error"><strong>${esc(s.gpaTargetUnreachable)}</strong> (${esc(fmtNum(res.requiredAverageGrade.toFixed(2)))} • ${esc(s.gpaTargetMaxPossible)} ${esc(fmtNum(res.maxAchievableGpa.toFixed(2)))})</div>`;
    } else if (res.status === 'NO_REMAINING_COURSES') {
      box.innerHTML = `<div class="subcard"><span class="muted small">${esc(s.gpaTargetNoRemaining)}</span></div>`;
    } else {
      box.innerHTML = `<div class="alert-error"><span class="small">${esc(s.gpaTargetInvalid)}</span></div>`;
    }
  };
  updateTargetBox();

  document.getElementById('gpa-target-input').addEventListener('input', (ev) => {
    targetGpaInput = ev.target.value;
    updateTargetBox();
  });
  root.querySelectorAll('[data-target-preset]').forEach((btn) => {
    btn.addEventListener('click', () => {
      targetGpaInput = btn.getAttribute('data-target-preset');
      document.getElementById('gpa-target-input').value = targetGpaInput;
      updateTargetBox();
    });
  });

  document.getElementById('gpa-reset-sim').addEventListener('click', () => {
    whatIfGrades = {};
    render();
  });

  root.querySelectorAll('[data-sim-course]').forEach((slider) => {
    slider.addEventListener('input', () => {
      const courseId = slider.getAttribute('data-sim-course');
      whatIfGrades[courseId] = Number.parseFloat(slider.value);
      const updated = calculateGpaOverview({
        semesters,
        allCourses,
        selectedSemesterId: activeSem?.id || null,
        gradingRules: rules,
        hypotheticalGradesByCourseId: whatIfGrades,
      });
      document.getElementById('gpa-pred-sem').textContent = updated.predictedSemester.gpa == null ? '--.--' : fmtNum(updated.predictedSemester.gpa.toFixed(2));
      document.getElementById('gpa-pred-cum').textContent = updated.predictedCumulative.gpa == null ? '--.--' : fmtNum(updated.predictedCumulative.gpa.toFixed(2));
      const impact = updated.semesterImpactByCourseId[courseId];
      const impactStr = impact == null ? '' : ` • ${s.gpaImpact}: ${impact >= 0 ? '+' : ''}${fmtNum(impact.toFixed(2))}`;
      document.getElementById(`sim-val-${courseId}`).textContent = `${fmtNum(Number(whatIfGrades[courseId]).toFixed(2))} / ${fmtNum(rules.maxGrade)}${impactStr}`;

      const nextPoints = buildTrendPoints(semesters, allCourses, rules, activeSem?.id || null, whatIfGrades);
      const peakBadge = document.getElementById('gpa-trend-peak-badge');
      const trendBox = document.getElementById('gpa-trend-container');
      if (nextPoints.length > 0) {
        const nextPeak = Math.max(...nextPoints.map((p) => p.gpa));
        peakBadge.textContent = fmtNum(tpl(s.gpaTrendPeak, { v: nextPeak.toFixed(2) }));
        peakBadge.classList.remove('hidden');
        trendBox.innerHTML = renderGpaTrendSvg(nextPoints, rules.maxGrade, rules.probationThreshold, l);
      }
    });
  });
}

function renderCalendar(root) {
  const s = t();
  root.innerHTML = `
    <div class="stack">
      <div class="chip-row">
        <button class="chip ${calendarTab === 'EXAMS' ? 'selected' : ''}" data-cal-tab="EXAMS">${esc(s.tabExams)}</button>
        <button class="chip ${calendarTab === 'TASKS' ? 'selected' : ''}" data-cal-tab="TASKS">${esc(s.tabTasks)}</button>
        <button class="chip ${calendarTab === 'NOTES' ? 'selected' : ''}" data-cal-tab="NOTES">${esc(s.tabNotes)}</button>
      </div>
      <div id="calendar-tab-body"></div>
    </div>
  `;
  root.querySelectorAll('[data-cal-tab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      calendarTab = btn.getAttribute('data-cal-tab');
      render();
    });
  });

  const body = document.getElementById('calendar-tab-body');
  if (calendarTab === 'EXAMS') renderExamsTab(body);
  else if (calendarTab === 'TASKS') renderTasksTab(body);
  else renderNotesTab(body);
}

function renderExamsTab(container) {
  const s = t();
  const l = lang();
  const c = cal();
  const courses = store.getActiveCourses();
  const courseMap = new Map(courses.map((x) => [x.id, x]));
  const nowDay = startOfDayMillis(Date.now());
  const allExams = store.getActiveAssessments().filter((e) => courseMap.has(e.courseId));

  const visible = allExams.filter((e) => {
    if (examFilter === 'UPCOMING') return e.date >= nowDay;
    if (examFilter === 'GRADED') return e.score != null;
    return true;
  }).sort((a, b) => a.date - b.date || a.startTime - b.startTime);

  container.innerHTML = `
    <div class="stack-sm">
      <div class="card-between">
        <div class="chip-row">
          <button class="chip ${examFilter === 'ALL' ? 'selected' : ''}" data-ef="ALL">${esc(s.examFilterAll)}</button>
          <button class="chip ${examFilter === 'UPCOMING' ? 'selected' : ''}" data-ef="UPCOMING">${esc(s.examFilterUpcoming)}</button>
          <button class="chip ${examFilter === 'GRADED' ? 'selected' : ''}" data-ef="GRADED">${esc(s.examFilterGraded)}</button>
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
      examFilter = btn.getAttribute('data-ef');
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

function openExamModal(existing, courses) {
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
      const errEl = box.querySelector('#m-ex-err');

      if (!title || date == null || startTime == null || !Number.isFinite(maxScore) || maxScore <= 0 || (score != null && (score < 0 || score > maxScore))) {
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
        weight: existing?.weight ?? 0,
      });
      close();
      render();
    });
  });
}

function renderTasksTab(container) {
  const s = t();
  const l = lang();
  const c = cal();
  const courses = store.getActiveCourses();
  const courseMap = new Map(courses.map((x) => [x.id, x]));
  const allTasks = store.getActiveTasks();

  const visible = allTasks.filter((tk) => {
    if (taskFilter === 'PENDING') return !tk.isDone;
    if (taskFilter === 'DONE') return tk.isDone;
    return true;
  }).sort((a, b) => (a.deadline ?? Number.MAX_SAFE_INTEGER) - (b.deadline ?? Number.MAX_SAFE_INTEGER));

  container.innerHTML = `
    <div class="stack-sm">
      <div class="card-between">
        <div class="chip-row">
          <button class="chip ${taskFilter === 'ALL' ? 'selected' : ''}" data-tf="ALL">${esc(s.taskFilterAll)}</button>
          <button class="chip ${taskFilter === 'PENDING' ? 'selected' : ''}" data-tf="PENDING">${esc(s.taskFilterPending)}</button>
          <button class="chip ${taskFilter === 'DONE' ? 'selected' : ''}" data-tf="DONE">${esc(s.taskFilterDone)}</button>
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
      taskFilter = btn.getAttribute('data-tf');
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

function openTaskModal(existing, courses) {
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

function renderNotesTab(container) {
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
        <input type="search" id="notes-search-input" class="search-box" value="${esc(noteSearchQuery)}" placeholder="${esc(s.notesSearchPlaceholder)}" aria-label="${esc(s.notesSearchPlaceholder)}" />
      ` : ''}
      <div id="notes-list-container" class="stack-sm"></div>
    </div>
  `;

  const paintNotes = () => {
    const q = noteSearchQuery.trim().toLowerCase();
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
    noteSearchQuery = ev.target.value;
    paintNotes();
  });
  document.getElementById('cal-add-note').addEventListener('click', () => openNoteModal(null, courses));
}

async function openStoredAttachment(id) {
  const data = await attachments.load(id);
  if (!data) return;
  const a = document.createElement('a');
  a.href = data.dataUrl;
  a.download = data.name;
  a.click();
}

function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}

function openNoteModal(existing, courses) {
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

function renderSettings(root) {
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
        ${settingsFeedback ? `<p class="${settingsFeedback.error ? 'error-text' : 'primary-text'} small">${esc(settingsFeedback.text)}</p>` : ''}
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
          ${iconBadge('💾', 'var(--tertiary)')}
          <h3>${esc(s.settingsBackup)}</h3>
        </div>
        <p class="muted small">${esc(s.settingsBackupDesc)}</p>
        <p class="primary-text small strong">${esc(lastBackupText)}</p>
        ${backupFeedback ? `<p class="${backupFeedback.error ? 'error-text' : 'primary-text'} small">${esc(backupFeedback.text)}</p>` : ''}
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
      settingsFeedback = null;
      backupFeedback = null;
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
    settingsFeedback = res.ok
      ? { error: false, text: s.settingsRulesSaved }
      : { error: true, text: s.settingsRulesError };
    render();
  });

  document.getElementById('r-reset').addEventListener('click', () => {
    store.resetGradingRules();
    settingsFeedback = { error: false, text: s.settingsRulesReset };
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
    backupFeedback = { error: false, text: s.settingsExportSuccess };
    render();
  });

  document.getElementById('b-import-file').addEventListener('change', async (ev) => {
    const file = ev.target.files?.[0];
    if (!file) return;
    const raw = await file.text();
    const inspection = store.inspectBackupJson(raw);
    if (!inspection.valid) {
      backupFeedback = { error: true, text: s.settingsBackupError };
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
        whatIfGrades = {};
        backupFeedback = { error: false, text: s.settingsRestoreSuccess };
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

// Service worker update flow: never reload silently. When a new worker is waiting,
// show a banner; the reload happens only after the user presses the button.
function showUpdateBanner(worker) {
  const banner = document.getElementById('update-banner');
  document.getElementById('update-banner-text').textContent = t().updateAvailable;
  const btn = document.getElementById('update-banner-btn');
  btn.textContent = t().updateNow;
  btn.onclick = () => worker.postMessage({ type: 'SKIP_WAITING' });
  banner.classList.remove('hidden');
}

function setupServiceWorker() {
  // Reload exactly once, after the new worker has taken control.
  let reloading = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (reloading) return;
    reloading = true;
    window.location.reload();
  });

  navigator.serviceWorker
    .register('./sw.js', { updateViaCache: 'none' })
    .then((reg) => {
      const trackWaiting = (worker) => {
        if (worker && navigator.serviceWorker.controller) showUpdateBanner(worker);
      };
      if (reg.waiting) trackWaiting(reg.waiting);
      reg.addEventListener('updatefound', () => {
        const worker = reg.installing;
        if (!worker) return;
        worker.addEventListener('statechange', () => {
          if (worker.state === 'installed') trackWaiting(reg.waiting || worker);
        });
      });
      // Check for a newer sw.js / version.js on every app start.
      reg.update().catch(() => {});
    })
    .catch(() => {});
}

// ---------- Task reminders ----------
const ANNOUNCED_KEY = 'unimate_web_announced_reminders';

function reminderPermissionSupported() {
  return typeof window.Notification !== 'undefined';
}

function reminderStatusText(s) {
  if (!reminderPermissionSupported()) return s.reminderUnsupportedText;
  if (Notification.permission === 'granted') return s.reminderEnabledText;
  if (Notification.permission === 'denied') return s.reminderDeniedText;
  return s.reminderNotSetText;
}

function loadAnnouncedReminders() {
  try {
    return new Set(JSON.parse(localStorage.getItem(ANNOUNCED_KEY) || '[]'));
  } catch {
    return new Set();
  }
}

function saveAnnouncedReminders(set) {
  localStorage.setItem(ANNOUNCED_KEY, JSON.stringify([...set].slice(-500)));
}

async function deliverReminder(task) {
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

async function checkReminders() {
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

function showToast(text) {
  const toast = document.getElementById('toast');
  toast.textContent = text;
  toast.classList.remove('hidden');
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => toast.classList.add('hidden'), 8000);
}

function startReminderLoop() {
  checkReminders();
  setInterval(checkReminders, 30000);
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) checkReminders();
  });
}

async function shareErrorReports() {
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

function initShell() {
  document.querySelectorAll('[data-nav-route]').forEach((btn) => {
    btn.addEventListener('click', () => navigate(btn.getAttribute('data-nav-route')));
  });
  document.getElementById('topbar-settings-btn').addEventListener('click', () => navigate('settings'));
  document.getElementById('topbar-back-btn').addEventListener('click', () => navigate('dashboard'));
  document.getElementById('modal-backdrop').addEventListener('click', (e) => {
    if (e.target.id === 'modal-backdrop') closeModal();
  });

  const installBtn = document.getElementById('install-pwa-btn');
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    render();
  });
  installBtn.addEventListener('click', async () => {
    if (!deferredInstallPrompt) return;
    deferredInstallPrompt.prompt();
    await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null;
    render();
  });

  if (window.matchMedia) {
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
      if (store.state.preferences.themeMode === 'SYSTEM') render();
    });
  }

  if ('serviceWorker' in navigator) {
    setupServiceWorker();
  }

  startReminderLoop();
  render();
  migrateInlineAttachments().then(() => render()).catch(() => {});
}

initShell();
