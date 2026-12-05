// Runs the cross-platform academic cases in shared/fixtures/academic.json.
// The Android unit tests should load the same file (see docs/SHARED_FIXTURES.md).
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { calculateSemesterGpa, evaluateAttendance, defaultGradingRules } from '../js/domain.js';
import { gregorianToJalali } from '../js/jalali.js';

const here = dirname(fileURLToPath(import.meta.url));
const fixtures = JSON.parse(readFileSync(join(here, '../../shared/fixtures/academic.json'), 'utf8'));

test('shared fixtures: default grading rules match', () => {
  assert.deepEqual(defaultGradingRules(), fixtures.defaultGradingRules);
});

for (const c of fixtures.semesterGpa) {
  test(`shared fixtures: GPA – ${c.name}`, () => {
    const courses = c.courses.map((x) => ({
      deletedAt: null,
      units: 1,
      semesterId: 's1',
      createdAt: 1,
      updatedAt: 1,
      ...x,
    }));
    const result = calculateSemesterGpa(courses, defaultGradingRules());
    assert.equal(result.gpa === null ? null : Math.round(result.gpa * 100) / 100, c.expected.gpa);
    assert.equal(result.gradedUnits, c.expected.gradedUnits);
    assert.equal(result.gradedCourseCount, c.expected.gradedCourseCount);
    assert.equal(result.isProbation, c.expected.isProbation);
  });
}

for (const c of fixtures.attendance) {
  test(`shared fixtures: attendance – ${c.name}`, () => {
    const records = Array.from({ length: c.absent }, (_, i) => ({ id: `r${i}`, status: 'ABSENT', deletedAt: null }));
    const result = evaluateAttendance(records, defaultGradingRules());
    assert.equal(result.absentCount, c.expected.absentCount);
    assert.equal(result.remainingAbsences, c.expected.remainingAbsences);
    assert.equal(result.alertLevel, c.expected.alertLevel);
  });
}

for (const c of fixtures.jalali) {
  test(`shared fixtures: jalali – ${c.gregorian.join('-')}`, () => {
    const [gy, gm, gd] = c.gregorian;
    const [jy, jm, jd] = c.jalali;
    assert.deepEqual(gregorianToJalali(gy, gm, gd), { jy, jm, jd });
  });
}
