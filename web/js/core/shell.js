import { formatDate } from '../jalali.js';
import { applyThemeAndLocale, cal, lang, t } from './format.js';
import { store, ui } from './state.js';
import { renderCalendar } from '../screens/calendar.js';
import { renderCourses } from '../screens/courses.js';
import { renderDashboard } from '../screens/dashboard.js';
import { renderGpa } from '../screens/gpa.js';
import { renderSettings } from '../screens/settings.js';
import { renderTimetable } from '../screens/timetable.js';

export function navigate(route) {
  ui.currentRoute = route;
  render();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

export function openModal(html, onBind) {
  const backdrop = document.getElementById('modal-backdrop');
  const body = document.getElementById('modal-content');
  body.innerHTML = html;
  backdrop.classList.remove('hidden');
  onBind?.(body, closeModal);
}

export function closeModal() {
  const backdrop = document.getElementById('modal-backdrop');
  backdrop.classList.add('hidden');
  document.getElementById('modal-content').innerHTML = '';
}

export function render() {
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
  document.getElementById('topbar-title').textContent = titles[ui.currentRoute] || s.appName;
  const subtitleEl = document.getElementById('topbar-subtitle');
  if (ui.currentRoute === 'dashboard') {
    subtitleEl.textContent = formatDate(Date.now(), l, c);
    subtitleEl.classList.remove('hidden');
  } else {
    subtitleEl.classList.add('hidden');
  }
  document.getElementById('offline-badge').textContent = s.badgeOffline;

  const installBtn = document.getElementById('install-pwa-btn');
  if (ui.deferredInstallPrompt) {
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
    btn.classList.toggle('active', route === ui.currentRoute);
    const labelSpan = btn.querySelector('.nav-label');
    if (labelSpan) {
      const pair = navItems.find(([r]) => r === route);
      labelSpan.textContent = pair ? pair[1] : s.navSettings;
    }
  });

  const backBtn = document.getElementById('topbar-back-btn');
  const settingsBtn = document.getElementById('topbar-settings-btn');
  if (ui.currentRoute === 'settings') {
    backBtn.classList.remove('hidden');
    settingsBtn.classList.add('hidden');
  } else {
    backBtn.classList.add('hidden');
    settingsBtn.classList.remove('hidden');
  }

  const main = document.getElementById('main-view');
  if (ui.currentRoute === 'dashboard') renderDashboard(main);
  else if (ui.currentRoute === 'timetable') renderTimetable(main);
  else if (ui.currentRoute === 'courses') renderCourses(main);
  else if (ui.currentRoute === 'gpa') renderGpa(main);
  else if (ui.currentRoute === 'calendar') renderCalendar(main);
  else if (ui.currentRoute === 'settings') renderSettings(main);
}
