/**
 * Pure Jalali (Solar Hijri) & Gregorian date utilities with Persian numeral formatting.
 * Works deterministically across browsers and Node.js without external libraries.
 */

const PERSIAN_DIGITS = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

export const PERSIAN_MONTHS = [
  'فروردین', 'اردیبهشت', 'خرداد',
  'تیر', 'مرداد', 'شهریور',
  'مهر', 'آبان', 'آذر',
  'دی', 'بهمن', 'اسفند',
];

export const ENGLISH_JALALI_MONTHS = [
  'Farvardin', 'Ordibehesht', 'Khordad',
  'Tir', 'Mordad', 'Shahrivar',
  'Mehr', 'Aban', 'Azar',
  'Dey', 'Bahman', 'Esfand',
];

export const GREGORIAN_MONTHS_FA = [
  'ژانویه', 'فوریه', 'مارس', 'آوریل', 'مه', 'ژوئن',
  'ژوئیه', 'اوت', 'سپتامبر', 'اکتبر', 'نوامبر', 'دسامبر',
];

export const GREGORIAN_MONTHS_EN = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
];

// JS Date.getUTCDay(): 0 = Sun, 1 = Mon, ..., 6 = Sat
const WEEKDAYS_FA = ['یکشنبه', 'دوشنبه', 'سه‌شنبه', 'چهارشنبه', 'پنجشنبه', 'جمعه', 'شنبه'];
const WEEKDAYS_EN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

export function toPersianDigits(value) {
  return String(value).replace(/\d/g, (d) => PERSIAN_DIGITS[Number(d)]);
}

export function formatDigits(value, language = 'PERSIAN') {
  const str = String(value);
  return language === 'PERSIAN' ? toPersianDigits(str) : str;
}

export function normalizeDigits(input) {
  return String(input ?? '').replace(/[۰-۹]/g, (c) => String(c.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (c) => String(c.charCodeAt(0) - 0x0660));
}

function div(a, b) {
  return Math.trunc(a / b);
}

function mod(a, b) {
  return a - div(a, b) * b;
}

/**
 * Converts a Gregorian calendar date (gy, gm 1..12, gd 1..31) to Julian Day Number.
 */
function g2d(gy, gm, gd) {
  let d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4)
    + div(153 * mod(gm + 9, 12) + 2, 5)
    + gd - 34840408;
  d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752;
  return d;
}

/**
 * Converts a Julian Day Number to Jalali calendar [jy, jm 1..12, jd 1..31].
 * Follows Kazimierz M. Borkowski's algorithm.
 */
function jalCal(jy) {
  const breaks = [
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
    1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
  ];
  const gy = jy + 621;
  let leapJ = -14;
  let jp = breaks[0];
  let jump = 0;

  for (let i = 1; i < breaks.length; i += 1) {
    const jm = breaks[i];
    jump = jm - jp;
    if (jy < jm) break;
    leapJ = leapJ + div(jump, 33) * 8 + div(mod(jump, 33), 4);
    jp = jm;
  }

  let n = jy - jp;
  leapJ = leapJ + div(n, 33) * 8 + div(mod(n, 33) + 3, 4);
  if (mod(jump, 33) === 4 && jump - n === 4) {
    leapJ += 1;
  }
  const leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150;
  const march = 20 + leapJ - leapG;

  if (jump - n < 6) {
    n = n - jump + div(jump + 4, 33) * 33;
  }
  let leap = mod(mod(n + 1, 33) - 1, 4);
  if (leap === -1) leap = 4;

  return { leap, gy, march };
}

function d2j(jdn) {
  const gy = d2g(jdn).gy;
  let jy = gy - 621;
  const r = jalCal(jy);
  const jdn1f = g2d(gy, 3, r.march);
  let k = jdn - jdn1f;
  if (k >= 0) {
    if (k <= 185) {
      const jm = 1 + div(k, 31);
      const jd = mod(k, 31) + 1;
      return { jy, jm, jd };
    }
    k -= 186;
  } else {
    jy -= 1;
    k += 179;
    if (r.leap === 1) k += 1;
  }
  const jm = 7 + div(k, 30);
  const jd = mod(k, 30) + 1;
  return { jy, jm, jd };
}

