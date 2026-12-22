"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { createSpecialKeyService } = require("./specialKeyCore");

const app = initializeApp();

// Matches app/src/main/res/values/firebase_applet_config.xml
const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-prorgbke-44bb15b1-8ac3-4a05-bb71-2ab9e7b97cbd";

const REGION = process.env.FUNCTIONS_REGION || "us-central1";

// Enabled by default for production protection. Set ENFORCE_APP_CHECK=false ONLY in local emulator tests.
const ENFORCE_APP_CHECK = process.env.ENFORCE_APP_CHECK !== "false";

// Secret Manager key — set via: firebase functions:secrets:set SPECIAL_KEY_HMAC_SECRET
const SPECIAL_KEY_HMAC_SECRET = defineSecret("SPECIAL_KEY_HMAC_SECRET");

const db = getFirestore(app, DATABASE_ID);

function getService() {
  return createSpecialKeyService({
    db,
    hmacSecret: SPECIAL_KEY_HMAC_SECRET.value(),
    serverTimestamp: () => FieldValue.serverTimestamp(),
  });
}

function mapHttpsError(err) {
  if (err instanceof HttpsError) return err;
  const code = err && typeof err.code === "string" ? err.code : "internal";
  const validCodes = new Set([
    "unauthenticated",
    "permission-denied",
    "invalid-argument",
    "not-found",
    "already-exists",
    "failed-precondition",
    "resource-exhausted",
    "internal",
  ]);
  const safeCode = validCodes.has(code) ? code : "internal";
  return new HttpsError(safeCode, err?.message || "Unexpected server error.");
}

const commonOptions = {
  region: REGION,
  enforceAppCheck: ENFORCE_APP_CHECK,
  secrets: [SPECIAL_KEY_HMAC_SECRET],
  cors: false,
};

exports.activateSpecialKey = onCall(commonOptions, async (request) => {
  try {
    return await getService().activateSpecialKey({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.getMyEntitlement = onCall(commonOptions, async (request) => {
  try {
    return await getService().getMyEntitlement({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.generateSpecialKeys = onCall(commonOptions, async (request) => {
  try {
    return await getService().generateSpecialKeys({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.listSpecialKeys = onCall(commonOptions, async (request) => {
  try {
    return await getService().listSpecialKeys({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.revokeSpecialKey = onCall(commonOptions, async (request) => {
  try {
    return await getService().revokeSpecialKey({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.blockSpecialKey = onCall(commonOptions, async (request) => {
  try {
    return await getService().blockSpecialKey({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.resetSpecialKeyBinding = onCall(commonOptions, async (request) => {
  try {
    return await getService().resetSpecialKeyBinding({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});

exports.replaceSpecialKey = onCall(commonOptions, async (request) => {
  try {
    return await getService().replaceSpecialKey({
      auth: request.auth,
      data: request.data || {},
    });
  } catch (err) {
    throw mapHttpsError(err);
  }
});
