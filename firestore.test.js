const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_3";
const ADMIN_EMAIL = "mohmmedalsharabi77@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("opportunities").where("status", "==", "APPROVED").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("reports").where("reporterId", "==", ALICE_UID).get());
});

test("User profile isolation, create, partial update, and delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      specialization: "Android",
      city: "Cairo",
      country: "Egypt",
      preferredLanguage: "en",
      alertsEnabled: true,
      planTier: "FREE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Alice can update her specialization
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      specialization: "Kotlin Multiplatform",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot delete her profile via someone else, but can delete her own
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).delete());
});

test("User resumes & bookmarks subcollections enforce ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("resumes").doc("primary").set({
      userId: ALICE_UID,
      fullName: "Alice Developer",
      headline: "Mobile Engineer",
      email: "alice@example.com",
      phone: "+20100000000",
      city: "Cairo",
      country: "Egypt",
      summary: "Building Android apps.",
      skills: ["Kotlin", "Compose"],
      experience: "2 years at TechCo",
      education: "BSc Computer Science",
      languages: ["Arabic", "English"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("resumes").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("resumes").get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("bookmarks").doc("remotive_123").set({
      userId: ALICE_UID,
      opportunityId: "remotive_123",
      title: "Android Developer",
      organization: "RemoteCo",
      category: "TECH",
      opportunityType: "REMOTE",
      location: "Worldwide",
      country: "Worldwide",
      remote: true,
      sourceName: "Remotive",
      sourceUrl: "https://remotive.com/remote-jobs/123",
      publishedDateText: "2026-12-10",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Opportunities moderation: users submit PENDING, cannot self-approve; admin can approve", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = new Date(Date.now() - 5000);

  const oppPayload = {
    submittedBy: ALICE_UID,
    title: "Junior Kotlin Developer",
    organization: "NileTech",
    category: "TECH",
    opportunityType: "JOB",
    city: "Cairo",
    country: "Egypt",
    remote: false,
    description: "Looking for a Kotlin & Jetpack Compose developer.",
    sourceName: "NileTech Careers",
    sourceUrl: "https://niletech.example.com/jobs/1",
    publishedDateText: "2026-12-11",
    sponsored: false,
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };

  // Alice cannot submit directly as APPROVED
  await assertFails(alice.collection("opportunities").doc("opp_1").set({ ...oppPayload, status: "APPROVED" }));
  // Alice can submit PENDING
  await assertSucceeds(alice.collection("opportunities").doc("opp_1").set(oppPayload));

  // Unverified email spoofing admin fails
  await assertFails(
    spoofAdmin.collection("opportunities").doc("opp_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin approves
  await assertSucceeds(
    admin.collection("opportunities").doc("opp_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered query for APPROVED succeeds; unfiltered non-admin list fails
  await assertSucceeds(alice.collection("opportunities").where("status", "==", "APPROVED").get());
  await assertFails(alice.collection("opportunities").get());
});

test("Fake job reports: reporter can create and read own; admin can review", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      opportunityId: "opp_1",
      opportunityTitle: "Suspicious Job",
      sourceName: "External",
      sourceUrl: "https://example.com/job",
      reason: "SCAM_FEE",
      details: "Asked for upfront registration fee.",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(alice.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bob.collection("reports").doc("rep_1").get());
  await assertSucceeds(admin.collection("reports").doc("rep_1").update({ status: "REVIEWED", updatedAt: new Date(Date.now() - 1000) }));
});
