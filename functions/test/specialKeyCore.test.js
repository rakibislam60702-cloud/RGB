"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  createSpecialKeyService,
  hmacHashKey,
  generateSpecialKeyString,
  RESULT_STATUS,
  MESSAGES,
  MAX_FAILED_ATTEMPTS,
  RATE_LIMIT_LOCKOUT_MS,
  STATUS_UNUSED,
  STATUS_ACTIVATED,
  STATUS_REVOKED,
  STATUS_BLOCKED,
} = require("../src/specialKeyCore");

class FakeFirestore {
  constructor() {
    this.collections = new Map();
    this.autoId = 0;
    this.txChain = Promise.resolve();
  }

  _col(name) {
    if (!this.collections.has(name)) {
      this.collections.set(name, new Map());
    }
    return this.collections.get(name);
  }

  collection(name) {
    const store = this._col(name);
    const self = this;
    return {
      doc(id) {
        const docId = id || `auto_${++self.autoId}`;
        return {
          _colName: name,
          id: docId,
          async get() {
            const val = store.get(docId);
            return {
              exists: val !== undefined,
              id: docId,
              data: () => (val === undefined ? undefined : structuredClone(val)),
            };
          },
        };
      },
      async get() {
        const docs = [...store.entries()].map(([id, val]) => ({
          id,
          data: () => structuredClone(val),
        }));
        return { docs };
      },
    };
  }

  runTransaction(fn) {
    // Serialize transactions atomically just like Firestore optimistic concurrency retries.
    const next = this.txChain.then(async () => {
      const staged = [];
      const tx = {
        async get(ref) {
          return ref.get();
        },
        set(ref, data) {
          staged.push(() => this._applySet(ref, data));
        },
        update(ref, updates) {
          staged.push(() => this._applyUpdate(ref, updates));
        },
        delete(ref) {
          staged.push(() => this._applyDelete(ref));
        },
        _applySet: (ref, data) => {
          this._col(ref._colName).set(ref.id, structuredClone(data));
        },
        _applyUpdate: (ref, updates) => {
          const col = this._col(ref._colName);
          const cur = col.get(ref.id);
          if (!cur) throw new Error(`Missing doc ${ref._colName}/${ref.id}`);
          col.set(ref.id, { ...cur, ...structuredClone(updates) });
        },
        _applyDelete: (ref) => {
          this._col(ref._colName).delete(ref.id);
        },
      };
      const result = await fn(tx);
      for (const op of staged) op();
      return result;
    });
    this.txChain = next.catch(() => {});
    return next;
  }
}

const TEST_SECRET = "test-server-only-hmac-secret-at-least-32-chars!";
const ADMIN_AUTH = { uid: "admin_uid", token: { admin: true } };
const USER_1_AUTH = { uid: "uid_user_1", token: {} };
const USER_2_AUTH = { uid: "uid_user_2", token: {} };
const INSTALL_1 = "ZK-1111111111111111";
const INSTALL_2 = "ZK-2222222222222222";

function createTestEnv() {
  const db = new FakeFirestore();
  let nowMs = 1_760_000_000_000;
  const service = createSpecialKeyService({
    db,
    hmacSecret: TEST_SECRET,
    nowProvider: () => nowMs,
    serverTimestamp: () => new Date(nowMs),
  });
  return {
    db,
    service,
    getNow: () => nowMs,
    advanceMs: (ms) => {
      nowMs += ms;
    },
  };
}

test("generateSpecialKeyString has >= 128 bits entropy and valid format", () => {
  const set = new Set();
  for (let i = 0; i < 50; i++) {
    const key = generateSpecialKeyString();
    assert.match(key, /^ZARA-[A-Z2-9]{5}-[A-Z2-9]{5}-[A-Z2-9]{5}-[A-Z2-9]{5}-[A-Z2-9]{6}$/);
    set.add(key);
  }
  assert.equal(set.size, 50);
});

