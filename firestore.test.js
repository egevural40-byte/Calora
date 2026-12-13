const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_alevadim_123";
const BOB_UID = "bob_alevadim_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Ege",
    heightCm: 175.0,
    startWeightKg: 82.5,
    targetWeightKg: 74.0,
    targetDays: 60,
    goalStartDate: "2026-12-09",
    dailyStepGoal: 8000,
    customCalorieGoal: 0,
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDailyLogPayload(uid, dateKey, ts, includeWeight = true) {
  const payload = {
    userId: uid,
    dateKey: dateKey,
    workoutCompleted: false,
    workoutType: "",
    workoutMinutes: 0,
    sensorSteps: 0,
    manualStepOffset: 0,
    createdAt: ts,
    updatedAt: ts,
  };
  if (includeWeight) {
    payload.weightKg = 81.8;
  }
  return payload;
}

function validMealPayload(uid, dateKey, ts) {
  return {
    userId: uid,
    dateKey: dateKey,
    mealType: "BREAKFAST",
    contents: "Yulaf, muz, badem ve 2 haşlanmış yumurta",
    calories: 460,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write profile, daily_logs, or meals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-09").set(validDailyLogPayload(ALICE_UID, "2026-12-09", ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set(validMealPayload(ALICE_UID, "2026-12-09", ts)));
});

test("Profile: owner can create, read, and update goals; rejects ghost fields, future timestamps, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Editable target weight and days
  await assertSucceeds(profileRef.update({
    targetWeightKg: 72.0,
    targetDays: 75,
    updatedAt: updated,
  }));

  // Immutable createdAt cannot be overwritten
  await assertFails(profileRef.update({
    createdAt: updated,
    updatedAt: updated,
  }));

  // Shadow update with ghost field rejected
  await assertFails(profileRef.update({
    isAdmin: true,
    updatedAt: updated,
  }));

  // Invalid bounds rejected (height out of range)
  await assertFails(profileRef.update({
    heightCm: 350,
    updatedAt: updated,
  }));

  // Future timestamp rejected
  await assertFails(profileRef.update({
    targetDays: 90,
    updatedAt: new Date(Date.now() + 60000),
  }));

  // Cross-user read & write denied
  const bobProfileRef = bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");
  await assertFails(bobProfileRef.get());
  await assertFails(bobProfileRef.update({ targetWeightKg: 60.0, updatedAt: updated }));
});

test("DailyLogs: owner can create without weight, update weight/workout/steps actions, list logs; rejects invalid dateKey & cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-09");
  await assertSucceeds(logRef.set(validDailyLogPayload(ALICE_UID, "2026-12-09", created, false)));

  // Action: Weight update
  await assertSucceeds(logRef.update({
    weightKg: 81.4,
    updatedAt: updated,
  }));

  // Action: Workout update
  await assertSucceeds(logRef.update({
    workoutCompleted: true,
    workoutType: "Koşu",
    workoutMinutes: 35,
    updatedAt: updated,
  }));

  // Action: Sensor & manual steps update
  await assertSucceeds(logRef.update({
    sensorSteps: 6400,
    manualStepOffset: 1600,
    updatedAt: updated,
  }));

  // List subcollection succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());

  // Reject invalid dateKey doc ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("not-a-date").set(
      validDailyLogPayload(ALICE_UID, "not-a-date", created, true)
    )
  );

  // Reject extra @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-08").set({
      ...validDailyLogPayload(ALICE_UID, "2026-12-08", created, true),
      id: "2026-12-08",
    })
  );

  // Reject out-of-bounds weight
  await assertFails(logRef.update({
    weightKg: 5.0,
    updatedAt: updated,
  }));

  // Cross-user list & update denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-09").update({
    workoutCompleted: false,
    workoutType: "",
    workoutMinutes: 0,
    updatedAt: updated,
  }));
});

test("Meals: owner can create, update, list, and delete meals; rejects bad enum, empty contents, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const mealRef = aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1");
  await assertSucceeds(mealRef.set(validMealPayload(ALICE_UID, "2026-12-09", created)));

  // List all user meals succeeds (mirrors Kotlin repository)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("meals").get());

  // Update meal contents & calories
  await assertSucceeds(mealRef.update({
    mealType: "LUNCH",
    contents: "Izgara tavuk, kinoa ve mevsim salata",
    calories: 540,
    updatedAt: updated,
  }));

  // Reject invalid mealType enum
  await assertFails(mealRef.update({
    mealType: "MIDNIGHT_FEAST",
    contents: "Pasta",
    calories: 600,
    updatedAt: updated,
  }));

  // Reject empty contents
  await assertFails(mealRef.update({
    mealType: "SNACK",
    contents: "",
    calories: 100,
    updatedAt: updated,
  }));

  // Cross-user read & delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").delete());

  // Owner delete succeeds
  await assertSucceeds(mealRef.delete());
});
