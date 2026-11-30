const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_369";
const BOB_UID = "bob_963";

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

test("Unauthenticated user cannot read or write profiles, intentions, or logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("intentions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ritual_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("intentions").doc("int_1").set({
      userId: ALICE_UID,
      title: "Unauthorized intention",
      category: "ABUNDANCE",
      digitalRoot: 9,
      activeFlag: true,
      archivedFlag: false,
      targetDays: 33,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update profile; rejects ghost fields and cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      strictTypingMode: false,
      totalRepetitions: 0,
      completedCycles: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Listing users collection is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read/write forbidden
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      strictTypingMode: true,
      totalRepetitions: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage intentions and ritual logs with strict schema and parent existence checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // Create intention (no 'id' field in payload, matches @DocumentId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("intentions").doc("int_1").set({
      userId: ALICE_UID,
      title: "I welcome abundant flow and clarity",
      category: "ABUNDANCE",
      digitalRoot: 9,
      activeFlag: true,
      archivedFlag: false,
      targetDays: 33,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("intentions").doc("int_2").set({
      id: "int_2",
      userId: ALICE_UID,
      title: "Extra id field",
      category: "CLARITY",
      digitalRoot: 3,
      activeFlag: false,
      archivedFlag: false,
      targetDays: 21,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("intentions").doc("int_future").set({
      userId: ALICE_UID,
      title: "Future tampered timestamp",
      category: "CLARITY",
      digitalRoot: 3,
      activeFlag: false,
      archivedFlag: false,
      targetDays: 21,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // List subcollection as owner succeeds; cross-user fails
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("intentions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("intentions").get());

  // Orphaned ritual_log referencing nonexistent intention fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_missing").set({
      userId: ALICE_UID,
      intentionId: "missing",
      intentionTitle: "Ghost",
      dateKey: "2026-11-30",
      morningCount: 1,
      afternoonCount: 0,
      eveningCount: 0,
      reflectionNote: "",
      completedFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid ritual_log referencing existing intention succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_int_1").set({
      userId: ALICE_UID,
      intentionId: "int_1",
      intentionTitle: "I welcome abundant flow and clarity",
      dateKey: "2026-11-30",
      morningCount: 3,
      afternoonCount: 0,
      eveningCount: 0,
      reflectionNote: "",
      completedFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Completing 3-6-9 with completedFlag=false fails invariant
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_int_1").update({
      morningCount: 3,
      afternoonCount: 6,
      eveningCount: 9,
      completedFlag: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Completing 3-6-9 with completedFlag=true succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_int_1").update({
      morningCount: 3,
      afternoonCount: 6,
      eveningCount: 9,
      completedFlag: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Exceeding bounds (morningCount = 4) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_int_1").update({
      morningCount: 4,
      afternoonCount: 6,
      eveningCount: 9,
      completedFlag: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Updating reflectionNote succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ritual_logs").doc("2026-11-30_int_1").update({
      reflectionNote: "Noticed 369 synchronicities all afternoon.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