test("admin generates batch keys without storing plaintext in Firestore", async () => {
  const { db, service } = createTestEnv();
  const res = await service.generateSpecialKeys({
    auth: ADMIN_AUTH,
    data: { count: 5, note: "QA Batch" },
  });
  assert.equal(res.keys.length, 5);
  for (const item of res.keys) {
    const stored = db._col("special_keys").get(item.record.keyHash);
    assert.ok(stored);
    assert.equal(stored.status, STATUS_UNUSED);
    assert.equal(stored.rawKey, undefined);
    assert.equal(stored.plaintextKey, undefined);
    assert.equal(item.record.keyHash, hmacHashKey(item.rawKey, TEST_SECRET));
  }
  // Audit log created
  assert.equal(db._col("special_key_audit_logs").size, 1);
});

test("non-admin cannot generate, list, revoke, block, or reset bindings", async () => {
  const { service } = createTestEnv();
  await assert.rejects(() => service.generateSpecialKeys({ auth: USER_1_AUTH, data: { count: 1 } }), { code: "permission-denied" });
  await assert.rejects(() => service.listSpecialKeys({ auth: USER_1_AUTH, data: {} }), { code: "permission-denied" });
  await assert.rejects(() => service.revokeSpecialKey({ auth: USER_1_AUTH, data: { keyHash: "a".repeat(64) } }), { code: "permission-denied" });
  await assert.rejects(() => service.blockSpecialKey({ auth: USER_1_AUTH, data: { keyHash: "a".repeat(64) } }), { code: "permission-denied" });
  await assert.rejects(() => service.resetSpecialKeyBinding({ auth: USER_1_AUTH, data: { keyHash: "a".repeat(64) } }), { code: "permission-denied" });
});

test("valid key activates once, repeats cleanly on same installation, rejects second installation", async () => {
  const { service } = createTestEnv();
  const { rawKey } = (await service.generateSpecialKeys({ auth: ADMIN_AUTH, data: { count: 1 } })).keys[0];

  const first = await service.activateSpecialKey({
    auth: USER_1_AUTH,
    data: { specialKey: rawKey, installationId: INSTALL_1 },
  });
  assert.equal(first.status, RESULT_STATUS.SUCCESS);
  assert.equal(first.title, MESSAGES.SUCCESS_TITLE);
  assert.equal(first.message, MESSAGES.SUCCESS_DESC);
  assert.equal(first.entitlement.active, true);
  assert.equal(first.entitlement.keyHash, undefined); // Never leaks hash

  // Repeat from same installation -> idempotent SUCCESS
  const repeat = await service.activateSpecialKey({
    auth: USER_1_AUTH,
    data: { specialKey: rawKey, installationId: INSTALL_1 },
  });
  assert.equal(repeat.status, RESULT_STATUS.SUCCESS);
  assert.equal(repeat.alreadyActiveOnThisInstallation, true);

  // Second installation -> rejected
  const second = await service.activateSpecialKey({
    auth: USER_2_AUTH,
    data: { specialKey: rawKey, installationId: INSTALL_2 },
  });
  assert.equal(second.status, RESULT_STATUS.BOUND_TO_ANOTHER_INSTALLATION);
  assert.equal(second.message, MESSAGES.BOUND_OTHER);
});

test("simultaneous activation race allows exactly one winner", async () => {
  const { service } = createTestEnv();
  const { rawKey } = (await service.generateSpecialKeys({ auth: ADMIN_AUTH, data: { count: 1 } })).keys[0];

  const results = await Promise.all([
    service.activateSpecialKey({ auth: USER_1_AUTH, data: { specialKey: rawKey, installationId: INSTALL_1 } }),
    service.activateSpecialKey({ auth: USER_2_AUTH, data: { specialKey: rawKey, installationId: INSTALL_2 } }),
  ]);

  assert.equal(results.filter((r) => r.status === RESULT_STATUS.SUCCESS).length, 1);
  assert.equal(results.filter((r) => r.status === RESULT_STATUS.BOUND_TO_ANOTHER_INSTALLATION).length, 1);
});

