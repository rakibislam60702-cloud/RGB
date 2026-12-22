"use strict";

const crypto = require("crypto");

const COLLECTION_SPECIAL_KEYS = "special_keys";
const COLLECTION_SPECIAL_ENTITLEMENTS = "special_entitlements";
const COLLECTION_RATE_LIMITS = "special_key_rate_limits";
const COLLECTION_AUDIT_LOGS = "special_key_audit_logs";

const STATUS_UNUSED = "unused";
const STATUS_ACTIVATED = "activated";
const STATUS_REVOKED = "revoked";
const STATUS_BLOCKED = "blocked";

const ENTITLEMENT_TYPE_SPECIAL_KEY = "special_key_ad_free";

const RESULT_STATUS = Object.freeze({
  SUCCESS: "SUCCESS",
  INVALID_KEY: "INVALID_KEY",
  ALREADY_USED: "ALREADY_USED",
  BOUND_TO_ANOTHER_INSTALLATION: "BOUND_TO_ANOTHER_INSTALLATION",
  REVOKED: "REVOKED",
  BLOCKED: "BLOCKED",
  RATE_LIMITED: "RATE_LIMITED",
  SERVER_ERROR: "SERVER_ERROR",
});

const MESSAGES = Object.freeze({
  SUCCESS_TITLE: "Special Access Activated!",
  SUCCESS_DESC: "Your keyboard is now ad-free.",
  INVALID_KEY: "This Special Key is not valid.",
  BOUND_OTHER: "This key has already been activated on another installation.",
  REVOKED: "This Special Key has been revoked.",
  BLOCKED: "This Special Key has been blocked.",
  RATE_LIMITED: "Too many failed attempts. Please wait a few minutes and try again.",
  SERVER_ERROR: "Unable to verify Special Key right now. Please try again.",
});

const INSTALL_ID_REGEX = /^ZK-[A-F0-9]{16}$/;
const KEY_HASH_REGEX = /^[a-f0-9]{64}$/;
const MAX_BATCH_SIZE = 50;
const MIN_KEY_LENGTH = 8;
const MAX_KEY_LENGTH = 64;
const MAX_NOTE_LENGTH = 120;
const MAX_FAILED_ATTEMPTS = 5;
const RATE_LIMIT_WINDOW_MS = 15 * 60 * 1000;
const RATE_LIMIT_LOCKOUT_MS = 15 * 60 * 1000;

// Unambiguous Base32 alphabet (32 chars -> 5 bits per char)
// 26 random chars = 130 bits of entropy (>= 128 bits required).
const KEY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

function normalizeKey(raw) {
  if (typeof raw !== "string") return "";
  return raw.trim().toUpperCase().replace(/\s+/g, "");
}

function extractSuffix(normalizedKey) {
  const clean = normalizedKey.replace(/-/g, "");
  return clean.slice(-4);
}

/**
 * Computes HMAC-SHA256 using the server-only secret key.
 * Never exposed to or derived inside the Android client.
 */
function hmacHashKey(rawKey, hmacSecret) {
  if (!hmacSecret || typeof hmacSecret !== "string" || hmacSecret.length < 16) {
    throw new Error("SPECIAL_KEY_HMAC_SECRET is missing or too short (min 16 chars).");
  }
  const normalized = normalizeKey(rawKey);
  return crypto.createHmac("sha256", hmacSecret).update(normalized, "utf8").digest("hex");
}

/**
 * Generates a unique Special Key with >= 128 bits of cryptographic entropy.
 * 16 random bytes = 128 bits -> 26 Base32 characters grouped as ZARA-XXXXX-XXXXX-XXXXX-XXXXX-XXXXXX.
 */
function generateSpecialKeyString() {
  const bytes = crypto.randomBytes(16); // 128 bits
  let value = BigInt("0x" + bytes.toString("hex"));
  const chars = [];
  for (let i = 0; i < 26; i++) {
    chars.push(KEY_ALPHABET[Number(value & 31n)]);
    value >>= 5n;
  }
  const raw = chars.join("");
  return `ZARA-${raw.slice(0, 5)}-${raw.slice(5, 10)}-${raw.slice(10, 15)}-${raw.slice(15, 20)}-${raw.slice(20, 26)}`;
}

function isValidInstallationId(id) {
  return typeof id === "string" && INSTALL_ID_REGEX.test(id.trim());
}

