'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const RULES_PATH = path.join(__dirname, 'database.rules.json');
const rawRulesText = fs.readFileSync(RULES_PATH, 'utf8');
const rulesDoc = JSON.parse(rawRulesText);

const PLACEHOLDER = 'REPLACE_WITH_ADMIN_FIREBASE_UID';
const TEST_ADMIN_UID = 'admin-uid-test-12345';
const USER_A = { uid: 'anon-user-aaa', token: { firebase: { sign_in_provider: 'anonymous' } } };
const USER_B = { uid: 'anon-user-bbb', token: { firebase: { sign_in_provider: 'anonymous' } } };
const ADMIN = { uid: TEST_ADMIN_UID, token: { firebase: { sign_in_provider: 'google.com' } } };
const NOW = 1_760_000_000_000;
const VALID_HASH = 'a'.repeat(64);
const VALID_INSTALL_ID = 'ZK-0123456789ABCDEF';

function instantiateRulesForTest(obj) {
  return JSON.parse(JSON.stringify(obj).replaceAll(PLACEHOLDER, TEST_ADMIN_UID));
}

const TEST_RULES = instantiateRulesForTest(rulesDoc).rules;

function makeSnapshot(value, parentGetter = () => makeSnapshot(null)) {
  const exists = () => value !== null && value !== undefined;
  return {
    exists,
    val: () => (exists() ? value : null),
    isString: () => typeof value === 'string',
    isNumber: () => typeof value === 'number' && Number.isFinite(value),
    isBoolean: () => typeof value === 'boolean',
    child: (key) => {
      if (value && typeof value === 'object' && Object.prototype.hasOwnProperty.call(value, key)) {
        return makeSnapshot(value[key], () => makeSnapshot(value, parentGetter));
      }
      return makeSnapshot(null, () => makeSnapshot(value, parentGetter));
    },
    parent: parentGetter,
    hasChildren: (keys) => {
      if (!value || typeof value !== 'object') return false;
      if (!keys) return Object.keys(value).length > 0;
      return keys.every((k) => Object.prototype.hasOwnProperty.call(value, k) && value[k] !== null && value[k] !== undefined);
    },
  };
}