function d2g(jdn) {
  let j = 4 * jdn + 139361631;
  j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908;
  const i = div(mod(j, 1461), 4) * 5 + 308;
  const gd = div(mod(i, 153), 5) + 1;
  const gm = mod(div(i, 153), 12) + 1;
  const gy = div(j, 1461) - 100100 + div(8 - gm, 6);
  return { gy, gm, gd };
}

export function gregorianToJalali(gy, gm, gd) {
  return d2j(g2d(gy, gm, gd));
}

export function jalaliToGregorian(jy, jm, jd) {
  const r = jalCal(jy);
  const jdn = g2d(r.gy, 3, r.march) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1;
  return d2g(jdn);
}

/**
 * Formats an epoch timestamp (UTC or local date) into Jalali or Gregorian string matching Android.
 */
export function formatDate(epochMillis, language = 'PERSIAN', calendarType = 'JALALI', useUtc = false) {
  const d = new Date(Number(epochMillis) || Date.now());
  const gy = useUtc ? d.getUTCFullYear() : d.getFullYear();
  const gm = (useUtc ? d.getUTCMonth() : d.getMonth()) + 1;
  const gd = useUtc ? d.getUTCDate() : d.getDate();
  const dow = useUtc ? d.getUTCDay() : d.getDay();

  const weekName = language === 'PERSIAN' ? WEEKDAYS_FA[dow] : WEEKDAYS_EN[dow];
  const sep = language === 'PERSIAN' ? '، ' : ', ';

  let raw;
  if (calendarType === 'JALALI') {
    const { jy, jm, jd } = gregorianToJalali(gy, gm, gd);
    const monthName = language === 'PERSIAN'
      ? PERSIAN_MONTHS[jm - 1]
      : ENGLISH_JALALI_MONTHS[jm - 1];
    raw = `${weekName}${sep}${jd} ${monthName} ${jy}`;
  } else {
    const monthName = language === 'PERSIAN'
      ? GREGORIAN_MONTHS_FA[gm - 1]
      : GREGORIAN_MONTHS_EN[gm - 1];
    raw = `${weekName}${sep}${gd} ${monthName} ${gy}`;
  }
  return formatDigits(raw, language);
}

export function formatTimeOfDay(minutesFromMidnight, language = 'PERSIAN') {
  const clamped = Math.max(0, Math.min(1439, Math.trunc(minutesFromMidnight || 0)));
  const hh = String(Math.floor(clamped / 60)).padStart(2, '0');
  const mm = String(clamped % 60).padStart(2, '0');
  return formatDigits(`${hh}:${mm}`, language);
}

/**
 * Saturday-first academic day index: 0 = Saturday .. 6 = Friday.
 */
export function saturdayFirstDayIndex(epochMillis = Date.now(), useUtc = false) {
  const d = new Date(epochMillis);
  const jsDay = useUtc ? d.getUTCDay() : d.getDay(); // 0 Sun .. 6 Sat
  return (jsDay + 1) % 7;
}

export function startOfDayMillis(epochMillis = Date.now()) {
  const d = new Date(epochMillis);
  return new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
}

export function toIsoDateInputValue(epochMillis) {
  const d = new Date(epochMillis);
  const y = String(d.getFullYear()).padStart(4, '0');
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function fromIsoDateInputValue(isoDate) {
  if (!isoDate || typeof isoDate !== 'string') return null;
  const parts = isoDate.split('-').map(Number);
  if (parts.length !== 3 || parts.some((n) => !Number.isFinite(n))) return null;
  const [y, m, d] = parts;
  return new Date(y, m - 1, d).getTime();
}
