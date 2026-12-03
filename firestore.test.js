const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pune_123";
const BOB_UID = "bob_pune_456";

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

test("Unauthenticated user cannot read or write user profiles or saved trips", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav",
      preferredLanguage: "MARATHI",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("savedTrips").get()
  );
});

test("Authenticated owner can create and partially update UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Kulkarni",
      preferredLanguage: "MARATHI",
      homeStation: "District Court",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ENGLISH",
      homeStation: "Vanaz",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid language enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "FRENCH",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated user cannot access or hijack another user's profile or savedTrips", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("savedTrips").doc("trip_1").set({
      userId: BOB_UID,
      origin: "Vanaz",
      destination: "Hinjawadi Phase II Circle I",
      lineSummary: "Aqua Line -> District Court -> Pink Line 3",
      estimatedFareInr: 75,
      estimatedMinutes: 55,
      languageCode: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("savedTrips").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("savedTrips").doc("trip_1").delete()
  );
});

test("Authenticated owner can create, list, update, and delete savedTrips with Kotlin parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const tripsRef = aliceDb.collection("users").doc(ALICE_UID).collection("savedTrips");

  // Empty list query succeeds on user-scoped subcollection
  await assertSucceeds(tripsRef.get());

  // Valid create (no @DocumentId 'id' field, optional notes included)
  await assertSucceeds(
    tripsRef.doc("trip_hinjawadi").set({
      userId: ALICE_UID,
      origin: "District Court",
      destination: "Hinjawadi Phase II Circle II",
      lineSummary: "Pink Line 3 -> PMPML 372",
      estimatedFareInr: 55,
      estimatedMinutes: 42,
      languageCode: "MARATHI",
      notes: "Use Footbridge at District Court; separate QR ticket required.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    tripsRef.doc("trip_bad_id").set({
      id: "trip_bad_id",
      userId: ALICE_UID,
      origin: "Vanaz",
      destination: "Ramwadi",
      lineSummary: "Aqua Line",
      estimatedFareInr: 30,
      estimatedMinutes: 35,
      languageCode: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    tripsRef.doc("trip_future").set({
      userId: ALICE_UID,
      origin: "PCMC",
      destination: "Swargate",
      lineSummary: "Purple Line",
      estimatedFareInr: 35,
      estimatedMinutes: 34,
      languageCode: "HINDI",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid delete
  await assertSucceeds(tripsRef.doc("trip_hinjawadi").delete());
});
