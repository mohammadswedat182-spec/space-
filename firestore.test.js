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

function validPlayerProgress(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    commanderName: "كابتن أليس",
    coins: 100,
    currentPlanetIndex: 0,
    highestPlanetIndex: 1,
    backpackFuel: 10,
    rocketFuel: 25,
    shovelLevel: 2,
    backpackLevel: 1,
    rocketLevel: 2,
    autoDroneLevel: 1,
    multiplierLevel: 0,
    magnetLevel: 0,
    totalFuelCollected: 120,
    totalLaunches: 1,
    createdAt: now,
    updatedAt: now,
  };
}

function validLeaderboardEntry(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    commanderName: "كابتن أليس",
    highestPlanetIndex: 1,
    rocketLevel: 2,
    totalLaunches: 1,
    totalFuelCollected: 120,
    publicVisible: true,
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated user: cannot read or write users or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validPlayerProgress(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardEntry(ALICE_UID))
  );
});

test("Owner: valid PlayerProgress create and partial updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPlayerProgress(ALICE_UID, created))
  );

  // Action: collect/launch update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 450,
      currentPlanetIndex: 1,
      highestPlanetIndex: 1,
      backpackFuel: 0,
      rocketFuel: 0,
      totalFuelCollected: 300,
      totalLaunches: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: upgrade purchase update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      shovelLevel: 3,
      autoDroneLevel: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner: rejects ghost fields, id field, future timestamps, and immutable createdAt edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject extra `id` field (@DocumentId trap)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      ...validPlayerProgress(ALICE_UID, created),
    })
  );

  // Reject ghost field `isAdmin`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validPlayerProgress(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validPlayerProgress(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPlayerProgress(ALICE_UID, created))
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid planet bounds (currentPlanetIndex > highestPlanetIndex)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentPlanetIndex: 4,
      highestPlanetIndex: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's progress or list /users", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set(validPlayerProgress(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      coins: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").get());
});

test("Leaderboard: owner reads non-existent doc and writes, signed-in users query publicVisible == true, unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Owner can check existence of own leaderboard doc before creating it
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());

  // Non-owner cannot get a non-existent leaderboard doc
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardEntry(ALICE_UID, created))
  );

  // Bob can query publicVisible == true
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).limit(30).get()
  );

  // Unfiltered query on leaderboard must fail
  await assertFails(bobDb.collection("leaderboard").get());

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalLaunches: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
