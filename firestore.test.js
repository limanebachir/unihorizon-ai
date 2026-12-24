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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validProfile(uid, ts) {
  return {
    userId: uid,
    fullName: "Amina Benali",
    currentLevel: "baccalaureate",
    streamMajor: "Mathematics",
    gpaScale: "scale_20",
    gpaValue: 16.5,
    arabicLevel: "native",
    frenchLevel: "C1",
    englishLevel: "B2",
    tcfScore: "C1 - 540",
    ieltsScore: "7.0",
    targetCountries: ["France", "Canada"],
    annualBudgetUsd: 6000,
    careerGoals: "Study AI engineering and contribute to research.",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validApplication(uid, uniId, ts) {
  return {
    userId: uid,
    universityId: uniId,
    universityName: "Université Paris-Saclay",
    country: "France",
    city: "Paris",
    program: "BSc / MSc Computer Science & AI",
    deadlineIso: "2027-01-15",
    portalUrl: "https://www.universite-paris-saclay.fr",
    scholarshipType: "Eiffel Excellence Scholarship",
    saved: true,
    status: "preparing",
    notes: "Request two math teacher references.",
    applicationDate: "2026-12-20",
    portalRefId: "UPS-2027-0412",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validVault(uid, uniId, ts) {
  return {
    userId: uid,
    universityId: uniId,
    docLanguage: "fr",
    motivationLetter: "Madame, Monsieur, Je souhaite intégrer...",
    academicCvBullets: "- Top 5% Mathematics cohort\n- Robotics Club Lead",
    checklistDone: ["transcripts", "passport"],
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user path", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("applications").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("vault").get());
});

test("StudentProfile: owner create, partial update, shadow field & future timestamp rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      gpaValue: 17.2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation & no user listing
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ fullName: "Hijack", updatedAt: ts }));
  await assertFails(alice.collection("users").get());

  // Shadow field & immutable createdAt & future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      gpaValue: 18.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Out of bounds GPA rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      gpaValue: 25.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Applications: owner create, list, partial update, cross-user denial, invalid status & ghost id rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const col = alice.collection("users").doc(ALICE_UID).collection("applications");

  await assertSucceeds(col.doc("paris_saclay").set(validApplication(ALICE_UID, "paris_saclay", ts)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("paris_saclay").update({
      status: "submitted",
      notes: "Submitted via portal!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid status
  await assertFails(
    col.doc("paris_saclay").update({
      status: "unknown_status",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject redundant @DocumentId `id` field
  const badPayload = { ...validApplication(ALICE_UID, "eth_zurich", ts), id: "eth_zurich" };
  await assertFails(col.doc("eth_zurich").set(badPayload));

  // Cross-user denial
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("applications").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("applications").doc("paris_saclay").get());
});

test("Vault: owner create, list, partial update, cross-user denial & invalid language rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const col = alice.collection("users").doc(ALICE_UID).collection("vault");

  await assertSucceeds(col.doc("paris_saclay").set(validVault(ALICE_UID, "paris_saclay", ts)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("paris_saclay").update({
      checklistDone: ["transcripts", "passport", "cv"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid doc language rejected
  await assertFails(
    col.doc("paris_saclay").update({
      docLanguage: "de",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user denial
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("vault").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("vault").doc("paris_saclay").delete());
});
