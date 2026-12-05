// Fails when shared/design/tokens.json drifts from the Android Color.kt source of truth.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '..', '..');
const kt = readFileSync(join(root, 'app/src/main/java/com/thepoo7an/unimate/presentation/theme/Color.kt'), 'utf8');
const tokens = JSON.parse(readFileSync(join(root, 'shared/design/tokens.json'), 'utf8')).colors;

function androidColors() {
  const out = {};
  for (const m of kt.matchAll(/val (\w+) = Color\((0x[0-9A-Fa-f]{8})\)/g)) {
    assert.ok(m[2].slice(2, 4).toUpperCase() === 'FF', `${m[1]} is not opaque`);
    out[m[1]] = '#' + m[2].slice(4).toUpperCase();
  }
  return out;
}

test('shared tokens match Android Color.kt exactly', () => {
  const android = androidColors();
  assert.ok(Object.keys(android).length > 30, 'Color.kt parse looks wrong');
  assert.deepEqual(tokens, android);
});

test('Android theme sets the main roles used by the web tokens', () => {
  for (const name of ['CharcoalBackground', 'SilverPrimary', 'EmeraldTertiaryDark', 'MistBackground', 'SoftBluePrimary']) {
    assert.ok(tokens[name], `missing ${name}`);
  }
});