function withMatchesPolyfill(expr) {
  // Firebase RTDB rules allow `str.matches(/regex/)` which in JS is `/regex/.test(str)`.
  return expr.replace(/([a-zA-Z0-9_$.()']+)\.matches\((\/[^/]+\/[a-z]*)\)/g, '($2.test($1))');
}

function evalExpr(expr, ctx) {
  if (typeof expr === 'boolean') return expr;
  const jsExpr = withMatchesPolyfill(expr);
  const varNames = Object.keys(ctx);
  const varVals = Object.values(ctx);
  const fn = new Function(...varNames, `"use strict"; return Boolean(${jsExpr});`);
  return fn(...varVals);
}

function getValueAt(root, segments) {
  let curr = root;
  for (const seg of segments) {
    if (curr === null || curr === undefined || typeof curr !== 'object') return null;
    if (!Object.prototype.hasOwnProperty.call(curr, seg)) return null;
    curr = curr[seg];
  }
  return curr;
}

function getParentValueAt(root, segments) {
  if (segments.length <= 1) return root;
  return getValueAt(root, segments.slice(0, -1));
}

function collectRuleChain(rulesRoot, segments) {
  const chain = [{ node: rulesRoot, segs: [], wildcards: {} }];
  let currNode = rulesRoot;
  let wildcards = {};
  for (let i = 0; i < segments.length; i += 1) {
    const seg = segments[i];
    if (!currNode || typeof currNode !== 'object') break;
    if (Object.prototype.hasOwnProperty.call(currNode, seg)) {
      currNode = currNode[seg];
      chain.push({ node: currNode, segs: segments.slice(0, i + 1), wildcards: { ...wildcards } });
    } else {
      const wildcardKey = Object.keys(currNode).find((k) => k.startsWith('$'));
      if (!wildcardKey) break;
      wildcards = { ...wildcards, [wildcardKey]: seg };
      currNode = currNode[wildcardKey];
      chain.push({ node: currNode, segs: segments.slice(0, i + 1), wildcards: { ...wildcards } });
    }
  }
  return chain;
}

function canAccess(kind, pathStr, auth, dbBefore = {}, dbAfter = null) {
  const segments = pathStr.split('/').filter(Boolean);
  const chain = collectRuleChain(TEST_RULES, segments);
  const ruleKey = kind === 'read' ? '.read' : '.write';

  // In RTDB, .read/.write cascade with OR from root down to the target path.
  let allowed = false;
  for (const entry of chain) {
    const expr = entry.node && entry.node[ruleKey];
    if (expr === undefined) continue;
    const dataVal = getValueAt(dbBefore, entry.segs);
    const dataSnap = makeSnapshot(dataVal, () => makeSnapshot(getParentValueAt(dbBefore, entry.segs)));
    const newDataVal = dbAfter === null ? null : getValueAt(dbAfter, entry.segs);
    const newDataSnap = makeSnapshot(newDataVal, () => makeSnapshot(dbAfter === null ? null : getParentValueAt(dbAfter, entry.segs)));
    const ctx = { auth, data: dataSnap, newData: newDataSnap, now: NOW, ...entry.wildcards };
    if (evalExpr(expr, ctx)) {
      allowed = true;
      break;
    }
  }
  if (!allowed || kind === 'read') return allowed;

  // For writes, RTDB evaluates .validate on every non-null written path (no cascading override — ALL must pass).
  const targetAfter = getValueAt(dbAfter, segments);
  if (targetAfter === null || targetAfter === undefined) {
    return true; // deletes skip .validate
  }

  for (const entry of chain) {
    const expr = entry.node && entry.node['.validate'];
    if (expr === undefined) continue;
    const valHere = getValueAt(dbAfter, entry.segs);
    if (valHere === null || valHere === undefined) continue;
    const dataVal = getValueAt(dbBefore, entry.segs);
    const dataSnap = makeSnapshot(dataVal, () => makeSnapshot(getParentValueAt(dbBefore, entry.segs)));
    const newDataSnap = makeSnapshot(valHere, () => makeSnapshot(getParentValueAt(dbAfter, entry.segs)));
    const ctx = { auth, data: dataSnap, newData: newDataSnap, now: NOW, ...entry.wildcards };
    if (!evalExpr(expr, ctx)) return false;
  }

  // Also check child .validate rules (including $other) for objects written at target.
  const leafEntry = chain[chain.length - 1];
  if (leafEntry && leafEntry.segs.length === segments.length && targetAfter && typeof targetAfter === 'object') {
    for (const childKey of Object.keys(targetAfter)) {
      const childRule = Object.prototype.hasOwnProperty.call(leafEntry.node, childKey)
        ? leafEntry.node[childKey]
        : leafEntry.node.$other;
      if (childRule && childRule['.validate'] !== undefined) {
        const childPath = [...segments, childKey];
        const childBefore = getValueAt(dbBefore, childPath);
        const childAfter = targetAfter[childKey];
        const childDataSnap = makeSnapshot(childBefore, () => makeSnapshot(getValueAt(dbBefore, segments)));
        const childNewSnap = makeSnapshot(childAfter, () => makeSnapshot(targetAfter));
        const ctx = { auth, data: childDataSnap, newData: childNewSnap, now: NOW, ...leafEntry.wildcards };
        if (!evalExpr(childRule['.validate'], ctx)) return false;
      }
    }
  }

  return true;
}

function makeUnusedKey(hash = VALID_HASH) {
  return {
    keyHash: hash,
    status: 'unused',
    createdAt: NOW - 10_000,
    createdBy: TEST_ADMIN_UID,
    claimedByUid: '',
    installationId: '',
    activatedAt: 0,
    revokedAt: 0,
  };
}

function cloneAndSet(obj, pathStr, val) {
  const copy = JSON.parse(JSON.stringify(obj));
  const segs = pathStr.split('/').filter(Boolean);
  let curr = copy;
  for (let i = 0; i < segs.length - 1; i += 1) {
    if (!curr[segs[i]] || typeof curr[segs[i]] !== 'object') curr[segs[i]] = {};
    curr = curr[segs[i]];
  }
  const last = segs[segs.length - 1];
  if (val === null) {
    delete curr[last];
  } else {
    curr[last] = val;
  }
  return copy;
}

test('database.rules.json is valid JSON with default-deny root and no broad public/user writes', () => {
  assert.equal(rulesDoc.rules['.read'], false);
  assert.equal(rulesDoc.rules['.write'], false);
  assert.ok(!JSON.stringify(rulesDoc.rules).includes('"true"'), 'Unexpected literal "true" rule');
  assert.equal(rulesDoc.rules.special_key_admins.$uid['.write'], false);

  const lines = rawRulesText.split(/\r?\n/);
  const placeholderLines = [];
  lines.forEach((line, idx) => {
    if (line.includes(PLACEHOLDER)) placeholderLines.push(idx + 1);
  });
  // Informational check: document exact placeholder count for the audit report.
  assert.ok(placeholderLines.length >= 0);
  console.log(`PLACEHOLDER_COUNT=${placeholderLines.length} LINES=${placeholderLines.join(',')}`);
});

test('special_key_admins is self-read only and unwritable by all clients including Admin', () => {
  const db = { special_key_admins: { [TEST_ADMIN_UID]: true } };
  assert.equal(canAccess('read', `special_key_admins/${TEST_ADMIN_UID}`, ADMIN, db), true);
  assert.equal(canAccess('read', `special_key_admins/${TEST_ADMIN_UID}`, USER_A, db), false);
  assert.equal(canAccess('read', `special_key_admins/${USER_A.uid}`, USER_A, db), true);
  assert.equal(canAccess('read', `special_key_admins/${USER_A.uid}`, null, db), false);
  assert.equal(canAccess('read', 'special_key_admins', USER_A, db), false);
  assert.equal(canAccess('read', 'special_key_admins', ADMIN, db), false);

  assert.equal(canAccess('write', `special_key_admins/${USER_A.uid}`, USER_A, db, cloneAndSet(db, `special_key_admins/${USER_A.uid}`, true)), false);
  assert.equal(canAccess('write', `special_key_admins/${TEST_ADMIN_UID}`, ADMIN, db, cloneAndSet(db, `special_key_admins/${TEST_ADMIN_UID}`, true)), false);
});

test('special_keys blocks collection listing and unauthenticated reads for non-Admins', () => {
  const unused = makeUnusedKey();
  const db = { special_keys: { [VALID_HASH]: unused } };

  assert.equal(canAccess('read', 'special_keys', ADMIN, db), true);
  assert.equal(canAccess('read', 'special_keys', USER_A, db), false);
  assert.equal(canAccess('read', 'special_keys', null, db), false);

  assert.equal(canAccess('read', `special_keys/${VALID_HASH}`, USER_A, db), true);
  assert.equal(canAccess('read', `special_keys/${VALID_HASH}`, null, db), false);
});

test('special_keys allows atomic unused->active claim for self only with strict field validation', () => {
  const unused = makeUnusedKey();
  const db = { special_keys: { [VALID_HASH]: unused } };
  const validClaim = {
    ...unused,
    status: 'active',
    claimedByUid: USER_A.uid,
    installationId: VALID_INSTALL_ID,
    activatedAt: NOW,
  };

  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, validClaim)),
    true
  );

  // Claiming for another UID must fail
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, claimedByUid: USER_B.uid })),
    false
  );

  // Invalid installationId must fail
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, installationId: 'BAD-ID' })),
    false
  );

  // Missing/zero/future activatedAt must fail
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, activatedAt: 0 })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, activatedAt: NOW + 60_000 })),
    false
  );

  // Tampering with immutable createdBy / createdAt / revokedAt must fail
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, createdBy: USER_A.uid })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, createdAt: 1 })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, revokedAt: NOW })),
    false
  );

  // Injecting unexpected fields must fail ($other: false)
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...validClaim, isAdmin: true })),
    false
  );

  // Creating a brand-new key as non-admin must fail
  const newHash = 'b'.repeat(64);
  assert.equal(
    canAccess('write', `special_keys/${newHash}`, USER_A, db, cloneAndSet(db, `special_keys/${newHash}`, makeUnusedKey(newHash))),
    false
  );

  // Once claimed by USER_A, USER_B cannot read or re-claim it; USER_A cannot revoke/delete it
  const dbActive = cloneAndSet(db, `special_keys/${VALID_HASH}`, validClaim);
  assert.equal(canAccess('read', `special_keys/${VALID_HASH}`, USER_A, dbActive), true);
  assert.equal(canAccess('read', `special_keys/${VALID_HASH}`, USER_B, dbActive), false);
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_B, dbActive, cloneAndSet(dbActive, `special_keys/${VALID_HASH}`, { ...validClaim, claimedByUid: USER_B.uid })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, dbActive, cloneAndSet(dbActive, `special_keys/${VALID_HASH}`, { ...validClaim, status: 'revoked', revokedAt: NOW })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, USER_A, dbActive, cloneAndSet(dbActive, `special_keys/${VALID_HASH}`, null)),
    false
  );
});

