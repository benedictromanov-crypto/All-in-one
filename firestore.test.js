const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const CHARLIE_UID = "charlie_uid_03";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write user data or spaces", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauth.collection("spaces").doc("CENTRAL01").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      title: "Anon",
      priority: "HIGH",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can manage profile, tasks, notes, finance, home, and life items while cross-user access fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      displayName: "Alice",
      favoriteTools: ["calc", "vault"],
      dashboardWidgets: ["events", "tasks", "finance"],
      accentColor: "COBALT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Task create (matches Kotlin CentralRepository map without `id`)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      title: "Revisar orçamento mensal",
      description: "Conferir assinaturas e divisão",
      priority: "HIGH",
      category: "Finanças",
      tags: ["casa", "mensal"],
      subtasks: ["[ ] Exportar CSV"],
      dueAtMillis: Date.now() + 86400000,
      recurrence: "MONTHLY",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set({
      title: "Futuro",
      content: "Teste",
      noteType: "QUICK",
      pinned: false,
      favorite: false,
      archived: false,
      protectedNote: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Forbidden `id` field inside document rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx1").set({
      id: "tx1",
      kind: "EXPENSE",
      title: "Mercado",
      category: "Alimentação",
      amount: 120.5,
      dateMillis: Date.now(),
      paid: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid finance transaction, home item, life item succeed
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx2").set({
      kind: "EXPENSE",
      title: "Mercado",
      category: "Alimentação",
      amount: 120.5,
      dateMillis: Date.now(),
      paymentMethod: "PIX",
      paid: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("homeItems").doc("h1").set({
      section: "PANTRY",
      title: "Café em grãos",
      category: "Bebidas",
      location: "Despensa",
      quantity: 1,
      minQuantity: 2,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("lifeItems").doc("l1").set({
      module: "MEDIA",
      title: "Duna: Parte 2",
      subtype: "MOVIE",
      status: "COMPLETED",
      rating: 9.5,
      progress: 100,
      target: 100,
      sharedFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or write Alice's private subcollections
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Shared 2-user space: invite join, filtered list queries, shared items, and chat messages", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const spaceId = "DUO2027";

  // Alice creates space
  await assertSucceeds(
    alice.collection("spaces").doc(spaceId).set({
      name: "Nossa Central",
      inviteCode: spaceId,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered list on /spaces must fail; filtered list succeeds for Alice
  await assertFails(alice.collection("spaces").get());
  await assertSucceeds(
    alice.collection("spaces").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob looks up space by invite code (get) and joins by appending only himself
  await assertSucceeds(bob.collection("spaces").doc(spaceId).get());
  await assertSucceeds(
    bob.collection("spaces").doc(spaceId).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Charlie cannot hijack space name or overwrite memberUids when not joining cleanly
  await assertFails(
    charlie.collection("spaces").doc(spaceId).update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice creates shared split expense
  await assertSucceeds(
    alice.collection("spaces").doc(spaceId).collection("sharedItems").doc("si_1").set({
      kind: "EXPENSE_SPLIT",
      title: "Conta de energia",
      category: "Moradia",
      amount: 240.0,
      paidByUid: ALICE_UID,
      paidByName: "Alice",
      splitMode: "EQUAL",
      splitRatio: 50,
      settled: false,
      completed: false,
      authorUid: ALICE_UID,
      authorName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob sends chat message and queries sharedItems/messages with memberUids filter
  await assertSucceeds(
    bob.collection("spaces").doc(spaceId).collection("messages").doc("m_1").set({
      text: "Pix enviado!",
      senderUid: BOB_UID,
      senderName: "Bob",
      reaction: "",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bob.collection("spaces").doc(spaceId).collection("sharedItems")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  await assertSucceeds(
    alice.collection("spaces").doc(spaceId).collection("messages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Charlie cannot read Bob/Alice's sharedItems via direct get, unfiltered list, or write
  await assertFails(
    charlie.collection("spaces").doc(spaceId).collection("sharedItems").doc("si_1").get()
  );
  await assertFails(
    charlie.collection("spaces").doc(spaceId).collection("sharedItems").get()
  );
  await assertFails(
    charlie.collection("spaces").doc(spaceId).collection("messages").doc("m_2").set({
      text: "Intruder",
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});
