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

test("Unauthenticated users cannot read or write any Jarvis collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/reminders`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/routines`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/messages`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/notes`).doc("n1").set({
      title: "Nope",
      content: "Blocked",
      category: "PERSONAL",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can CRUD messages, notes, tasks, reminders, and routines matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Messages
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/messages`).doc("msg_1").set({
      role: "assistant",
      text: "Flashlight turned on.",
      actionBadge: "Flashlight ON",
      actionExecuted: true,
      createdAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/messages`).get());

  // Notes
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").set({
      title: "Grocery List",
      content: "Milk, eggs, bread",
      category: "PERSONAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").update({
      pinned: true,
      updatedAt: updated,
    })
  );

  // Tasks
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      title: "Call Mom",
      priority: "HIGH",
      completed: false,
      dueLabel: "Today 6 PM",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      completed: true,
      updatedAt: updated,
    })
  );

  // Reminders
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/reminders`).doc("rem_1").set({
      title: "Morning Run",
      hour: 6,
      minute: 30,
      repeatMode: "DAILY",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/reminders`).doc("rem_1").update({
      enabled: false,
      updatedAt: updated,
    })
  );

  // Routines
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/routines`).doc("rtn_1").set({
      name: "Night Sleep",
      triggerPhrase: "good night",
      iconKey: "bedtime",
      torchAction: "OFF",
      targetVolumePercent: 15,
      timerMinutes: 0,
      keepScreenAwake: false,
      speakMessage: "Good night boss.",
      runCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/routines`).doc("rtn_1").update({
      runCount: 1,
      updatedAt: updated,
    })
  );

  // Delete allowed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").delete());
});

test("Cross-user access, ghost fields, future timestamps, and immutable edits are rejected", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${BOB_UID}/notes`).doc("bob_note").set({
      title: "Secret",
      content: "Bob private",
      category: "PERSONAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/notes`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/notes`).doc("bob_note").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/notes`).doc("bob_note").update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field `id` (@DocumentId guard)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("bad_note").set({
      id: "bad_note",
      title: "Ghost",
      content: "Should fail",
      category: "PERSONAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("future_note").set({
      title: "Future",
      content: "Should fail",
      category: "PERSONAL",
      pinned: false,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject invalid reminder hour
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/reminders`).doc("bad_rem").set({
      title: "Bad Hour",
      hour: 25,
      minute: 0,
      repeatMode: "ONCE",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can CRUD expenses and habits; negative values & cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      title: "Chai & Snacks",
      amount: 45.5,
      category: "FOOD",
      note: "Evening break",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_bad").set({
      title: "Negative",
      amount: -10,
      category: "FOOD",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/habits`).doc("hab_1").set({
      title: "Morning Walk",
      targetLabel: "30 min daily",
      streak: 1,
      lastDoneDay: "2026-12-19",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/habits`).doc("hab_1").update({
      streak: 2,
      lastDoneDay: "2026-12-20",
      updatedAt: updated,
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/habits`).doc("hab_1").get());
});