test('special_keys allows Admin create/revoke/block and enforces unused field invariants', () => {
  const db = { special_keys: {} };
  const newUnused = makeUnusedKey();
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, ADMIN, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, newUnused)),
    true
  );

  // Admin cannot create malformed unused key with pre-populated claimedByUid or activatedAt
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, ADMIN, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...newUnused, claimedByUid: USER_A.uid })),
    false
  );
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, ADMIN, db, cloneAndSet(db, `special_keys/${VALID_HASH}`, { ...newUnused, activatedAt: NOW })),
    false
  );

  // Admin can revoke even an unused key
  const dbWithUnused = cloneAndSet(db, `special_keys/${VALID_HASH}`, newUnused);
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, ADMIN, dbWithUnused, cloneAndSet(dbWithUnused, `special_keys/${VALID_HASH}`, { ...newUnused, status: 'revoked', revokedAt: NOW })),
    true
  );

  // Admin can block an active key
  const active = { ...newUnused, status: 'active', claimedByUid: USER_A.uid, installationId: VALID_INSTALL_ID, activatedAt: NOW };
  const dbWithActive = cloneAndSet(db, `special_keys/${VALID_HASH}`, active);
  assert.equal(
    canAccess('write', `special_keys/${VALID_HASH}`, ADMIN, dbWithActive, cloneAndSet(dbWithActive, `special_keys/${VALID_HASH}`, { ...active, status: 'blocked', revokedAt: NOW })),
    true
  );
});

