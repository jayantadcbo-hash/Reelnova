const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alice Nova",
    email: "alice@example.com",
    photoUrl: "https://example.com/photo.jpg",
    preferredLanguage: "en",
    defaultExportQuality: "4K",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProject(uid, ts) {
  return {
    userId: uid,
    title: "Neon Night Reel",
    mediaType: "VIDEO",
    effectPreset: "CYBER_NEON",
    brightness: 8,
    contrast: 1.25,
    saturation: 1.35,
    vignette: 0.4,
    caption: "Midnight rain hits differently in neon light.",
    hashtags: ["#reels", "#cinematic", "#neon"],
    musicTrackName: "Midnight Synth Pulse",
    musicVibe: "Synthwave • 118 BPM",
    voiceoverScript: "Step into the neon rain after midnight.",
    hasVoiceover: false,
    exportQuality: "4K",
    language: "en",
    sharedPlatforms: [],
    viewsCount: 0,
    likesCount: 0,
    sharesCount: 0,
    status: "DRAFT",
    aiSummary: "High-contrast cyber neon grade with quick beat cuts.",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users are denied all access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("assistantMessages").get());
});

test("Owner can create, read, and update profile while cross-user access fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "bn",
      defaultExportQuality: "1080p",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List on users collection is denied
  await assertFails(aliceDb.collection("users").get());
  // Bob cannot read or mutate Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Shadow field injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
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

test("Owner can create, list, update (edit, share, analytics), and delete projects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const projectRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_001");

  // Empty collection list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  // Create valid Kotlin-mirrored project (no 'id' field)
  await assertSucceeds(projectRef.set(validProject(ALICE_UID, past)));

  // Reject duplicate @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_002").set({
      id: "proj_002",
      ...validProject(ALICE_UID, past),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set(
      validProject(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Action 1: Edit creative settings
  await assertSucceeds(
    projectRef.update({
      effectPreset: "GOLDEN_HOUR",
      caption: "Updated Bengali caption: দারুণ মুহূর্ত!",
      language: "bn",
      status: "EXPORTED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Action 2: Record social share
  await assertSucceeds(
    projectRef.update({
      sharedPlatforms: ["Instagram", "YouTube"],
      sharesCount: 2,
      status: "SHARED",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Action 3: Log analytics metrics
  await assertSucceeds(
    projectRef.update({
      viewsCount: 1540,
      likesCount: 320,
      sharesCount: 45,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative metrics
  await assertFails(
    projectRef.update({
      viewsCount: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/list/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_001").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_001").delete());

  // Owner can delete
  await assertSucceeds(projectRef.delete());
});

test("Nova AI assistant messages are owner-isolated and immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("assistantMessages").doc("msg_001");

  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "user",
      text: "Give me a viral Bengali reel hook for travel",
      language: "bn",
      createdAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("assistantMessages").get());
  await assertFails(msgRef.update({ text: "Tampered" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assistantMessages").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("assistantMessages").doc("msg_bad_role").set({
      userId: ALICE_UID,
      role: "system",
      text: "Spoofed role",
      language: "en",
      createdAt: past,
    })
  );
  await assertSucceeds(msgRef.delete());
});
