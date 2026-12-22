"use strict";

/**
 * One-time owner CLI script to assign the `{ admin: true }` Firebase Auth custom claim.
 * Requires Application Default Credentials (GOOGLE_APPLICATION_CREDENTIALS or gcloud auth).
 *
 * Usage:
 *   node scripts/set-admin-claim.js rakibul74348@gmail.com
 *   node scripts/set-admin-claim.js --uid <FIREBASE_UID>
 *   node scripts/set-admin-claim.js --revoke rakibul74348@gmail.com
 */

const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

async function main() {
  const args = process.argv.slice(2);
  if (args.length === 0) {
    console.error("Usage: node scripts/set-admin-claim.js [--revoke] (--uid <uid> | <email>)");
    process.exit(1);
  }

  const revoke = args.includes("--revoke");
  const uidFlagIndex = args.indexOf("--uid");
  const targetUid = uidFlagIndex >= 0 ? args[uidFlagIndex + 1] : null;
  const email = !targetUid ? args.find((a) => !a.startsWith("--")) : null;

  initializeApp({ credential: applicationDefault() });
  const auth = getAuth();

  const user = targetUid ? await auth.getUser(targetUid) : await auth.getUserByEmail(email);
  const nextClaims = { ...(user.customClaims || {}), admin: !revoke };
  if (revoke) {
    delete nextClaims.admin;
  }

  await auth.setCustomUserClaims(user.uid, nextClaims);
  console.log(
    revoke
      ? `Removed admin custom claim from ${user.email || user.uid} (uid=${user.uid}).`
      : `Granted admin custom claim to ${user.email || user.uid} (uid=${user.uid}). User must sign out/in or refresh ID token.`
  );
}

main().catch((err) => {
  console.error("Failed to update admin custom claim:", err.message);
  process.exit(1);
});
