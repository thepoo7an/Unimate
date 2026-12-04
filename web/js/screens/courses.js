import { evaluateAttendance } from '../domain.js';
import { formatDate, fromIsoDateInputValue, normalizeDigits, toIsoDateInputValue } from '../jalali.js';
import { renderCircularRingSvg } from '../core/charts.js';
import { cal, courseAccent, esc, fmtNum, iconBadge, lang, resolveSelectedSemester, t } from '../core/format.js';
import { openModal, render } from '../core/shell.js';
import { store, ui } from '../core/state.js';

export function renderCourses(root) {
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
    if (ui.courseFilter === 'IN_PROGRESS') return x.status === 'IN_PROGRESS';
    if (ui.courseFilter === 'PASSED') return x.status === 'PASSED';
    if (ui.courseFilter === 'OTHER') return x.status === 'FAILED' || x.status === 'DROPPED';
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
          <button class="chip ${ui.courseFilter === f ? 'selected' : ''}" data-cfilter="${f}">${esc(label)}</button>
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
      ui.selectedViewSemesterId = btn.getAttribute('data-csem');
      render();
    });
  });
  document.getElementById('c-manage-sems').addEventListener('click', () => openSemestersListModal(semesters));
  document.getElementById('c-add-course').addEventListener('click', () => openCourseModal(null, activeSem.id, rules.maxGrade));
  root.querySelectorAll('[data-cfilter]').forEach((btn) => {
    btn.addEventListener('click', () => {
      ui.courseFilter = btn.getAttribute('data-cfilter');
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

export function openSemestersListModal(semesters) {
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

export function openSemesterEditModal(existing) {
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

export function openCourseModal(existing, semesterId, maxGrade) {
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

export function openAttendanceModal(course) {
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
