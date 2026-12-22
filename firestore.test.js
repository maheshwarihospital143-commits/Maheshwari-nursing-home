const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "doctor_sumit_uid";
const BOB_UID = "other_user_uid";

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user cannot read or write hospital data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/patients`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/settings/hospital`).set({
      userId: ALICE_UID,
      hospitalName: "MNH Hospital",
      doctorName: "Dr. Sumit Maheshwari",
      address: "Dehgawan 243638",
      phonePrimary: "7078475000",
      openingDate: "15 March 2018",
      totalBeds: 20,
      defaultOpdFee: 200,
      defaultBedCharge: 800,
      uhidPrefix: "MNH",
      darkUnderlineName: true,
      darkThemeEnabled: false,
      autoDailyBackup: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Authenticated owner can create and update HospitalSettings; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/settings/hospital`).set({
      userId: ALICE_UID,
      hospitalName: "Maheshwari Hospital",
      hospitalSubtitle: "24/7 Emergency & Nursing Home",
      doctorName: "Dr. Sumit Maheshwari",
      qualification: "MBBS",
      address: "Maheshwari Nursing Home, Dehgawan - 243638",
      phonePrimary: "7078475000",
      phoneSecondary: "9760080142",
      openingDate: "15 March 2018",
      totalBeds: 20,
      defaultOpdFee: 200,
      defaultBedCharge: 800,
      uhidPrefix: "MNH",
      darkUnderlineName: true,
      darkThemeEnabled: false,
      autoDailyBackup: true,
      backupTreeUri: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/settings/hospital`).update({
      defaultOpdFee: 250,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bob.doc(`users/${ALICE_UID}/settings/hospital`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/settings/hospital`).update({
      hospitalName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("Authenticated owner can create, update, query patients; rejects ghost id or future timestamp", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/patients/pat_001`).set({
      userId: ALICE_UID,
      uhid: "MNH-20261216-0001",
      name: "Ramesh Kumar",
      age: "42Y",
      gender: "Male",
      mobile: "9876543210",
      guardianName: "Suresh Kumar",
      address: "Dehgawan",
      department: "IPD",
      status: "ADMITTED",
      bedNumber: 3,
      diagnosis: "High Fever",
      prescription: "Paracetamol 650mg BD",
      vitals: "BP 120/80, SpO2 98%",
      clinicalNotes: "Admitted under Dr. Sumit Maheshwari",
      dispositionDetail: "",
      admitDateKey: "2026-12-16",
      admitTimeDisplay: "16 Dec 2026, 05:10 PM",
      admitEpochMs: 1797441000000,
      dischargeTimeDisplay: "",
      totalBilled: 1000.0,
      discountAmount: 0.0,
      paidAmount: 500.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt, userId, uhid
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/patients/pat_001`).update({
      status: "DISCHARGED",
      bedNumber: 0,
      dischargeTimeDisplay: "16 Dec 2026, 06:00 PM",
      paidAmount: 1000.0,
      updatedAt: pastDate(1000),
    })
  );

  // Query list on user subcollection succeeds
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/patients`).get());

  // Cross-user list/get rejected
  await assertFails(bob.collection(`users/${ALICE_UID}/patients`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/patients/pat_001`).get());

  // Reject immutable UHID tamper
  await assertFails(
    alice.doc(`users/${ALICE_UID}/patients/pat_001`).update({
      uhid: "TAMPERED-001",
      updatedAt: pastDate(500),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    alice.doc(`users/${ALICE_UID}/patients/pat_002`).set({
      id: "pat_002",
      userId: ALICE_UID,
      uhid: "MNH-20261216-0002",
      name: "Sita Devi",
      age: "30Y",
      gender: "Female",
      department: "OPD",
      status: "OPD",
      bedNumber: 0,
      admitDateKey: "2026-12-16",
      admitTimeDisplay: "16 Dec 2026, 05:15 PM",
      admitEpochMs: 1797441300000,
      totalBilled: 200.0,
      discountAmount: 0.0,
      paidAmount: 200.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.doc(`users/${ALICE_UID}/patients/pat_003`).set({
      userId: ALICE_UID,
      uhid: "MNH-20261216-0003",
      name: "Future Patient",
      age: "20Y",
      gender: "Other",
      department: "OPD",
      status: "OPD",
      bedNumber: 0,
      admitDateKey: "2026-12-16",
      admitTimeDisplay: "16 Dec 2026, 05:20 PM",
      admitEpochMs: 1797441600000,
      totalBilled: 200.0,
      discountAmount: 0.0,
      paidAmount: 0.0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner can record Len-Den and patient billing transactions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/transactions/tx_001`).set({
      userId: ALICE_UID,
      patientId: "pat_001",
      patientUhid: "MNH-20261216-0001",
      patientName: "Ramesh Kumar",
      txType: "PAYMENT",
      category: "IPD Advance",
      paymentMode: "UPI",
      amount: 500.0,
      note: "Received via PhonePe",
      dateKey: "2026-12-16",
      timeDisplay: "05:12 PM",
      epochMs: 1797441120000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject zero or negative transaction amount
  await assertFails(
    alice.doc(`users/${ALICE_UID}/transactions/tx_002`).set({
      userId: ALICE_UID,
      patientId: "",
      patientUhid: "",
      patientName: "",
      txType: "EXPENSE",
      category: "Electricity",
      paymentMode: "CASH",
      amount: 0,
      note: "Invalid zero",
      dateKey: "2026-12-16",
      timeDisplay: "05:15 PM",
      epochMs: 1797441300000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user transaction access denied
  await assertFails(bob.collection(`users/${ALICE_UID}/transactions`).get());
});
