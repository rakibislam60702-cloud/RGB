const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_control").doc("global_config").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoUrl: "",
      rkId: "RK-12345678",
      deviceName: "Pixel 8",
      appVersion: "1.0",
      totalAdsWatched: 0,
      adVerifiedStatus: "active",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("feature_unlocks")
      .get()
  );
});

test("Authenticated user: can read global_config doc, cannot list or write app_control", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("app_control").doc("global_config").set({
      aiFeatureAds: 3,
      romanceBengaliAds: 3,
      touchEffectAds: 1,
      markedAnimationAds: 1,
      aiFeatureDays: 15,
      romanceBengaliDays: 15,
      touchEffectDays: 15,
      markedAnimationDays: 15,
      adSupportEnabled: true,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("app_control").doc("global_config").get());
  await assertFails(aliceDb.collection("app_control").get());
  await assertFails(
    aliceDb.collection("app_control").doc("global_config").set({
      aiFeatureAds: 0,
    })
  );
});

test("Authenticated owner: valid user profile create & partial update succeed; tampering & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoUrl: "https://example.com/alice.png",
      rkId: "RK-ABCDEF12",
      deviceName: "Google Pixel 8",
      appVersion: "1.0",
      totalAdsWatched: 1,
      adVerifiedStatus: "verified",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving immutable uid & createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalAdsWatched: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering with createdAt fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampering with future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalAdsWatched: 3,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Listing /users collection fails
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read & write fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalAdsWatched: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client delete on user profile fails
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Authenticated owner: feature_unlocks & keyboard_preferences subcollections enforce ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty list query succeeds on owner's subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("feature_unlocks").get()
  );

  // Valid create for AI_FEATURE
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("feature_unlocks")
      .doc("AI_FEATURE")
      .set({
        userId: ALICE_UID,
        categoryId: "AI_FEATURE",
        adsWatched: 1,
        adsRequired: 3,
        durationDays: 15,
        unlockStatus: "IN_PROGRESS",
        unlockedAtMs: 0,
        expiresAtMs: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update to UNLOCKED succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("feature_unlocks")
      .doc("AI_FEATURE")
      .update({
        adsWatched: 3,
        unlockStatus: "UNLOCKED",
        unlockedAtMs: Date.now() - 2000,
        expiresAtMs: Date.now() + 15 * 86400000,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Invalid categoryId or extra id field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("feature_unlocks")
      .doc("INVALID_CAT")
      .set({
        userId: ALICE_UID,
        categoryId: "INVALID_CAT",
        adsWatched: 1,
        adsRequired: 1,
        durationDays: 15,
        unlockStatus: "UNLOCKED",
        unlockedAtMs: 0,
        expiresAtMs: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cloud keyboard_preferences CRUD succeeds for owner and fails for other users
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("keyboard_preferences")
      .doc("cloud_settings")
      .set({
        userId: ALICE_UID,
        activeLanguageId: "en",
        effectId: "quantum_vortex",
        touchEffectId: "touch_shockwave_ring",
        paletteId: "VICE_CITY_NEON",
        showKeyBorders: true,
        soundProfileId: "COMPUTER_MECHANICAL",
        soundVolumePercent: 75,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("keyboard_preferences")
      .doc("cloud_settings")
      .update({
        showKeyBorders: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cross-user access fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("feature_unlocks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("keyboard_preferences")
      .doc("cloud_settings")
      .get()
  );
});
