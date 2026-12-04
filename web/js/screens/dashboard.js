import { computeSemesterIntelligence, shouldShowBackupReminder } from '../domain.js';
import { formatDate, formatTimeOfDay, saturdayFirstDayIndex, startOfDayMillis } from '../jalali.js';
import { renderCircularRingSvg } from '../core/charts.js';
import { cal, courseAccent, esc, fmtNum, iconBadge, lang, t, timeGreeting, tpl } from '../core/format.js';
import { navigate, render } from '../core/shell.js';
import { store } from '../core/state.js';

export function renderDashboard(root) {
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
