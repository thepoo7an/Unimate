import { STRINGS } from '../i18n.js';
import { formatDigits } from '../jalali.js';
import { store, ui } from './state.js';

export function resolveSelectedSemester(semesters) {
  return semesters.find((s) => s.id === ui.selectedViewSemesterId)
    || semesters.find((s) => s.isActive)
    || semesters[0]
    || null;
}

export const ACCENT_PALETTE_DARK = ['#38bdf8', '#818cf8', '#34d399', '#fbbf24', '#c084fc', '#fb7185'];

export const ACCENT_PALETTE_LIGHT = ['#0284c7', '#4f46e5', '#059669', '#d97706', '#9333ea', '#e11d48'];

export function isDarkTheme() {
  return document.documentElement.dataset.theme !== 'light';
}

export function courseAccent(key) {
  const str = String(key || 'default');
  let hash = 0;
  for (let i = 0; i < str.length; i += 1) {
    hash = ((hash << 5) - hash + str.charCodeAt(i)) | 0;
  }
  const palette = isDarkTheme() ? ACCENT_PALETTE_DARK : ACCENT_PALETTE_LIGHT;
  return palette[Math.abs(hash) % palette.length];
}

export function tpl(template, vars) {
  return String(template || '').replace(/\{(\w+)\}/g, (_, k) => (vars[k] != null ? String(vars[k]) : ''));
}

export function timeGreeting(s) {
  const hour = new Date().getHours();
  if (hour >= 5 && hour < 12) return s.greetingMorning;
  if (hour >= 12 && hour < 17) return s.greetingAfternoon;
  if (hour >= 17 && hour < 21) return s.greetingEvening;
  return s.greetingNight;
}

export function iconBadge(symbol, color, bgAlpha = '0.16') {
  return `<span class="icon-badge" style="color:${color};background:var(--surface-container-high);background:color-mix(in srgb, ${color} ${Math.round(Number(bgAlpha) * 100)}%, transparent)" aria-hidden="true">${symbol}</span>`;
}

export function esc(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function t() {
  return STRINGS[store.state.preferences.language] || STRINGS.PERSIAN;
}

export function lang() {
  return store.state.preferences.language || 'PERSIAN';
}

export function cal() {
  return store.state.preferences.calendarType || 'JALALI';
}

export function fmtNum(n) {
  return formatDigits(n, lang());
}

export function fmtTimeInput(minutes) {
  const clamped = Math.max(0, Math.min(1439, Math.trunc(minutes || 0)));
  const hh = String(Math.floor(clamped / 60)).padStart(2, '0');
  const mm = String(clamped % 60).padStart(2, '0');
  return `${hh}:${mm}`;
}

export function parseTimeInput(str) {
  const parts = String(str || '').split(':').map(Number);
  if (parts.length !== 2 || parts.some((x) => !Number.isInteger(x))) return null;
  const [h, m] = parts;
  if (h < 0 || h > 23 || m < 0 || m > 59) return null;
  return h * 60 + m;
}

export function applyThemeAndLocale() {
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
