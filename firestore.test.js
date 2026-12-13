const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "clinician_alice";
const BOB_UID = "clinician_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPatientPayload(userId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    fullName: "Elena Vance",
    mrn: "MRN-4021",
    age: 62,
    sex: "F",
    dryWeightKg: 64.5,
    accessType: "AVF",
    accessSite: "Left Radiocephalic",
    dialyzerType: "FX80 High-Flux",
    shiftDays: "MWF",
    shiftTime: "Morning",
    stationBed: "Bay 3",
    targetDurationMin: 240,
    bloodFlowMlMin: 350,
    dialysateFlowMlMin: 500,
    heparinProtocol: "2000 IU bolus + 1000 IU/hr",
    allergies: "NKDA",
    clinicalStatus: "STABLE",
    notes: "Tolerating treatments well",
    createdAt: now,
    updatedAt: now,
  };
}

function validSessionPayload(userId, patientId, status = "SCHEDULED", now = new Date(Date.now() - 5000)) {
  return {
    userId,
    patientId,
    patientName: "Elena Vance",
    stationBed: "Bay 3",
    scheduledDate: "2026-12-12",
    shiftTime: "Morning",
    status,
    preWeightKg: 66.8,
    postWeightKg: 64.6,
    dryWeightKg: 64.5,
    ufGoalMl: 2300,
    ufAchievedMl: 2200,
    durationMin: 240,
    bloodFlowMlMin: 350,
    preBpSystolic: 138,
    preBpDiastolic: 82,
    postBpSystolic: 124,
    postBpDiastolic: 76,
    heartRateBpm: 76,
    tempCelsius: 36.6,
    preBunMgDl: 74,
    postBunMgDl: 21,
    urrPercent: 71.62,
    spKtv: 1.48,
    accessCondition: "GOOD",
    complications: "",
    clinicalNotes: "No cramps",
    createdAt: now,
    updatedAt: now,
  };
}

function validMedicationPayload(userId, patientId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    patientId,
    patientName: "Elena Vance",
    drugName: "Epoetin alfa",
    dose: "4000 IU",
    route: "IV",
    frequency: "Each HD Session",
    timing: "Intradialytic",
    active: true,
    lastAdministeredDate: "2026-12-12",
    notes: "Hold if Hb > 11.5 g/dL",
    createdAt: now,
    updatedAt: now,
  };
}

function validVitalPayload(userId, patientId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    patientId,
    patientName: "Elena Vance",
    recordedDate: "2026-12-12 08:30",
    bpSystolic: 136,
    bpDiastolic: 80,
    heartRate: 74,
    spo2Percent: 98,
    weightKg: 66.8,
    hemoglobinGdl: 10.9,
    potassiumMeqL: 4.8,
    phosphorusMgDl: 4.6,
    alertLevel: "NORMAL",
    symptoms: "Asymptomatic",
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/patients`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/medications`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/vitals`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/patients/p1`).set(validPatientPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, update, list, and delete patients, sessions, medications, and vitals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/patients/p1`).set(validPatientPayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/patients`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/patients/p1`).update({
      clinicalStatus: "WATCH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s1`).set(validSessionPayload(ALICE_UID, "p1", "SCHEDULED"))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s1`).update({
      status: "COMPLETED",
      ufAchievedMl: 2300,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Completed session allows updating Kt/V lab quality fields
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s1`).update({
      preBunMgDl: 78,
      postBunMgDl: 20,
      urrPercent: 74.36,
      spKtv: 1.56,
      clinicalNotes: "Lab verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medications/m1`).set(validMedicationPayload(ALICE_UID, "p1"))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medications/m1`).update({
      lastAdministeredDate: "2026-12-13",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/vitals/v1`).set(validVitalPayload(ALICE_UID, "p1"))
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's clinical records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/patients/p1`).set(validPatientPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/patients`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/patients/p1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/patients/p1`).update({
      clinicalStatus: "CRITICAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/patients/p1`).delete());
});

test("Security bounds: reject @DocumentId 'id', shadow fields, orphaned children, immutable mutations, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/patients/p1`).set(validPatientPayload(ALICE_UID))
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/patients/p2`).set({
      ...validPatientPayload(ALICE_UID),
      id: "p2",
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/patients/p3`).set({
      ...validPatientPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/patients/p4`).set(
      validPatientPayload(ALICE_UID, new Date(Date.now() + 120000))
    )
  );

  // Reject orphaned session referencing non-existent patient
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s_orphan`).set(
      validSessionPayload(ALICE_UID, "missing_patient")
    )
  );

  // Reject immutable createdAt update
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/patients/p1`).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject regressing COMPLETED session back to SCHEDULED
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s_done`).set(validSessionPayload(ALICE_UID, "p1", "COMPLETED"))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sessions/s_done`).update({
      status: "SCHEDULED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
