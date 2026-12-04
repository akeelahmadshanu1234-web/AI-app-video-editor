const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt) {
  return {
    uid,
    displayName: "Akeel Studio",
    email: "creator@example.com",
    photoUrl: "https://example.com/avatar.png",
    instagramUrl: "https://www.instagram.com/akeel___12_11?gwpx=aGdxeGVjemZhOTVr",
    youtubeUrl: "https://youtube.com/@hassan00091?si=4LIbsu7jqamcuNph",
    createdAt,
    updatedAt: createdAt,
  };
}

function validProjectPayload(uid, createdAt) {
  return {
    userId: uid,
    title: "Gaming Clutch Banner",
    aspectPreset: "LANDSCAPE_16_9",
    canvasWidthPx: 1920,
    canvasHeightPx: 1080,
    background: {
      type: "GRADIENT",
      label: "Neon Night",
      startColor: -15855579,
      endColor: -13821636,
      angleDegrees: 135.0,
    },
    overlayDimAlpha: 0.2,
    layers: [
      {
        type: "TEXT",
        name: "EPIC TITLE",
        xFraction: 0.5,
        yFraction: 0.5,
        scale: 1.0,
        rotation: 0.0,
        opacity: 1.0,
        text: "EPIC TITLE",
      },
    ],
    headlinePreview: "EPIC TITLE",
    layerCount: 1,
    createdAt,
    updatedAt: createdAt,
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

test("Unauthenticated user: cannot read or write profiles or projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID, now))
  );
});

test("UserProfile: owner can create, read, and partially update without mutating uid/createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hassan & Akeel Studio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing root users collection
  await assertFails(aliceDb.collection("users").get());
});

test("UserProfile: cross-user isolation blocks Bob from reading or writing Alice profile", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set(validProfilePayload(BOB_UID, created))
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("StudioProject: owner can create, list empty/populated, update, and delete; invalid shapes rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Valid create (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID, created))
  );

  // Valid list after creation
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .orderBy("updatedAt", "desc")
      .get()
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      title: "Updated Thumbnail",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId `id` field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad_id")
      .set({
        id: "proj_bad_id",
        ...validProjectPayload(ALICE_UID, created),
      })
  );

  // Reject out-of-range canvas dimensions
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad_dim")
      .set({
        ...validProjectPayload(ALICE_UID, created),
        canvasWidthPx: 99999,
      })
  );

  // Reject invalid aspectPreset enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad_enum")
      .set({
        ...validProjectPayload(ALICE_UID, created),
        aspectPreset: "INVALID_RATIO",
      })
  );

  // Valid delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete()
  );
});

test("StudioProject: cross-user isolation blocks Bob from Alice's projects", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .set(validProjectPayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("bob_inject")
      .set(validProjectPayload(BOB_UID, created))
  );
});
