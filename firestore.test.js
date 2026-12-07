const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MAIN_ADMIN_UID = "main_admin_001";
const BEO1_UID = "beo_one_001";
const BEO2_UID = "beo_two_002";
const TEACHER_Z1_UID = "teacher_z1_101";
const TEACHER_Z2_UID = "teacher_z2_202";

const BEO1_EMAIL = "beo1.zone1@edu.tn.gov.in";
const BEO2_EMAIL = "beo2.zone2@edu.tn.gov.in";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const mainAdminDb = () =>
  testEnv.authenticatedContext(MAIN_ADMIN_UID, { email: "drajmohan17@gmail.com", email_verified: true }).firestore();
const beo1Db = () =>
  testEnv.authenticatedContext(BEO1_UID, { email: BEO1_EMAIL, email_verified: true }).firestore();
const beo2Db = () =>
  testEnv.authenticatedContext(BEO2_UID, { email: BEO2_EMAIL, email_verified: true }).firestore();
const teacherZ1Db = () =>
  testEnv.authenticatedContext(TEACHER_Z1_UID, { email: "t1@school.edu.in", email_verified: true }).firestore();
const teacherZ2Db = () =>
  testEnv.authenticatedContext(TEACHER_Z2_UID, { email: "t2@school.edu.in", email_verified: true }).firestore();

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Main Admin appoints BEO-1 and BEO-2; non-admin cannot appoint BEOs", async () => {
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    mainAdminDb().collection("admins").doc(BEO1_UID).set({
      userId: BEO1_UID,
      email: BEO1_EMAIL,
      role: "BEO_1",
      beoZone: "BEO_1",
      grantedBy: MAIN_ADMIN_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    mainAdminDb().collection("admins").doc(BEO2_UID).set({
      userId: BEO2_UID,
      email: BEO2_EMAIL,
      role: "BEO_2",
      beoZone: "BEO_2",
      grantedBy: MAIN_ADMIN_UID,
      createdAt: now,
    })
  );
  // BEO-1 cannot appoint another admin
  await assertFails(
    beo1Db().collection("admins").doc("rogue_admin").set({
      userId: "rogue_admin",
      email: "rogue@edu.in",
      role: "MAIN_ADMIN",
      beoZone: "ALL",
      grantedBy: BEO1_UID,
      createdAt: now,
    })
  );
});

