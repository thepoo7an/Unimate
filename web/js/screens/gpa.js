import { calculateGpaOverview, calculateTargetSemesterGpa } from '../domain.js';
import { requiredScoreForTarget } from '../planning.js';
import { normalizeDigits } from '../jalali.js';
import { buildTrendPoints, renderGpaTrendSvg } from '../core/charts.js';
import { courseAccent, esc, fmtNum, iconBadge, lang, resolveSelectedSemester, t, tpl } from '../core/format.js';
import { render } from '../core/shell.js';
import { store, ui } from '../core/state.js';

function renderGradeNeedCard(s) {
  const courses = store.getActiveCourses();
  if (courses.length === 0) return '';
  return `
    <section class="card stack-sm" id="grade-need-card">
      <div class="section-header"><h3>${esc(s.gradeNeedTitle)}</h3></div>
      <p class="muted small">${esc(s.gradeNeedDesc)}</p>
      <div class="grid-2">
        <label class="field">
          <span>${esc(s.gradeNeedCourse)}</span>
          <select id="gn-course">${courses.map((c) => `<option value="${esc(c.id)}">${esc(c.name)}</option>`).join('')}</select>
        </label>
        <label class="field">
          <span>${esc(s.gradeNeedTarget)}</span>
          <input type="number" id="gn-target" min="0" step="0.25" />
        </label>
      </div>
      <div class="row-wrap"><button class="btn btn-primary" id="gn-calc">${esc(s.gradeNeedCompute)}</button></div>
      <div id="gn-result"></div>
    </section>`;
}

function gradeNeedText(s, courseId, targetGrade, rules) {
  const assessments = store.getActiveAssessments()
    .filter((a) => a.courseId === courseId)
    .map((a) => ({ score: a.score, maxScore: a.maxScore, weight: a.weight }));
  const res = requiredScoreForTarget({ assessments, targetGrade, maxGrade: rules.maxGrade });
  switch (res.status) {
    case 'OK':
      return tpl(s.gradeNeedOk, {
        t: fmtNum(targetGrade),
        r: fmtNum(res.requiredOnMaxGrade.toFixed(2)),
        m: fmtNum(rules.maxGrade),
        p: fmtNum(res.requiredPercent.toFixed(0)),
      });
    case 'NO_WEIGHTS': return s.gradeNeedNoWeights;
    case 'WEIGHTS_NOT_100': return tpl(s.gradeNeedNotHundred, { w: fmtNum(res.weightSum) });
    case 'NO_REMAINING': return s.gradeNeedNoRemaining;
    case 'UNREACHABLE': return tpl(s.gradeNeedUnreachable, { m: fmtNum(res.maxPossible.toFixed(2)) });
    case 'ALREADY_REACHED': return s.gradeNeedReached;
    default: return s.gradeNeedInvalid;
  }
}

function bindGradeNeed(root, s) {
  const btn = root.querySelector('#gn-calc');
  if (!btn) return;
  btn.addEventListener('click', () => {
    const courseId = root.querySelector('#gn-course').value;
    const target = Number.parseFloat(normalizeDigits(root.querySelector('#gn-target').value.trim()));
    const out = root.querySelector('#gn-result');
    const rules = store.state.preferences.gradingRules;
    const text = Number.isFinite(target) && target >= 0
      ? gradeNeedText(s, courseId, target, rules)
      : s.gradeNeedInvalid;
    out.innerHTML = `<div class="alert-info">${esc(text)}</div>`;
  });
}

export function renderGpa(root) {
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
    hypotheticalGradesByCourseId: ui.whatIfGrades,
  });

  const trendPoints = buildTrendPoints(semesters, allCourses, rules, activeSem?.id || null, ui.whatIfGrades);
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
          const val = ui.whatIfGrades[c.id] ?? rules.passingGrade;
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
          <input type="text" inputmode="decimal" id="gpa-target-input" value="${esc(ui.targetGpaInput)}" placeholder="17" />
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
              const eff = c.status === 'IN_PROGRESS' ? ui.whatIfGrades[c.id] : c.finalGrade;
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
      ${renderGradeNeedCard(s)}
    </div>
  `;

  bindGradeNeed(root, s);
  root.querySelectorAll('[data-gpasem]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.selectedViewSemesterId = btn.getAttribute('data-gpasem');
      render();
    });
  });

  const semCourses = activeSem ? allCourses.filter((c) => c.semesterId === activeSem.id) : [];
  const updateTargetBox = () => {
    const box = document.getElementById('gpa-target-result');
    const trimmed = String(ui.targetGpaInput || '').trim();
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
    ui.targetGpaInput = ev.target.value;
    updateTargetBox();
  });
  root.querySelectorAll('[data-target-preset]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.targetGpaInput = btn.getAttribute('data-target-preset');
      document.getElementById('gpa-target-input').value = ui.targetGpaInput;
      updateTargetBox();
    });
  });

  document.getElementById('gpa-reset-sim').addEventListener('click', () => {
    ui.whatIfGrades = {};
    render();
  });

  root.querySelectorAll('[data-sim-course]').forEach((slider) => {
    slider.addEventListener('input', () => {
      const courseId = slider.getAttribute('data-sim-course');
      ui.whatIfGrades[courseId] = Number.parseFloat(slider.value);
      const updated = calculateGpaOverview({
        semesters,
        allCourses,
        selectedSemesterId: activeSem?.id || null,
        gradingRules: rules,
        hypotheticalGradesByCourseId: ui.whatIfGrades,
      });
      document.getElementById('gpa-pred-sem').textContent = updated.predictedSemester.gpa == null ? '--.--' : fmtNum(updated.predictedSemester.gpa.toFixed(2));
      document.getElementById('gpa-pred-cum').textContent = updated.predictedCumulative.gpa == null ? '--.--' : fmtNum(updated.predictedCumulative.gpa.toFixed(2));
      const impact = updated.semesterImpactByCourseId[courseId];
      const impactStr = impact == null ? '' : ` • ${s.gpaImpact}: ${impact >= 0 ? '+' : ''}${fmtNum(impact.toFixed(2))}`;
      document.getElementById(`sim-val-${courseId}`).textContent = `${fmtNum(Number(ui.whatIfGrades[courseId]).toFixed(2))} / ${fmtNum(rules.maxGrade)}${impactStr}`;

      const nextPoints = buildTrendPoints(semesters, allCourses, rules, activeSem?.id || null, ui.whatIfGrades);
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
