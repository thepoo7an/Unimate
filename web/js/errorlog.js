// Local-only crash/error reports (mirrors Android LocalCrashLogger: keep the last 5, never upload).

export const ERROR_LOG_KEY = 'unimate_web_error_reports';
export const MAX_ERROR_REPORTS = 5;

export function readErrorReports(storage) {
  try {
    const raw = storage.getItem(ERROR_LOG_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function clearErrorReports(storage) {
  try {
    storage.removeItem(ERROR_LOG_KEY);
  } catch {
    // ignore storage errors
  }
}

/** Adds a report (newest first) and trims to MAX_ERROR_REPORTS. Returns the stored list. */
export function appendErrorReport(storage, report, maxReports = MAX_ERROR_REPORTS) {
  const next = [report, ...readErrorReports(storage)].slice(0, maxReports);
  try {
    storage.setItem(ERROR_LOG_KEY, JSON.stringify(next));
  } catch {
    // quota exceeded: keep going, reporting must never break the app
  }
  return next;
}

export function formatErrorReports(reports) {
  return reports
    .map((r) => [`[${r.at}] v${r.version || '?'} ${r.kind}`, r.message, r.stack || '', '-'.repeat(40)].join('\n'))
    .join('\n');
}

/** Installs window-level listeners. Returns a function that removes them. */
export function installErrorLogger(win, storage, version, now = () => new Date().toISOString()) {
  const record = (kind, message, stack) => {
    appendErrorReport(storage, {
      at: now(),
      version,
      kind,
      message: String(message ?? '').slice(0, 500),
      stack: String(stack ?? '').slice(0, 2000),
    });
  };
  const onError = (ev) => record('error', ev.message, ev.error?.stack);
  const onRejection = (ev) => {
    const reason = ev.reason;
    record('unhandledrejection', reason?.message ?? reason, reason?.stack);
  };
  win.addEventListener('error', onError);
  win.addEventListener('unhandledrejection', onRejection);
  return () => {
    win.removeEventListener('error', onError);
    win.removeEventListener('unhandledrejection', onRejection);
  };
}
