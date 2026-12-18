const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_org_123";
const BOB_UID = "bob_org_456";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user: cannot read or write any workspace data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("agents").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("agent_1")
      .set({
        userId: ALICE_UID,
        fullName: "Claire Martin",
        department: "RH",
        role: "Responsable RH",
        birthDay: 25,
        birthMonth: 12,
        giftIdeas: "Chocolats",
        avatarColorIndex: 0,
        active: true,
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("Workspace settings: create, 25+ age check, partial update, and invalid currency rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("general");

  // Under 25 years old must be rejected
  const nowYear = new Date().getUTCFullYear();
  await assertFails(
    settingsRef.set({
      userId: ALICE_UID,
      organizerName: "Jeune Organisateur",
      organizerBirthDay: 1,
      organizerBirthMonth: 1,
      organizerBirthYear: nowYear - 24,
      companyName: "Atelier Horizon",
      defaultContributionAmount: 10.0,
      currency: "€",
      reminderDaysBefore: 7,
      notificationsEnabled: true,
      reminderHour: 9,
      updatedAt: pastDate(),
    })
  );

  // 25+ years old succeeds
  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      organizerName: "Alice Martin",
      organizerBirthDay: 15,
      organizerBirthMonth: 6,
      organizerBirthYear: 1995,
      companyName: "Atelier Horizon",
      defaultContributionAmount: 10.0,
      currency: "€",
      reminderDaysBefore: 7,
      notificationsEnabled: true,
      reminderHour: 9,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    settingsRef.update({
      organizerName: "Alice M.",
      defaultContributionAmount: 15.0,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    settingsRef.update({
      organizerName: "",
      updatedAt: pastDate(800),
    })
  );

  await assertFails(
    settingsRef.update({
      currency: "BTC",
      updatedAt: pastDate(500),
    })
  );
});

test("Agents: valid Kotlin create & update payloads succeed, ghost fields & @DocumentId 'id' fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const agentRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("agents")
    .doc("agent_1");

  await assertSucceeds(
    agentRef.set({
      userId: ALICE_UID,
      fullName: "Camille Laurent",
      department: "Informatique",
      role: "Tech Lead",
      birthDay: 24,
      birthMonth: 12,
      birthYear: 1993,
      giftIdeas: "Livre design & café",
      avatarColorIndex: 2,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    agentRef.update({
      giftIdeas: "Enceinte Bluetooth",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot be modified
  await assertFails(
    agentRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject 'id' field in create payload (mirrors @DocumentId rule)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("agent_2")
      .set({
        id: "agent_2",
        userId: ALICE_UID,
        fullName: "Marc Dupont",
        department: "Finance",
        role: "Comptable",
        birthDay: 10,
        birthMonth: 1,
        giftIdeas: "",
        avatarColorIndex: 1,
        active: true,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's agents or events", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("alice_agent")
      .set({
        userId: ALICE_UID,
        fullName: "Nadia Bernard",
        department: "Marketing",
        role: "Cheffe de projet",
        birthDay: 22,
        birthMonth: 12,
        giftIdeas: "",
        avatarColorIndex: 3,
        active: true,
        createdAt: pastDate(10000),
        updatedAt: pastDate(10000),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("alice_agent")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("agents").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("alice_agent")
      .update({ fullName: "Piraté", updatedAt: pastDate(500) })
  );
});

test("BirthdayEvent & Contributions batch creation, payment update, and terminal CELEBRATED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const nowPast = pastDate(8000);

  // 1. Register two agents
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("agent_fete")
      .set({
        userId: ALICE_UID,
        fullName: "Sophie Moreau",
        department: "Commercial",
        role: "Directrice commerciale",
        birthDay: 24,
        birthMonth: 12,
        giftIdeas: "Parfum",
        avatarColorIndex: 0,
        active: true,
        createdAt: nowPast,
        updatedAt: nowPast,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("agent_cotisant")
      .set({
        userId: ALICE_UID,
        fullName: "Lucas Petit",
        department: "Informatique",
        role: "Développeur",
        birthDay: 5,
        birthMonth: 4,
        giftIdeas: "",
        avatarColorIndex: 4,
        active: true,
        createdAt: nowPast,
        updatedAt: nowPast,
      })
  );

  // 2. Atomic batch create: BirthdayEvent + Contribution (exercises existsAfter)
  const eventRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("birthdayEvents")
    .doc("agent_fete_2026");
  const contribRef = eventRef.collection("contributions").doc("agent_cotisant");

  const batch = aliceDb.batch();
  batch.set(eventRef, {
    userId: ALICE_UID,
    agentId: "agent_fete",
    agentName: "Sophie Moreau",
    agentDepartment: "Commercial",
    celebrationYear: 2026,
    birthDay: 24,
    birthMonth: 12,
    imposedAmountPerAgent: 10.0,
    currency: "€",
    giftTitle: "Coffret bien-être",
    partyDetails: "Salle B • 16h30",
    status: "COLLECTING",
    paidCount: 0,
    totalContributors: 1,
    collectedAmount: 0.0,
    targetAmount: 10.0,
    createdAt: nowPast,
    updatedAt: nowPast,
  });
  batch.set(contribRef, {
    userId: ALICE_UID,
    eventId: "agent_fete_2026",
    contributorAgentId: "agent_cotisant",
    contributorName: "Lucas Petit",
    contributorDepartment: "Informatique",
    amountImposed: 10.0,
    paid: false,
    paymentMethod: "",
    note: "",
    createdAt: nowPast,
    updatedAt: nowPast,
  });
  await assertSucceeds(batch.commit());

  // 3. Atomic payment toggle batch
  const payBatch = aliceDb.batch();
  payBatch.update(contribRef, {
    paid: true,
    paymentMethod: "Espèces",
    paidAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  payBatch.update(eventRef, {
    paidCount: 1,
    collectedAmount: 10.0,
    status: "READY",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(payBatch.commit());

  // 4. Queries matching Kotlin repositories succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("birthdayEvents").get()
  );
  await assertSucceeds(eventRef.collection("contributions").get());

  // 5. Lock event as CELEBRATED, then verify subsequent edits fail
  await assertSucceeds(
    eventRef.update({
      status: "CELEBRATED",
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    eventRef.update({
      giftTitle: "Modification après clôture",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    contribRef.update({
      paid: false,
      paymentMethod: "",
      updatedAt: pastDate(100),
    })
  );

  // 6. Future tampered timestamp fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .doc("agent_future")
      .set({
        userId: ALICE_UID,
        fullName: "Test Futur",
        department: "RH",
        role: "",
        birthDay: 1,
        birthMonth: 1,
        giftIdeas: "",
        avatarColorIndex: 0,
        active: true,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});