function isValidKeyHash(hash) {
  return typeof hash === "string" && KEY_HASH_REGEX.test(hash.trim().toLowerCase());
}

function assertAuthenticated(auth) {
  if (!auth || !auth.uid || typeof auth.uid !== "string" || auth.uid.trim().length === 0) {
    const err = new Error("Authentication required.");
    err.code = "unauthenticated";
    throw err;
  }
  return auth.uid.trim();
}

function assertAdmin(auth) {
  const uid = assertAuthenticated(auth);
  if (!auth.token || auth.token.admin !== true) {
    const err = new Error("Administrator authorization required (admin custom claim missing).");
    err.code = "permission-denied";
    throw err;
  }
  return uid;
}

function sanitizeKeyForAdmin(docId, data) {
  return {
    keyHash: docId,
    keySuffix: data.keySuffix || "",
    status: data.status || STATUS_REVOKED,
    boundInstallationId: data.boundInstallationId || "",
    boundInstallationUid: data.boundInstallationUid || "",
    createdAtMs: Number(data.createdAtMs || 0),
    activatedAtMs: Number(data.activatedAtMs || 0),
    updatedAtMs: Number(data.updatedAtMs || 0),
    revokedAtMs: Number(data.revokedAtMs || 0),
    blockedAtMs: Number(data.blockedAtMs || 0),
    note: data.note || "",
    createdBy: data.createdBy || "",
  };
}

function sanitizeEntitlementForClient(data) {
  if (!data) {
    return {
      active: false,
      entitlementType: ENTITLEMENT_TYPE_SPECIAL_KEY,
      status: "none",
      keySuffix: "",
      installationId: "",
      activatedAtMs: 0,
      updatedAtMs: 0,
    };
  }
  const active = data.active === true && data.status === "active";
  return {
    active,
    entitlementType: data.entitlementType || ENTITLEMENT_TYPE_SPECIAL_KEY,
    status: active ? "active" : (data.status || "revoked"),
    keySuffix: active ? (data.keySuffix || "") : "",
    installationId: data.installationId || "",
    activatedAtMs: Number(data.activatedAtMs || 0),
    updatedAtMs: Number(data.updatedAtMs || 0),
  };
}

async function recordFailedAttempt(tx, rateRef, existingRate, nowMs) {
  const windowStart = Number(existingRate?.windowStartMs || 0);
  const inWindow = windowStart > 0 && (nowMs - windowStart) < RATE_LIMIT_WINDOW_MS;
  const failedCount = inWindow ? Number(existingRate?.failedCount || 0) + 1 : 1;
  const lockoutUntilMs = failedCount >= MAX_FAILED_ATTEMPTS ? nowMs + RATE_LIMIT_LOCKOUT_MS : 0;

  tx.set(rateRef, {
    failedCount,
    windowStartMs: inWindow ? windowStart : nowMs,
    lockoutUntilMs,
    updatedAtMs: nowMs,
  });
}

function createAuditEntry(tx, db, { action, actorUid, keyHash, keySuffix, targetUid, installationId, note, nowMs }) {
  const logRef = db.collection(COLLECTION_AUDIT_LOGS).doc();
  tx.set(logRef, {
    action,
    actorUid,
    keyHash: keyHash || "",
    keySuffix: keySuffix || "",
    targetUid: targetUid || "",
    installationId: installationId || "",
    note: typeof note === "string" ? note.trim().slice(0, MAX_NOTE_LENGTH) : "",
    createdAtMs: nowMs,
  });
}

/**
 * Core backend-authoritative Special Key service.
 * Dependencies are injected so unit tests run locally with zero external credentials.
 */
