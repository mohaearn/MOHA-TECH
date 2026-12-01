const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "aminibro88@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserCreatePayload(uid, email = "alice@example.com") {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: "Alice User",
    email,
    balanceCents: 0,
    todayEarnedCents: 0,
    totalEarnedCents: 0,
    totalWithdrawnCents: 0,
    lastEarnDate: "2026-11-27",
    checkInStreak: 0,
    spinCountToday: 0,
    completedOfferIds: [],
    referralCode: "HB-ALICE1",
    level1Count: 0,
    level2Count: 0,
    deviceHash: "devhash_abcdef123456",
    accountStatus: "active",
    welcomeBonusCents: 0,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("transactions").get());
  await assertFails(unauthDb.collection("withdrawals").get());
  await assertFails(unauthDb.collection("referrals").get());
});

test("User creation enforces initial zero balance, active status, and rejects ghost fields or @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Valid creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID))
  );

  // Reject non-zero initial balance
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserCreatePayload(BOB_UID, "bob@example.com"),
      balanceCents: 5000,
    })
  );

  // Reject @DocumentId 'id' inside document body
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserCreatePayload(BOB_UID, "bob@example.com"),
      id: BOB_UID,
    })
  );

  // Reject ghost field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserCreatePayload(BOB_UID, "bob@example.com"),
      isAdmin: true,
    })
  );
});

test("User isolation, daily earning cap, and anti-tampering balance rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID)));

  // Cross-user read/update denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ balanceCents: 100 }));

  // Valid rewarded ad earn (+$0.05 = 5 cents)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balanceCents: 5,
      todayEarnedCents: 5,
      totalEarnedCents: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject arbitrary large balance jump (> 50 cents in single earn)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balanceCents: 5000,
      todayEarnedCents: 200,
      totalEarnedCents: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject exceeding daily earning limit (> 200 cents)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balanceCents: 55,
      todayEarnedCents: 205,
      totalEarnedCents: 55,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balanceCents: 10,
      todayEarnedCents: 10,
      totalEarnedCents: 10,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Transactions: scoped query succeeds, unfiltered fails, credit cap enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "REWARDED_AD",
      title: "Watched Rewarded Ad",
      amountCents: 5,
      credit: true,
      status: "completed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject > 50 cents self-credit
  await assertFails(
    aliceDb.collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      type: "OFFER",
      title: "Hack",
      amountCents: 5000,
      credit: true,
      status: "completed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped query succeeds
  await assertSucceeds(
    aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query fails
  await assertFails(aliceDb.collection("transactions").get());
  await assertFails(bobDb.collection("transactions").where("userId", "==", ALICE_UID).get());
});

test("Withdrawals: minimum $5.00 enforced, terminal state locking, admin approval with verified email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Reject withdrawal under $5.00 (499 cents)
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_low").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      fullName: "Alice User",
      method: "PayPal",
      accountDetails: "alice@paypal.com",
      amountCents: 499,
      status: "pending",
      txId: "tx_wd_low",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid $5.00 withdrawal
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      fullName: "Alice User",
      method: "PayPal",
      accountDetails: "alice@paypal.com",
      amountCents: 500,
      status: "pending",
      txId: "tx_wd_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin user cannot approve own withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Spoofed admin (email_verified == false) rejected
  const spoofAdminDb = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofAdminDb.collection("withdrawals").doc("wd_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin approves withdrawal
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "approved",
      adminNote: "Paid via PayPal",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: cannot update once approved
  await assertFails(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "rejected",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Referrals & Device Locks: two-tier claims and one-account-per-device", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Device lock create succeeds once, fails overwrite
  await assertSucceeds(
    aliceDb.collection("device_locks").doc("devhash_1").set({
      ownerUid: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("device_locks").doc("devhash_1").set({
      ownerUid: BOB_UID,
      createdAt: now,
    })
  );

  // Bob creates referral pointing to Alice (L1)
  await assertSucceeds(
    bobDb.collection("referrals").doc("ref_bob").set({
      referrerUid: ALICE_UID,
      referredUid: BOB_UID,
      referredName: "Bob User",
      l1BonusCents: 50,
      l2BonusCents: 10,
      l1Claimed: false,
      l2Claimed: false,
      status: "verified",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot claim Alice's L1 bonus
  await assertFails(
    bobDb.collection("referrals").doc("ref_bob").update({
      l1Claimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can query her referrals and claim L1
  await assertSucceeds(
    aliceDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("referrals").doc("ref_bob").update({
      l1Claimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Welcome bonus: $0.10 without referral and $0.20 cap with referral", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserCreatePayload(BOB_UID)));

  // Standard welcome bonus +$0.10 when no referral code is used
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      welcomeBonusCents: 10,
      balanceCents: 10,
      totalEarnedCents: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot claim standard +$0.10 a second time
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      welcomeBonusCents: 10,
      balanceCents: 20,
      totalEarnedCents: 20,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob signs up with referral code directly -> +$0.20 welcome bonus
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      referredByUid: ALICE_UID,
      welcomeBonusCents: 20,
      balanceCents: 20,
      totalEarnedCents: 20,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
