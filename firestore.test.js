const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

test("Unauthenticated user cannot read or write tasks or focus sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized",
        category: "Biology",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: past,
        updatedAt: past,
      })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .get()
  );
});

test("Owner can create, read, toggle, edit, and delete valid tasks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create without optional fields (matches Kotlin .filterValues { it != null })
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Read chapter 4 notes",
        category: "Biology",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create with optional description and priority
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_2")
      .set({
        userId: ALICE_UID,
        title: "Watercolor study",
        description: "Soft pastel floral wash",
        category: "Art",
        dueDate: "2026-12-26",
        priority: "Medium",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List own tasks (matches Kotlin TaskRepository.observeTasks)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  // Toggle completion partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        completed: true,
        updatedAt: updated,
      })
  );

  // Edit details partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        title: "Read chapter 4 & draw diagram",
        description: "Cell mitosis summary",
        category: "Biology",
        dueDate: "2026-12-27",
        priority: "High",
        completed: true,
        updatedAt: updated,
      })
  );

  // Delete own task
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_2")
      .delete()
  );
});

test("Rejects invalid task payloads, extra keys, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const future = new Date(Date.now() + 60000);

  // Reject redundant @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_id_field")
      .set({
        id: "task_id_field",
        userId: ALICE_UID,
        title: "Bad id field",
        category: "General",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid category
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_bad_cat")
      .set({
        userId: ALICE_UID,
        title: "Bad category",
        category: "Physics",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_future")
      .set({
        userId: ALICE_UID,
        title: "Future timestamp",
        category: "English",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: future,
        updatedAt: future,
      })
  );

  // Reject shadow ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_ghost")
      .set({
        userId: ALICE_UID,
        title: "Ghost field",
        category: "Personal",
        dueDate: "2026-12-25",
        completed: false,
        isAdmin: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Seed valid task and reject createdAt mutation & userId mutation
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_imm")
      .set({
        userId: ALICE_UID,
        title: "Original",
        category: "Mathematics",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: created,
        updatedAt: created,
      });
  });

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_imm")
      .update({
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_imm")
      .update({
        userId: BOB_UID,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Cross-user isolation blocks reading, listing, modifying, or deleting another student's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .set({
        userId: BOB_UID,
        title: "Bob private essay",
        category: "English",
        dueDate: "2026-12-25",
        completed: false,
        createdAt: created,
        updatedAt: created,
      });
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("focus_sessions")
      .doc("bob_session")
      .set({
        userId: BOB_UID,
        durationMinutes: 25,
        dateKey: "2026-12-25",
        completed: true,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .update({ completed: true, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .delete()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("focus_sessions")
      .get()
  );
});

test("Focus sessions allow owner create/list/delete and reject updates and invalid durations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        durationMinutes: 25,
        dateKey: "2026-12-25",
        completed: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .get()
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_1")
      .update({ durationMinutes: 45, updatedAt: now })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_bad")
      .set({
        userId: ALICE_UID,
        durationMinutes: 999,
        dateKey: "2026-12-25",
        completed: true,
        createdAt: now,
        updatedAt: now,
      })
  );
});