function createSpecialKeyService({
  db,
  hmacSecret,
  nowProvider = () => Date.now(),
  serverTimestamp = () => new Date(),
  keyGenerator = generateSpecialKeyString,
}) {
  async function activateSpecialKey({ auth, data }) {
    const uid = assertAuthenticated(auth);
    const installationId = typeof data?.installationId === "string" ? data.installationId.trim() : "";
    const normalizedKey = normalizeKey(data?.specialKey);

    if (!isValidInstallationId(installationId)) {
      return {
        status: RESULT_STATUS.SERVER_ERROR,
        message: "Invalid installation identifier.",
      };
    }

    if (!normalizedKey || normalizedKey.length < MIN_KEY_LENGTH || normalizedKey.length > MAX_KEY_LENGTH) {
      return {
        status: RESULT_STATUS.INVALID_KEY,
        message: MESSAGES.INVALID_KEY,
      };
    }

    const keyHash = hmacHashKey(normalizedKey, hmacSecret);
    const nowMs = nowProvider();
    const rateRef = db.collection(COLLECTION_RATE_LIMITS).doc(uid);
    const keyRef = db.collection(COLLECTION_SPECIAL_KEYS).doc(keyHash);
    const entRef = db.collection(COLLECTION_SPECIAL_ENTITLEMENTS).doc(uid);

    try {
      return await db.runTransaction(async (tx) => {
        const rateSnap = await tx.get(rateRef);
        const rateData = rateSnap.exists ? rateSnap.data() : null;
        if (rateData && Number(rateData.lockoutUntilMs || 0) > nowMs) {
          return {
            status: RESULT_STATUS.RATE_LIMITED,
            message: MESSAGES.RATE_LIMITED,
            retryAfterMs: Number(rateData.lockoutUntilMs) - nowMs,
          };
        }

        const keySnap = await tx.get(keyRef);
        if (!keySnap.exists) {
          await recordFailedAttempt(tx, rateRef, rateData, nowMs);
          return {
            status: RESULT_STATUS.INVALID_KEY,
            message: MESSAGES.INVALID_KEY,
          };
        }

        const keyData = keySnap.data() || {};
        const keyStatus = keyData.status;
        const boundUid = keyData.boundInstallationUid || "";
        const boundInstallId = keyData.boundInstallationId || "";
        const keySuffix = keyData.keySuffix || extractSuffix(normalizedKey);

        if (keyStatus === STATUS_REVOKED) {
          await recordFailedAttempt(tx, rateRef, rateData, nowMs);
          return {
            status: RESULT_STATUS.REVOKED,
            message: MESSAGES.REVOKED,
          };
        }

        if (keyStatus === STATUS_BLOCKED) {
          await recordFailedAttempt(tx, rateRef, rateData, nowMs);
          return {
            status: RESULT_STATUS.BLOCKED,
            message: MESSAGES.BLOCKED,
          };
        }

        if (keyStatus === STATUS_ACTIVATED) {
          // Idempotent success only for the exact same Auth UID + installation ID.
          if (boundUid === uid && boundInstallId === installationId) {
            const entSnap = await tx.get(entRef);
            const entData = entSnap.exists ? entSnap.data() : {
              entitlementType: ENTITLEMENT_TYPE_SPECIAL_KEY,
              active: true,
              status: "active",
              keySuffix,
              installationId,
              activatedAtMs: Number(keyData.activatedAtMs || nowMs),
              updatedAtMs: nowMs,
            };
            if (!entSnap.exists || entData.active !== true) {
              const repaired = {
                entitlementType: ENTITLEMENT_TYPE_SPECIAL_KEY,
                active: true,
                status: "active",
                keyHash,
                keySuffix,
                installationId,
                activatedAtMs: Number(keyData.activatedAtMs || nowMs),
                updatedAtMs: nowMs,
                updatedAt: serverTimestamp(),
              };
              tx.set(entRef, repaired);
              return {
                status: RESULT_STATUS.SUCCESS,
                title: MESSAGES.SUCCESS_TITLE,
                message: MESSAGES.SUCCESS_DESC,
                alreadyActiveOnThisInstallation: true,
                entitlement: sanitizeEntitlementForClient(repaired),
              };
            }
            return {
              status: RESULT_STATUS.SUCCESS,
              title: MESSAGES.SUCCESS_TITLE,
              message: MESSAGES.SUCCESS_DESC,
              alreadyActiveOnThisInstallation: true,
              entitlement: sanitizeEntitlementForClient(entData),
            };
          }

          await recordFailedAttempt(tx, rateRef, rateData, nowMs);
          return {
            status: boundUid !== "" && boundUid !== uid
              ? RESULT_STATUS.BOUND_TO_ANOTHER_INSTALLATION
              : RESULT_STATUS.ALREADY_USED,
            message: MESSAGES.BOUND_OTHER,
          };
        }

        if (keyStatus !== STATUS_UNUSED) {
          await recordFailedAttempt(tx, rateRef, rateData, nowMs);
          return {
            status: RESULT_STATUS.INVALID_KEY,
            message: MESSAGES.INVALID_KEY,
          };
        }

        // Atomic claim: bind key to this authenticated UID and installation ID.
        tx.update(keyRef, {
          status: STATUS_ACTIVATED,
          boundInstallationUid: uid,
          boundInstallationId: installationId,
          activatedAtMs: nowMs,
          activatedAt: serverTimestamp(),
          updatedAtMs: nowMs,
          updatedAt: serverTimestamp(),
        });

        const entitlementDoc = {
          entitlementType: ENTITLEMENT_TYPE_SPECIAL_KEY,
          active: true,
          status: "active",
          keyHash,
          keySuffix,
          installationId,
          activatedAtMs: nowMs,
          updatedAtMs: nowMs,
          activatedAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        tx.set(entRef, entitlementDoc);

        // Reset failed attempt counter on valid activation.
        if (rateSnap.exists) {
          tx.delete(rateRef);
        }

        return {
          status: RESULT_STATUS.SUCCESS,
          title: MESSAGES.SUCCESS_TITLE,
          message: MESSAGES.SUCCESS_DESC,
          alreadyActiveOnThisInstallation: false,
          entitlement: sanitizeEntitlementForClient(entitlementDoc),
        };
      });
    } catch (err) {
      if (err && (err.code === "unauthenticated" || err.code === "permission-denied")) {
        throw err;
      }
      return {
        status: RESULT_STATUS.SERVER_ERROR,
        message: MESSAGES.SERVER_ERROR,
      };
    }
  }

  async function getMyEntitlement({ auth, data }) {
    const uid = assertAuthenticated(auth);
    const requestedInstallId = typeof data?.installationId === "string" ? data.installationId.trim() : "";
    const entSnap = await db.collection(COLLECTION_SPECIAL_ENTITLEMENTS).doc(uid).get();
    if (!entSnap.exists) {
      return { entitlement: sanitizeEntitlementForClient(null) };
    }
    const entData = entSnap.data() || {};

    // Cross-check backing key doc so revocations/blocks/resets take effect immediately.
    let active = entData.active === true && entData.status === "active";
    let status = active ? "active" : (entData.status || "revoked");
    if (entData.keyHash && isValidKeyHash(entData.keyHash)) {
      const keySnap = await db.collection(COLLECTION_SPECIAL_KEYS).doc(entData.keyHash).get();
      if (!keySnap.exists) {
        active = false;
        status = STATUS_REVOKED;
      } else {
        const keyData = keySnap.data() || {};
        if (
          keyData.status !== STATUS_ACTIVATED ||
          keyData.boundInstallationUid !== uid ||
          (requestedInstallId && keyData.boundInstallationId && keyData.boundInstallationId !== requestedInstallId)
        ) {
          active = false;
          status = keyData.status === STATUS_BLOCKED ? STATUS_BLOCKED : STATUS_REVOKED;
        }
      }
    }

    return {
      entitlement: sanitizeEntitlementForClient({
        ...entData,
        active,
        status,
      }),
    };
  }

  async function generateSpecialKeys({ auth, data }) {
    const adminUid = assertAdmin(auth);
    const requestedCount = Number(data?.count || 1);
    const count = Math.max(1, Math.min(MAX_BATCH_SIZE, Number.isFinite(requestedCount) ? Math.floor(requestedCount) : 1));
    const note = typeof data?.note === "string" ? data.note.trim().slice(0, MAX_NOTE_LENGTH) : "";
    const nowMs = nowProvider();

    const generated = [];
    const seen = new Set();
    while (generated.length < count) {
      const rawKey = keyGenerator();
      const keyHash = hmacHashKey(rawKey, hmacSecret);
      if (seen.has(keyHash)) continue;
      seen.add(keyHash);
      generated.push({ rawKey, keyHash, keySuffix: extractSuffix(rawKey) });
    }

    const resultItems = await db.runTransaction(async (tx) => {
      const out = [];
      for (const item of generated) {
        const keyRef = db.collection(COLLECTION_SPECIAL_KEYS).doc(item.keyHash);
        const docData = {
          keySuffix: item.keySuffix,
          status: STATUS_UNUSED,
          boundInstallationUid: "",
          boundInstallationId: "",
          createdAtMs: nowMs,
          activatedAtMs: 0,
          revokedAtMs: 0,
          blockedAtMs: 0,
          updatedAtMs: nowMs,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
          createdBy: adminUid,
          note,
        };
        // CRITICAL: Never store rawKey in Firestore — returned ONCE to Admin right here.
        tx.set(keyRef, docData);
        out.push({
          rawKey: item.rawKey,
          record: sanitizeKeyForAdmin(item.keyHash, docData),
        });
      }
      createAuditEntry(tx, db, {
        action: "generate",
        actorUid: adminUid,
        note: `count=${out.length}${note ? ` note=${note}` : ""}`,
        nowMs,
      });
      return out;
    });

    return { keys: resultItems };
  }

  async function listSpecialKeys({ auth, data }) {
    assertAdmin(auth);
    const statusFilter = typeof data?.status === "string" ? data.status.trim().toLowerCase() : "";
    const search = typeof data?.search === "string" ? data.search.trim().toLowerCase() : "";
    const maxItems = Math.max(1, Math.min(200, Number(data?.limit || 100)));

    const snap = await db.collection(COLLECTION_SPECIAL_KEYS).get();
    let records = snap.docs.map((doc) => sanitizeKeyForAdmin(doc.id, doc.data() || {}));

    if (statusFilter && statusFilter !== "all") {
      records = records.filter((r) => r.status === statusFilter);
    }
    if (search) {
      records = records.filter((r) =>
        r.keySuffix.toLowerCase().includes(search) ||
        r.keyHash.toLowerCase().includes(search) ||
        r.boundInstallationId.toLowerCase().includes(search) ||
        r.boundInstallationUid.toLowerCase().includes(search) ||
        r.status.toLowerCase().includes(search) ||
        r.note.toLowerCase().includes(search)
      );
    }

    records.sort((a, b) => b.createdAtMs - a.createdAtMs);
    return { keys: records.slice(0, maxItems) };
  }

  async function transitionKeyStatus({ auth, keyHash, targetStatus, actionName }) {
    const adminUid = assertAdmin(auth);
    const normalizedHash = typeof keyHash === "string" ? keyHash.trim().toLowerCase() : "";
    if (!isValidKeyHash(normalizedHash)) {
      const err = new Error("Invalid keyHash.");
      err.code = "invalid-argument";
      throw err;
    }

    const nowMs = nowProvider();
    const keyRef = db.collection(COLLECTION_SPECIAL_KEYS).doc(normalizedHash);

    const record = await db.runTransaction(async (tx) => {
      const snap = await tx.get(keyRef);
      if (!snap.exists) {
        const err = new Error("Special Key not found.");
        err.code = "not-found";
        throw err;
      }
      const existing = snap.data() || {};
      const boundUid = existing.boundInstallationUid || "";

      const updates = {
        status: targetStatus,
        updatedAtMs: nowMs,
        updatedAt: serverTimestamp(),
      };
      if (targetStatus === STATUS_REVOKED) updates.revokedAtMs = nowMs;
      if (targetStatus === STATUS_BLOCKED) updates.blockedAtMs = nowMs;
      tx.update(keyRef, updates);

      if (boundUid) {
        const entRef = db.collection(COLLECTION_SPECIAL_ENTITLEMENTS).doc(boundUid);
        const entSnap = await tx.get(entRef);
        if (entSnap.exists && entSnap.data()?.keyHash === normalizedHash) {
          tx.update(entRef, {
            active: false,
            status: targetStatus,
            updatedAtMs: nowMs,
            updatedAt: serverTimestamp(),
          });
        }
      }

      createAuditEntry(tx, db, {
        action: actionName,
        actorUid: adminUid,
        keyHash: normalizedHash,
        keySuffix: existing.keySuffix || "",
        targetUid: boundUid,
        installationId: existing.boundInstallationId || "",
        nowMs,
      });

      return sanitizeKeyForAdmin(normalizedHash, { ...existing, ...updates });
    });

    return { record };
  }

  async function revokeSpecialKey({ auth, data }) {
    return transitionKeyStatus({
      auth,
      keyHash: data?.keyHash,
      targetStatus: STATUS_REVOKED,
      actionName: "revoke",
    });
  }

  async function blockSpecialKey({ auth, data }) {
    return transitionKeyStatus({
      auth,
      keyHash: data?.keyHash,
      targetStatus: STATUS_BLOCKED,
      actionName: "block",
    });
  }

  async function resetSpecialKeyBinding({ auth, data }) {
    const adminUid = assertAdmin(auth);
    const normalizedHash = typeof data?.keyHash === "string" ? data.keyHash.trim().toLowerCase() : "";
    const note = typeof data?.note === "string" ? data.note.trim().slice(0, MAX_NOTE_LENGTH) : "Admin reset binding";
    if (!isValidKeyHash(normalizedHash)) {
      const err = new Error("Invalid keyHash.");
      err.code = "invalid-argument";
      throw err;
    }

    const nowMs = nowProvider();
    const keyRef = db.collection(COLLECTION_SPECIAL_KEYS).doc(normalizedHash);

    const record = await db.runTransaction(async (tx) => {
      const snap = await tx.get(keyRef);
      if (!snap.exists) {
        const err = new Error("Special Key not found.");
        err.code = "not-found";
        throw err;
      }
      const existing = snap.data() || {};
      const oldBoundUid = existing.boundInstallationUid || "";
      const oldInstallId = existing.boundInstallationId || "";

      const updates = {
        status: STATUS_UNUSED,
        boundInstallationUid: "",
        boundInstallationId: "",
        activatedAtMs: 0,
        revokedAtMs: 0,
        updatedAtMs: nowMs,
        updatedAt: serverTimestamp(),
      };
      tx.update(keyRef, updates);

      if (oldBoundUid) {
        const entRef = db.collection(COLLECTION_SPECIAL_ENTITLEMENTS).doc(oldBoundUid);
        const entSnap = await tx.get(entRef);
        if (entSnap.exists && entSnap.data()?.keyHash === normalizedHash) {
          tx.update(entRef, {
            active: false,
            status: "binding_reset",
            updatedAtMs: nowMs,
            updatedAt: serverTimestamp(),
          });
        }
      }

      createAuditEntry(tx, db, {
        action: "reset_binding",
        actorUid: adminUid,
        keyHash: normalizedHash,
        keySuffix: existing.keySuffix || "",
        targetUid: oldBoundUid,
        installationId: oldInstallId,
        note,
        nowMs,
      });

      return sanitizeKeyForAdmin(normalizedHash, { ...existing, ...updates });
    });

    return { record };
  }

  async function replaceSpecialKey({ auth, data }) {
    const adminUid = assertAdmin(auth);
    const oldKeyHash = typeof data?.oldKeyHash === "string" ? data.oldKeyHash.trim().toLowerCase() : "";
    const note = typeof data?.note === "string" ? data.note.trim().slice(0, MAX_NOTE_LENGTH) : "";
    if (!isValidKeyHash(oldKeyHash)) {
      const err = new Error("Invalid oldKeyHash.");
      err.code = "invalid-argument";
      throw err;
    }

    await transitionKeyStatus({
      auth,
      keyHash: oldKeyHash,
      targetStatus: STATUS_REVOKED,
      actionName: "replace_revoke_old",
    });

    const genRes = await generateSpecialKeys({
      auth,
      data: {
        count: 1,
        note: note || `Replacement for ${oldKeyHash.slice(0, 6)}`,
      },
    });
    const created = genRes.keys[0];
    return {
      replacedBy: adminUid,
      oldKeyHash,
      key: created,
    };
  }

  return {
    activateSpecialKey,
    getMyEntitlement,
    generateSpecialKeys,
    listSpecialKeys,
    revokeSpecialKey,
    blockSpecialKey,
    resetSpecialKeyBinding,
    replaceSpecialKey,
  };
}

module.exports = {
  COLLECTION_SPECIAL_KEYS,
  COLLECTION_SPECIAL_ENTITLEMENTS,
  COLLECTION_RATE_LIMITS,
  COLLECTION_AUDIT_LOGS,
  STATUS_UNUSED,
  STATUS_ACTIVATED,
  STATUS_REVOKED,
  STATUS_BLOCKED,
  RESULT_STATUS,
  MESSAGES,
  MAX_FAILED_ATTEMPTS,
  RATE_LIMIT_LOCKOUT_MS,
  normalizeKey,
  extractSuffix,
  hmacHashKey,
  generateSpecialKeyString,
  createSpecialKeyService,
};
