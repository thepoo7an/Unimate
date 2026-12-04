import test from 'node:test';
import assert from 'node:assert/strict';
import { createAttachmentStore } from '../js/attachments.js';

function memoryBackend() {
  const m = new Map();
  return {
    m,
    get: async (k) => (m.has(k) ? m.get(k) : undefined),
    put: async (k, v) => void m.set(k, v),
    delete: async (k) => void m.delete(k),
  };
}

let n = 0;
const makeId = () => `id${++n}`;

test('save returns metadata only and stores file data in the backend', async () => {
  const backend = memoryBackend();
  const store = createAttachmentStore(backend, makeId);
  const meta = await store.save({ name: 'a.pdf', type: 'application/pdf', size: 4, dataUrl: 'data:x' });
  assert.deepEqual(meta, { id: 'id1', name: 'a.pdf', type: 'application/pdf', size: 4 });
  assert.equal(backend.m.get('id1').dataUrl, 'data:x');
});

test('externalize moves inline (legacy/imported) attachments out of notes', async () => {
  const backend = memoryBackend();
  const store = createAttachmentStore(backend, makeId);
  const notes = [
    { id: 'n1', title: 'legacy', attachment: { name: 'f.txt', type: 'text/plain', size: 3, dataUrl: 'data:legacy' } },
    { id: 'n2', title: 'plain', attachment: null },
  ];
  const out = await store.externalize(notes);
  assert.equal(out[0].attachment.dataUrl, undefined);
  assert.ok(out[0].attachment.id);
  assert.ok(backend.m.has(out[0].attachment.id));
  assert.equal(out[1].attachment, null);
  // input not mutated
  assert.equal(notes[0].attachment.dataUrl, 'data:legacy');
});

test('inline restores dataUrl for export, and keeps notes without attachments', async () => {
  const backend = memoryBackend();
  const store = createAttachmentStore(backend, makeId);
  const meta = await store.save({ name: 'b.png', type: 'image/png', size: 9, dataUrl: 'data:img' });
  const out = await store.inline([{ id: 'n', attachment: meta }, { id: 'm', attachment: null }]);
  assert.equal(out[0].attachment.dataUrl, 'data:img');
  assert.equal(out[1].attachment, null);
});

test('remove deletes the stored data and load returns null afterwards', async () => {
  const backend = memoryBackend();
  const store = createAttachmentStore(backend, makeId);
  const meta = await store.save({ name: 'c.txt', type: 'text/plain', size: 1, dataUrl: 'data:c' });
  await store.remove(meta.id);
  assert.equal(await store.load(meta.id), null);
  await store.remove(null); // no-op
});
