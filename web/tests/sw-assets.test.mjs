// The service worker precaches an explicit ASSETS list. A missing entry breaks offline use
// after a fresh install, and a stale entry makes cache.addAll() fail. This keeps them in sync.
import test from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const webDir = join(dirname(fileURLToPath(import.meta.url)), '..');
const sw = readFileSync(join(webDir, 'sw.js'), 'utf8');
const block = sw.match(/const ASSETS = \[([\s\S]*?)\];/);
const assets = [...block[1].matchAll(/'([^']+)'/g)].map((m) => m[1]);

function walk(dir, out = []) {
  for (const name of readdirSync(dir)) {
    const full = join(dir, name);
    const rel = relative(webDir, full).split('\\').join('/');
    if (rel.startsWith('tests') || rel.startsWith('e2e') || rel === 'sw.js' || name.startsWith('.')) continue;
    if (statSync(full).isDirectory()) walk(full, out);
    else if (/\.(js|css|html|webmanifest|ttf|png|svg|woff2)$/.test(name)) out.push(rel);
  }
  return out;
}

test('every ASSETS entry exists on disk', () => {
  for (const a of assets) {
    if (a === './') continue;
    const p = join(webDir, a.replace(/^\.\//, ''));
    assert.ok(existsSync(p), `missing file for precache entry: ${a}`);
  }
});

test('every shipped file is precached (offline first install)', () => {
  const listed = new Set(assets.map((a) => a.replace(/^\.\//, '')));
  const missing = walk(webDir).filter((f) => !listed.has(f));
  assert.deepEqual(missing, [], `add these to ASSETS in web/sw.js: ${missing.join(', ')}`);
});

test('precache version is bound to web/version.js', () => {
  assert.ok(sw.includes('self.UNIMATE_WEB_VERSION'));
  assert.ok(readFileSync(join(webDir, 'version.js'), 'utf8').includes('UNIMATE_WEB_VERSION'));
});