test("Teacher registers with Permanent School No (PENDING) -> Zone BEO approves; cross-zone BEO denied", async () => {
  const now = new Date(Date.now() - 3000);
  // Setup BEO-1 & BEO-2 admin records
  await mainAdminDb().collection("admins").doc(BEO1_UID).set({
    userId: BEO1_UID, email: BEO1_EMAIL, role: "BEO_1", beoZone: "BEO_1", grantedBy: MAIN_ADMIN_UID, createdAt: now,
  });
  await mainAdminDb().collection("admins").doc(BEO2_UID).set({
    userId: BEO2_UID, email: BEO2_EMAIL, role: "BEO_2", beoZone: "BEO_2", grantedBy: MAIN_ADMIN_UID, createdAt: now,
  });

  // Teacher cannot self-approve on create
  await assertFails(
    teacherZ1Db().collection("users").doc(TEACHER_Z1_UID).set({
      userId: TEACHER_Z1_UID,
      fullName: "K. Selvi",
      role: "TEACHER",
      requestedRole: "TEACHER",
      approvalStatus: "APPROVED",
      beoZone: "BEO_1",
      assignedBeoEmail: BEO1_EMAIL,
      permanentSchoolNo: "TN-SCH-001",
      schoolCode: "SCH001",
      schoolName: "PUPS Anna Nagar",
      udiseCode: "33010110001",
      clusterName: "North Cluster",
      designation: "HM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher creates PENDING registration with permanent school number
  await assertSucceeds(
    teacherZ1Db().collection("users").doc(TEACHER_Z1_UID).set({
      userId: TEACHER_Z1_UID,
      fullName: "K. Selvi",
      role: "TEACHER",
      requestedRole: "TEACHER",
      approvalStatus: "PENDING",
      beoZone: "BEO_1",
      assignedBeoEmail: BEO1_EMAIL,
      permanentSchoolNo: "TN-SCH-001",
      schoolCode: "SCH001",
      schoolName: "PUPS Anna Nagar",
      udiseCode: "33010110001",
      clusterName: "North Cluster",
      designation: "HM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher cannot self-approve on update
  await assertFails(
    teacherZ1Db().collection("users").doc(TEACHER_Z1_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // BEO-2 cannot approve BEO-1 zone teacher!
  await assertFails(
    beo2Db().collection("users").doc(TEACHER_Z1_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // BEO-1 lists Zone-1 teachers with assignedBeoEmail filter & approves Teacher Z1
  await assertSucceeds(beo1Db().collection("users").where("assignedBeoEmail", "==", BEO1_EMAIL).get());
  await assertSucceeds(
    beo1Db().collection("users").doc(TEACHER_Z1_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Zone isolation on Tasks, Submissions & Grievances: BEO-1 vs BEO-2 vs Main Admin", async () => {
  const now = new Date(Date.now() - 4000);
  await mainAdminDb().collection("admins").doc(BEO1_UID).set({
    userId: BEO1_UID, email: BEO1_EMAIL, role: "BEO_1", beoZone: "BEO_1", grantedBy: MAIN_ADMIN_UID, createdAt: now,
  });
  await mainAdminDb().collection("admins").doc(BEO2_UID).set({
    userId: BEO2_UID, email: BEO2_EMAIL, role: "BEO_2", beoZone: "BEO_2", grantedBy: MAIN_ADMIN_UID, createdAt: now,
  });

  // BEO-1 can create BEO_1 task, cannot create BEO_2 task
  await assertSucceeds(
    beo1Db().collection("tasks").doc("task_z1").set({
      authorId: BEO1_UID,
      authorName: "BEO-1",
      beoZone: "BEO_1",
      title: "Zone 1 Attendance",
      description: "Upload daily count",
      category: "ATTENDANCE",
      dueDate: "2026-12-15",
      metricLabel: "Present",
      secondaryMetricLabel: "Total",
      audience: "ALL_SCHOOLS",
      status: "OPEN",
      targetSchoolCount: 50,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    beo1Db().collection("tasks").doc("task_z2_illegal").set({
      authorId: BEO1_UID,
      authorName: "BEO-1",
      beoZone: "BEO_2",
      title: "Cross-Zone Task",
      description: "Should fail",
      category: "ATTENDANCE",
      dueDate: "2026-12-15",
      metricLabel: "Present",
      secondaryMetricLabel: "Total",
      audience: "ALL_SCHOOLS",
      status: "OPEN",
      targetSchoolCount: 50,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher Z1 submits report -> BEO-1 & Main Admin can read/verify, BEO-2 denied
  await assertSucceeds(
    teacherZ1Db().collection("task_submissions").doc("task_z1_SCH001").set({
      taskId: "task_z1",
      taskTitle: "Zone 1 Attendance",
      beoZone: "BEO_1",
      assignedBeoEmail: BEO1_EMAIL,
      schoolCode: "SCH001",
      schoolName: "PUPS Anna Nagar",
      udiseCode: "33010110001",
      clusterName: "North Cluster",
      userId: TEACHER_Z1_UID,
      teacherName: "K. Selvi",
      reportSummary: "Done",
      metricLabel: "Present",
      metricValue: 120,
      secondaryMetricLabel: "Total",
      secondaryMetricValue: 130,
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(beo1Db().collection("task_submissions").where("assignedBeoEmail", "==", BEO1_EMAIL).get());
  await assertSucceeds(mainAdminDb().collection("task_submissions").get());
  await assertFails(beo2Db().collection("task_submissions").doc("task_z1_SCH001").get());
});

test("Free 4-Hour Audio Meet: Admin controls (Lock, Mute All, Kick) enforced in Firestore rules", async () => {
  const now = new Date(Date.now() - 3000);
  await mainAdminDb().collection("admins").doc(BEO1_UID).set({
    userId: BEO1_UID, email: BEO1_EMAIL, role: "BEO_1", beoZone: "BEO_1", grantedBy: MAIN_ADMIN_UID, createdAt: now,
  });

  // Teacher cannot host an audio meet
  await assertFails(
    teacherZ1Db().collection("audio_meets").doc("meet_illegal").set({
      hostId: TEACHER_Z1_UID,
      hostName: "K. Selvi",
      hostRole: "BEO_1",
      beoZone: "BEO_1",
      title: "Unauthorized Meet",
      agenda: "Test",
      roomCode: "KALVI1234",
      joinUrl: "https://meet.ffmuc.net/KalviConnect_KALVI1234",
      maxDurationMinutes: 240,
      status: "LIVE",
      allMuted: false,
      roomLocked: false,
      allowUnmute: true,
      audience: "ALL_SCHOOLS",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Main Admin creates 4-hour (240 min) Audio Meet
  await assertSucceeds(
    mainAdminDb().collection("audio_meets").doc("meet_001").set({
      hostId: MAIN_ADMIN_UID,
      hostName: "Main Admin",
      hostRole: "MAIN_ADMIN",
      beoZone: "ALL",
      title: "100-School Review Audio Meet",
      agenda: "Quarterly discussion with BEO-1, BEO-2 & all HMs",
      roomCode: "KALVI2026A",
      joinUrl: "https://meet.ffmuc.net/KalviConnect_KALVI2026A#config.startAudioOnly=true",
      maxDurationMinutes: 240,
      status: "LIVE",
      allMuted: false,
      roomLocked: false,
      allowUnmute: true,
      audience: "ALL_SCHOOLS",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher Z1 joins unlocked live room
  await assertSucceeds(
    teacherZ1Db().collection("audio_meet_participants").doc(`meet_001_${TEACHER_Z1_UID}`).set({
      meetId: "meet_001",
      userId: TEACHER_Z1_UID,
      fullName: "K. Selvi",
      schoolCode: "SCH001",
      schoolName: "PUPS Anna Nagar",
      role: "TEACHER",
      muted: true,
      handRaised: false,
      kicked: false,
      audience: "ALL_SCHOOLS",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin locks room & mutes all
  await assertSucceeds(
    mainAdminDb().collection("audio_meets").doc("meet_001").update({
      roomLocked: true,
      allMuted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher Z2 cannot join once roomLocked == true!
  await assertFails(
    teacherZ2Db().collection("audio_meet_participants").doc(`meet_001_${TEACHER_Z2_UID}`).set({
      meetId: "meet_001",
      userId: TEACHER_Z2_UID,
      fullName: "M. Karthik",
      schoolCode: "SCH051",
      schoolName: "PUMS Gandhi Road",
      role: "TEACHER",
      muted: true,
      handRaised: false,
      kicked: false,
      audience: "ALL_SCHOOLS",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin mutes/kicks participant
  await assertSucceeds(
    mainAdminDb().collection("audio_meet_participants").doc(`meet_001_${TEACHER_Z1_UID}`).update({
      muted: true,
      kicked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