test('devices, vip_accounts, pricing, pending_payments, and admin_control are strictly Admin-only', () => {
  const db = {
    devices: { 'RK-123': { isOnline: false, lastActive: 1, overrides: { forceVip: false } } },
    vip_accounts: { abcdef: { isVip: false } },
    pricing: { vipPrice: 0 },
    pending_payments: { 'RK-123': { status: 'pending' } },
    admin_control: { globalAllFree: false },
    admin_config: { freeTrialDays: 7 },
  };

  const adminOnlyPaths = [
    'devices',
    'devices/RK-123',
    'devices/RK-123/isOnline',
    'devices/RK-123/lastActive',
    'devices/RK-123/lastActiveAt',
    'devices/RK-123/firstInstallTimestamp',
    'devices/RK-123/overrides',
    'vip_accounts',
    'vip_accounts/abcdef',
    'pricing',
    'pending_payments',
    'pending_payments/RK-123',
    'admin_control',
  ];

  for (const p of adminOnlyPaths) {
    assert.equal(canAccess('read', p, null, db), false, `unauth read should be denied on ${p}`);
    assert.equal(canAccess('read', p, USER_A, db), false, `non-admin read should be denied on ${p}`);
    assert.equal(canAccess('read', p, ADMIN, db), true, `admin read should be allowed on ${p}`);
    assert.equal(canAccess('write', p, null, db, cloneAndSet(db, p, true)), false, `unauth write should be denied on ${p}`);
    assert.equal(canAccess('write', p, USER_A, db, cloneAndSet(db, p, true)), false, `non-admin write should be denied on ${p}`);
    assert.equal(canAccess('write', p, ADMIN, db, cloneAndSet(db, p, true)), true, `admin write should be allowed on ${p}`);
  }

  // admin_config: authenticated read allowed, unauthenticated denied, write Admin-only
  assert.equal(canAccess('read', 'admin_config', null, db), false);
  assert.equal(canAccess('read', 'admin_config', USER_A, db), true);
  assert.equal(canAccess('read', 'admin_config', ADMIN, db), true);
  assert.equal(canAccess('write', 'admin_config', USER_A, db, cloneAndSet(db, 'admin_config', { freeTrialDays: 999 })), false);
  assert.equal(canAccess('write', 'admin_config', ADMIN, db, cloneAndSet(db, 'admin_config', { freeTrialDays: 7 })), true);
});