test("invalid key triggers rate limiting after repeated failures", async () => {
  const { service, advanceMs } = createTestEnv();
  for (let i = 0; i < MAX_FAILED_ATTEMPTS; i++) {
    const res = await service.activateSpecialKey({
      auth: USER_1_AUTH,
      data: { specialKey: "ZARA-INVALID-KEY-0000-0000", installationId: INSTALL_1 },
    });
    assert.equal(res.status, RESULT_STATUS.INVALID_KEY);
    assert.equal(res.message, MESSAGES.INVALID_KEY);
  }

  const limited = await service.activateSpecialKey({
    auth: USER_1_AUTH,
    data: { specialKey: "ZARA-INVALID-KEY-0000-0000", installationId: INSTALL_1 },
  });
  assert.equal(limited.status, RESULT_STATUS.RATE_LIMITED);

  advanceMs(RATE_LIMIT_LOCKOUT_MS + 1000);
  const afterCooldown = await service.activateSpecialKey({
    auth: USER_1_AUTH,
    data: { specialKey: "ZARA-INVALID-KEY-0000-0000", installationId: INSTALL_1 },
  });
  assert.equal(afterCooldown.status, RESULT_STATUS.INVALID_KEY);
});

test("admin revoke and block immediately deactivate entitlement and reject activation", async () => {
  const { service } = createTestEnv();
  const keyA = (await service.generateSpecialKeys({ auth: ADMIN_AUTH, data: { count: 1 } })).keys[0];
  const keyB = (await service.generateSpecialKeys({ auth: ADMIN_AUTH, data: { count: 1 } })).keys[0];

  await service.activateSpecialKey({ auth: USER_1_AUTH, data: { specialKey: keyA.rawKey, installationId: INSTALL_1 } });
  await service.revokeSpecialKey({ auth: ADMIN_AUTH, data: { keyHash: keyA.record.keyHash } });

  const entA = await service.getMyEntitlement({ auth: USER_1_AUTH, data: { installationId: INSTALL_1 } });
  assert.equal(entA.entitlement.active, false);
  assert.equal(entA.entitlement.status, STATUS_REVOKED);

  const retryRevoked = await service.activateSpecialKey({ auth: USER_1_AUTH, data: { specialKey: keyA.rawKey, installationId: INSTALL_1 } });
  assert.equal(retryRevoked.status, RESULT_STATUS.REVOKED);
  assert.equal(retryRevoked.message, MESSAGES.REVOKED);

  await service.blockSpecialKey({ auth: ADMIN_AUTH, data: { keyHash: keyB.record.keyHash } });
  const retryBlocked = await service.activateSpecialKey({ auth: USER_2_AUTH, data: { specialKey: keyB.rawKey, installationId: INSTALL_2 } });
  assert.equal(retryBlocked.status, RESULT_STATUS.BLOCKED);
  assert.equal(retryBlocked.message, MESSAGES.BLOCKED);
});

test("admin reset binding allows legitimate reinstall and deactivates previous entitlement", async () => {
  const { service } = createTestEnv();
  const key = (await service.generateSpecialKeys({ auth: ADMIN_AUTH, data: { count: 1 } })).keys[0];

  await service.activateSpecialKey({ auth: USER_1_AUTH, data: { specialKey: key.rawKey, installationId: INSTALL_1 } });
  const resetRes = await service.resetSpecialKeyBinding({
    auth: ADMIN_AUTH,
    data: { keyHash: key.record.keyHash, note: "Verified reinstall" },
  });
  assert.equal(resetRes.record.status, STATUS_UNUSED);
  assert.equal(resetRes.record.boundInstallationId, "");

  const oldEnt = await service.getMyEntitlement({ auth: USER_1_AUTH, data: { installationId: INSTALL_1 } });
  assert.equal(oldEnt.entitlement.active, false);

  const newClaim = await service.activateSpecialKey({
    auth: USER_2_AUTH,
    data: { specialKey: key.rawKey, installationId: INSTALL_2 },
  });
  assert.equal(newClaim.status, RESULT_STATUS.SUCCESS);
  assert.equal(newClaim.entitlement.active, true);
});
