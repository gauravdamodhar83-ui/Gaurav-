const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_101";
const PARENT_UID = "parent_202";
const OTHER_TEACHER_UID = "teacher_999";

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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(TEACHER_UID).collection("classes").get());
  await assertFails(unauthDb.collection("shared_students").doc("8A-001").get());
});

test("Teacher owns private classes and messages; other users denied", async () => {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_TEACHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).collection("classes").doc("cls_1").set({
      userId: TEACHER_UID,
      name: "8th A",
      subject: "Science",
      roomOrPeriod: "Period 1",
      colorIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).collection("classes").get()
  );

  await assertFails(
    otherDb.collection("users").doc(TEACHER_UID).collection("classes").get()
  );

  await assertFails(
    otherDb.collection("users").doc(TEACHER_UID).collection("classes").doc("cls_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    teacherDb.collection("users").doc(TEACHER_UID).collection("classes").doc("cls_2").set({
      userId: TEACHER_UID,
      name: "9th A",
      subject: "Math",
      roomOrPeriod: "Room 2",
      colorIndex: 1,
      extraHack: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Parent can get shared student feed by exact joinCode, cannot list or modify", async () => {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validFeed = {
    teacherUid: TEACHER_UID,
    joinCode: "8A-001",
    className: "8th A",
    studentName: "Student One",
    rollNumber: "001",
    lastStatus: "PRESENT",
    lastDateEpochDay: 20445,
    lastNote: "Marked via QR scan",
    attendancePercent: 100,
    presentCount: 5,
    absentCount: 0,
    lateCount: 0,
    excusedCount: 0,
    eventVersion: 1,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    teacherDb.collection("shared_students").doc("8A-001").set(validFeed)
  );

  // Parent can read exact doc by join code
  await assertSucceeds(
    parentDb.collection("shared_students").doc("8A-001").get()
  );

  // Nobody can list/scrape all students
  await assertFails(parentDb.collection("shared_students").get());
  await assertFails(teacherDb.collection("shared_students").get());

  // Parent cannot spoof attendance updates
  await assertFails(
    parentDb.collection("shared_students").doc("8A-001").update({
      lastStatus: "ABSENT",
      eventVersion: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Teacher can update status & post notice
  await assertSucceeds(
    teacherDb.collection("shared_students").doc("8A-001").update({
      lastStatus: "LATE",
      lastNote: "Bus delayed",
      latestNoticeTitle: "Exam Notice",
      latestNoticeBody: "Math quiz tomorrow",
      eventVersion: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    teacherDb.collection("shared_students").doc("8A-001").update({
      lastStatus: "PRESENT",
      eventVersion: 3,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    teacherDb.collection("shared_students").doc("8A-001").update({
      createdAt: new Date(Date.now() - 100),
      eventVersion: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