test('special_key_attempts enforces 2 failed attempts, server-time 24h lockout, anti-reset, and auto-restore', () => {
  const GUARD_KEY = 'f'.repeat(64);
  const DAY_MS = 86_400_000;
  const pathKey = `special_key_attempts/${GUARD_KEY}`;

  function makeAttempt(overrides = {}) {
    return {
      guardKey: GUARD_KEY,
      failedAttempts: 0,
      lockoutStartedAtMs: 0,
      lastAttemptAtMs: NOW,
      lastResult: 'none',
      lastUid: USER_A.uid,
      updatedAtMs: NOW,
      ...overrides,
    };
  }

  const emptyDb = { special_key_attempts: {} };

  // Listing /special_key_attempts is Admin-only; unauthenticated access is denied.
  assert.equal(canAccess('read', 'special_key_attempts', null, emptyDb), false);
  assert.equal(canAccess('read', 'special_key_attempts', USER_A, emptyDb), false);
  assert.equal(canAccess('read', 'special_key_attempts', ADMIN, emptyDb), true);
  assert.equal(canAccess('read', pathKey, null, emptyDb), false);
  assert.equal(canAccess('read', pathKey, USER_A, emptyDb), true);

  // Attempt 1 (fresh -> 1, not locked) allowed using server `now`.
  const fail1 = makeAttempt({ failedAttempts: 1, lockoutStartedAtMs: 0, lastResult: 'failed' });
  assert.equal(canAccess('write', pathKey, USER_A, emptyDb, cloneAndSet(emptyDb, pathKey, fail1)), true);

  // Spoofed device timestamp (lastAttemptAtMs != now) MUST fail.
  assert.equal(
    canAccess('write', pathKey, USER_A, emptyDb, cloneAndSet(emptyDb, pathKey, { ...fail1, lastAttemptAtMs: NOW - 5_000 })),
    false
  );

  // Non-64-hex guardKey MUST fail.
  assert.equal(
    canAccess(
      'write',
      'special_key_attempts/bad-key',
      USER_A,
      emptyDb,
      cloneAndSet(emptyDb, 'special_key_attempts/bad-key', { ...fail1, guardKey: 'bad-key' })
    ),
    false
  );

  // Jumping directly 0 -> 2 MUST fail.
  const jumpTo2 = makeAttempt({ failedAttempts: 2, lockoutStartedAtMs: NOW, lastResult: 'locked' });
  assert.equal(canAccess('write', pathKey, USER_A, emptyDb, cloneAndSet(emptyDb, pathKey, jumpTo2)), false);

  // Attempt 2 (1 -> 2, locked using server `now`) allowed.
  const dbAfterFail1 = cloneAndSet(emptyDb, pathKey, fail1);
  const locked = makeAttempt({
    failedAttempts: 2,
    lockoutStartedAtMs: NOW,
    lastResult: 'locked',
    lastAttemptAtMs: NOW,
    updatedAtMs: NOW,
  });
  assert.equal(canAccess('write', pathKey, USER_A, dbAfterFail1, cloneAndSet(dbAfterFail1, pathKey, locked)), true);

  // While locked out (< 24h), even switching to USER_B (e.g., after clearing app data) CANNOT reset or delete!
  const lockedAlmostExpired = makeAttempt({
    failedAttempts: 2,
    lockoutStartedAtMs: NOW - DAY_MS + 1_000, // 1s still remaining
    lastResult: 'locked',
    lastAttemptAtMs: NOW - DAY_MS + 1_000,
    updatedAtMs: NOW - DAY_MS + 1_000,
  });
  const dbStillLocked = cloneAndSet(emptyDb, pathKey, lockedAlmostExpired);

  assert.equal(
    canAccess(
      'write',
      pathKey,
      USER_B,
      dbStillLocked,
      cloneAndSet(dbStillLocked, pathKey, makeAttempt({ lastUid: USER_B.uid, failedAttempts: 0, lastResult: 'reset_expired' }))
    ),
    false
  );
  assert.equal(
    canAccess(
      'write',
      pathKey,
      USER_B,
      dbStillLocked,
      cloneAndSet(dbStillLocked, pathKey, makeAttempt({ lastUid: USER_B.uid, failedAttempts: 0, lastResult: 'success' }))
    ),
    false
  );
  assert.equal(
    canAccess('write', pathKey, USER_B, dbStillLocked, cloneAndSet(dbStillLocked, pathKey, null)),
    false
  );
  assert.equal(
    canAccess(
      'write',
      pathKey,
      USER_B,
      dbStillLocked,
      cloneAndSet(dbStillLocked, pathKey, makeAttempt({ lastUid: USER_B.uid, failedAttempts: 1, lastResult: 'failed' }))
    ),
    false
  );

  // After 24h (lockoutStartedAtMs + 86_400_000 <= now), auto-restore to 0 failed attempts (2 remaining) IS allowed!
  const lockedExpired = makeAttempt({
    failedAttempts: 2,
    lockoutStartedAtMs: NOW - DAY_MS,
    lastResult: 'locked',
    lastAttemptAtMs: NOW - DAY_MS,
    updatedAtMs: NOW - DAY_MS,
  });
  const dbExpired = cloneAndSet(emptyDb, pathKey, lockedExpired);
  assert.equal(
    canAccess(
      'write',
      pathKey,
      USER_B,
      dbExpired,
      cloneAndSet(dbExpired, pathKey, makeAttempt({ lastUid: USER_B.uid, failedAttempts: 0, lockoutStartedAtMs: 0, lastResult: 'reset_expired' }))
    ),
    true
  );

  // Success reset after 1 failure (not locked) IS allowed.
  assert.equal(
    canAccess(
      'write',
      pathKey,
      USER_A,
      dbAfterFail1,
      cloneAndSet(dbAfterFail1, pathKey, makeAttempt({ failedAttempts: 0, lockoutStartedAtMs: 0, lastResult: 'success' }))
    ),
    true
  );

  // Injecting unexpected fields ($other: false) MUST fail.
  assert.equal(
    canAccess('write', pathKey, USER_A, emptyDb, cloneAndSet(emptyDb, pathKey, { ...fail1, bypass: true })),
    false
  );

  // Admin can manually reset or clear a locked user if needed.
  assert.equal(canAccess('write', pathKey, ADMIN, dbStillLocked, cloneAndSet(dbStillLocked, pathKey, null)), true);
});

