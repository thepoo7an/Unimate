// Global search across courses, tasks, exams and notes. Results jump to the matching screen.
import { searchEverything } from '../planning.js';
import { esc, t } from '../core/format.js';
import { closeModal, navigate, openModal } from '../core/shell.js';
import { store, ui } from '../core/state.js';

function groupHtml(title, items) {
  if (items.length === 0) return '';
  return `
    <div class="stack-sm">
      <p class="muted small strong">${esc(title)}</p>
      ${items.map((item) => `
        <button class="subcard search-result" data-kind="${esc(item.kind)}" data-id="${esc(item.id)}">
          <span class="strong">${esc(item.title)}</span>
          ${item.subtitle ? `<span class="muted small">${esc(item.subtitle)}</span>` : ''}
        </button>`).join('')}
    </div>`;
}

function resultsHtml(s, query) {
  if (!query.trim()) return `<p class="muted small">${esc(s.searchHint)}</p>`;
  const r = searchEverything(store.state, query);
  const total = r.courses.length + r.tasks.length + r.exams.length + r.notes.length;
  if (total === 0) return `<p class="muted small">${esc(s.searchEmpty)}</p>`;
  return [
    groupHtml(s.searchGroupCourses, r.courses),
    groupHtml(s.searchGroupTasks, r.tasks),
    groupHtml(s.searchGroupExams, r.exams),
    groupHtml(s.searchGroupNotes, r.notes),
  ].join('');
}

function openResult(kind) {
  closeModal();
  if (kind === 'course') {
    navigate('courses');
    return;
  }
  ui.calendarTab = kind === 'task' ? 'TASKS' : kind === 'exam' ? 'EXAMS' : 'NOTES';
  navigate('calendar');
}

export function openSearchModal() {
  const s = t();
  openModal(
    `
    <div class="stack">
      <h3>${esc(s.searchTitle)}</h3>
      <input type="search" id="search-input" placeholder="${esc(s.searchPlaceholder)}" aria-label="${esc(s.searchPlaceholder)}" />
      <div id="search-results" class="stack-sm">${resultsHtml(s, '')}</div>
    </div>`,
    (body) => {
      const input = body.querySelector('#search-input');
      const results = body.querySelector('#search-results');
      input.focus();
      input.addEventListener('input', () => {
        results.innerHTML = resultsHtml(s, input.value);
        bindResults(results);
      });
    },
  );
}

function bindResults(container) {
  container.querySelectorAll('.search-result').forEach((btn) => {
    btn.addEventListener('click', () => openResult(btn.getAttribute('data-kind')));
  });
}
