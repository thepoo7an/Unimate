import { calculateSemesterGpa } from '../domain.js';
import { formatDigits } from '../jalali.js';
import { esc } from './format.js';

export function renderCircularRingSvg(percent, valueText, subText, strokeColor = 'var(--tertiary)', large = false) {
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

export function buildTrendPoints(semesters, allCourses, rules, selectedSemesterId, hypotheticalGrades) {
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

export function renderGpaTrendSvg(points, maxGrade, probationThreshold, l) {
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

export function probThresholdYData(probY, padTop, chartH, padX, w) {
  return { probY, padTop, chartH, padX, w };
}

export function probThresholdLine({ probY, padTop, chartH, padX, w }) {
  if (probY < padTop || probY > padTop + chartH) return '';
  return `<line x1="${padX}" y1="${probY.toFixed(1)}" x2="${w - padX}" y2="${probY.toFixed(1)}" stroke="var(--error)" stroke-opacity="0.6" stroke-dasharray="4 4" stroke-width="1.2" />`;
}
