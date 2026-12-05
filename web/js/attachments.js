// Note attachments stored outside localStorage (file data can be large).
// The app state keeps only metadata: { id, name, type, size }. File data lives in a backend:
// IndexedDB in the browser, or any object with get/put/delete (used by tests).

export const ATTACHMENT_DB_NAME = 'unimate_web_files';
export const ATTACHMENT_STORE = 'attachments';

/** Real backend on top of IndexedDB. Every method returns a Promise. */
export function createIndexedDbBackend(indexedDBImpl = globalThis.indexedDB) {
  let dbPromise = null;
  const open = () => {
    if (!dbPromise) {
      dbPromise = new Promise((resolve, reject) => {
        const req = indexedDBImpl.open(ATTACHMENT_DB_NAME, 1);
        req.onupgradeneeded = () => req.result.createObjectStore(ATTACHMENT_STORE);
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
      });
    }
    return dbPromise;
  };
  const run = async (mode, fn) => {
    const db = await open();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(ATTACHMENT_STORE, mode);
      const req = fn(tx.objectStore(ATTACHMENT_STORE));
      tx.oncomplete = () => resolve(req?.result);
      tx.onerror = () => reject(tx.error);
      tx.onabort = () => reject(tx.error);
    });
  };
  return {
    get: (key) => run('readonly', (s) => s.get(key)),
    put: (key, value) => run('readwrite', (s) => s.put(value, key)),
    delete: (key) => run('readwrite', (s) => s.delete(key)),
  };
}

/** Wraps a backend with the attachment rules. */
export function createAttachmentStore(backend, makeId = () => `att-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`) {
  return {
    /** Saves file data and returns the metadata to keep in app state. */
    async save(file) {
      const id = makeId();
      await backend.put(id, { name: file.name, type: file.type, size: file.size, dataUrl: file.dataUrl });
      return { id, name: file.name, type: file.type, size: file.size };
    },
    /** Returns full data (including dataUrl) or null if missing. */
    async load(id) {
      if (!id) return null;
      return (await backend.get(id)) ?? null;
    },
    async remove(id) {
      if (id) await backend.delete(id);
    },
    /**
     * Moves inline attachments (legacy or imported: they carry dataUrl) into the backend.
     * Returns a new notes array with metadata only. Input is not mutated.
     */
    async externalize(notes) {
      const out = [];
      for (const note of notes) {
        const att = note.attachment;
        if (att && att.dataUrl && !att.id) {
          const meta = await this.save(att);
          out.push({ ...note, attachment: meta });
        } else {
          out.push(note);
        }
      }
      return out;
    },
    /** Returns a copy of notes where each attachment has dataUrl again (for backup export). */
    async inline(notes) {
      const out = [];
      for (const note of notes) {
        const att = note.attachment;
        if (att && att.id) {
          const data = await this.load(att.id);
          out.push({ ...note, attachment: data ? { ...att, dataUrl: data.dataUrl } : null });
        } else {
          out.push(note);
        }
      }
      return out;
    },
  };
}
