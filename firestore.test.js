const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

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

test("Unauthenticated context: cannot read or write any user profile, horoscope, payment, or report", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("horoscopes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("payments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Intruder",
      email: "intruder@example.com",
      emailVerified: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner can create & update allowed fields; rejects future timestamp, ghost fields, & cross-user read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Harikumar G",
      email: "harikumarg004@gmail.com",
      emailVerified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Harikumar Nair",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Time Traveler",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject cross-user read and blanket list on users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("HoroscopeRecord: owner CRUD works with Kotlin schema; rejects @DocumentId id injection & cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const validHoroscope = {
    userId: ALICE_UID,
    name: "ഹരികുമാർ",
    gender: "MALE",
    birthDateFormatted: "18/11/1994",
    birthTimeFormatted: "07:45 AM",
    placeNameMalayalam: "പന്തളം",
    placeNameEnglish: "Pandalam",
    latitude: 9.225,
    longitude: 76.6784,
    lagnaRashiMal: "വൃശ്ചികം",
    chandraRashiMal: "ഇടവം",
    nakshatraMal: "രോഹിണി",
    pada: 2,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("horoscopes").doc("horo_1").set(validHoroscope)
  );

  // Subcollection list query succeeds even on owner collection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("horoscopes").get()
  );

  // Reject injecting @DocumentId 'id' inside fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("horoscopes").doc("horo_2").set({
      id: "horo_2",
      ...validHoroscope,
    })
  );

  // Cross-user read/list/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("horoscopes").doc("horo_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("horoscopes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("horoscopes").doc("horo_1").delete());
});

test("Zero-Trust Payment & Report Security: client cannot pay != 9900, cannot self-verify, and cannot forge reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 3000);

  // Client creating initial CREATED order at exact ₹99 (9900 paise) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("order_test_99").set({
      userId: ALICE_UID,
      orderId: "order_test_99",
      amountPaise: 9900,
      currency: "INR",
      gateway: "RAZORPAY",
      paymentStatus: "CREATED",
      receipt: "rcpt_alice_1",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject underpayment tamper (100 paise = ₹1)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("order_bad_amt").set({
      userId: ALICE_UID,
      orderId: "order_bad_amt",
      amountPaise: 100,
      currency: "INR",
      gateway: "RAZORPAY",
      paymentStatus: "CREATED",
      receipt: "rcpt_bad",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject client self-verifying payment directly
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("order_fake_ver").set({
      userId: ALICE_UID,
      orderId: "order_fake_ver",
      amountPaise: 9900,
      currency: "INR",
      gateway: "RAZORPAY",
      paymentStatus: "VERIFIED",
      receipt: "rcpt_fake",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("order_test_99").update({
      paymentStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seed verified report as server Admin SDK (rules disabled)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("reports").doc("rep_001").set({
      userId: ALICE_UID,
      reportId: "rep_001",
      orderId: "order_test_99",
      reportName: "പൂർണ്ണ ജാതക റിപ്പോർട്ട്",
      userName: "Harikumar",
      horoscopeOwnerName: "ഹരികുമാർ",
      birthDateFormatted: "18/11/1994",
      birthTimeFormatted: "07:45 AM",
      birthPlaceMalayalam: "പന്തളം",
      recipientEmail: "harikumarg004@gmail.com",
      amountPaise: 9900,
      currency: "INR",
      paymentStatus: "VERIFIED",
      generationStatus: "READY",
      emailStatus: "SENT",
      storageKey: "users/alice_uid_101/rep_001.pdf",
      pageCount: 16,
      createdAt: created,
      updatedAt: created,
    });
  });

  // Owner can read and list their verified reports
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_001").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reports").get());

  // Cross-user cannot read or list Alice's reports
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_001").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").get());

  // Client cannot forge or modify a report directly (only verified backend Admin SDK writes reports)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_forged").set({
      userId: ALICE_UID,
      reportId: "rep_forged",
      orderId: "order_forged",
      reportName: "Forged Report",
      userName: "Alice",
      horoscopeOwnerName: "Alice",
      birthDateFormatted: "01/01/2000",
      birthTimeFormatted: "09:00 AM",
      birthPlaceMalayalam: "Kochi",
      recipientEmail: "alice@example.com",
      amountPaise: 9900,
      currency: "INR",
      paymentStatus: "VERIFIED",
      generationStatus: "READY",
      emailStatus: "SENT",
      createdAt: created,
      updatedAt: created,
    })
  );
});
