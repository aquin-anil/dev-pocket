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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_1").set({
      userId: ALICE_UID,
      title: "Test",
      description: "",
      code: "println(1)",
      language: "Kotlin",
      folder: "General",
      tags: [],
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile create, partial update, shadow field rejection, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Dev",
      username: "alice_dev",
      email: "alice@example.com",
      developerLevel: "Intermediate",
      favoriteLanguages: ["Kotlin", "TypeScript"],
      subscriptionTier: "FREE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      developerLevel: "Advanced",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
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

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Projects, snippets, learning progress, AI sessions, and API collections parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Project create & list & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "DevPocket",
      description: "Android developer toolkit",
      language: "Kotlin",
      category: "Mobile",
      notes: "Initial notes",
      status: "ACTIVE",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Snippet create (no @DocumentId id field) & reject extra id field
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_1").set({
      userId: ALICE_UID,
      title: "Quick Sort",
      description: "Kotlin implementation",
      code: "fun quickSort() {}",
      language: "Kotlin",
      folder: "Algorithms",
      tags: ["kotlin", "sort"],
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_2").set({
      id: "snip_2",
      userId: ALICE_UID,
      title: "Bad Snippet",
      description: "",
      code: "x",
      language: "Kotlin",
      folder: "General",
      tags: [],
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Learning progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("learning_progress").doc("kotlin").set({
      userId: ALICE_UID,
      courseId: "kotlin",
      completedLessons: ["kt_1"],
      bookmarkedLessons: ["kt_2"],
      lastLessonId: "kt_2",
      quizScore: 90,
      createdAt: created,
      updatedAt: created,
    })
  );

  // AI session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_sessions").doc("sess_1").set({
      userId: ALICE_UID,
      title: "Explain Coroutines",
      modelName: "gemini-4-hydrogen",
      preview: "Coroutines are lightweight threads...",
      createdAt: created,
      updatedAt: created,
    })
  );

  // API collection item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("api_collections").doc("api_1").set({
      userId: ALICE_UID,
      collectionName: "GitHub",
      name: "Get User",
      method: "GET",
      url: "https://api.github.com/user",
      headersJson: "{}",
      body: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("api_collections").doc("api_2").set({
      userId: ALICE_UID,
      collectionName: "GitHub",
      name: "Future",
      method: "GET",
      url: "https://api.github.com",
      headersJson: "{}",
      body: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob cannot list or read Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_1").get());
});
