const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_1";
const OWNER_EMAIL = "owner@seagullfinance.test";
const EMP_UID = "emp_uid_1";
const EMP_EMAIL = "rahul@seagullfinance.test";
const EMP_INVITE_KEY = "rahul_at_seagullfinance_dot_test";
const STRANGER_UID = "stranger_uid_9";
const STRANGER_EMAIL = "stranger@other.test";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedOwnerAndEmployee() {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("org_config").doc("main").set({
      orgName: "SEAGULL ENTERPRISES PRIVATE FINANCE",
      publicName: "SANTOSH . S. HARCHANDE",
      contactPhone: "9867365562",
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      setupComplete: true,
      officeStartHour: 10,
      officeStartMinute: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc(OWNER_UID).set({
      uid: OWNER_UID,
      staffCode: "ADM-01",
      fullName: "Owner Admin",
      username: "owner",
      email: OWNER_EMAIL,
      role: "ADMIN",
      designation: "Owner / Admin",
      fieldEmployee: false,
      canGenerateAgreement: true,
      canEditOwnVisits: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("staff_directory").doc(EMP_INVITE_KEY).set({
      staffCode: "EMP-01",
      fullName: "Rahul Patil",
      username: "rahul",
      email: EMP_EMAIL,
      role: "EMPLOYEE",
      designation: "Field Marketing Executive",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc(EMP_UID).set({
      uid: EMP_UID,
      inviteKey: EMP_INVITE_KEY,
      staffCode: "EMP-01",
      fullName: "Rahul Patil",
      username: "rahul",
      email: EMP_EMAIL,
      role: "EMPLOYEE",
      designation: "Field Marketing Executive",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("First-time owner bootstrap succeeds atomically and blocks stranger hijack", async () => {
  const now = pastDate(2000);
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  const batch = ownerDb.batch();
  batch.set(ownerDb.collection("org_config").doc("main"), {
    orgName: "SEAGULL ENTERPRISES PRIVATE FINANCE",
    publicName: "SANTOSH . S. HARCHANDE",
    contactPhone: "9867365562",
    ownerUid: OWNER_UID,
    ownerEmail: OWNER_EMAIL,
    setupComplete: true,
    officeStartHour: 10,
    officeStartMinute: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(ownerDb.collection("members").doc(OWNER_UID), {
    uid: OWNER_UID,
    staffCode: "ADM-01",
    fullName: "Owner Admin",
    username: "owner",
    email: OWNER_EMAIL,
    role: "ADMIN",
    fieldEmployee: false,
    canGenerateAgreement: true,
    canEditOwnVisits: true,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Stranger cannot overwrite org_config or self-assign ADMIN
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, {
    email: STRANGER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    strangerDb.collection("members").doc(STRANGER_UID).set({
      uid: STRANGER_UID,
      staffCode: "ADM-99",
      fullName: "Hacker",
      username: "hacker",
      email: STRANGER_EMAIL,
      role: "ADMIN",
      fieldEmployee: false,
      canGenerateAgreement: true,
      canEditOwnVisits: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Invited employee can claim own role only with verified email matching staff_directory", async () => {
  await seedOwnerAndEmployee();
  const now = pastDate(2000);

  // Add second invite
  const emp2Email = "amit@seagullfinance.test";
  const emp2Key = "amit_at_seagullfinance_dot_test";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staff_directory").doc(emp2Key).set({
      staffCode: "EMP-02",
      fullName: "Amit Jadhav",
      username: "amit",
      email: emp2Email,
      role: "EMPLOYEE",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unverified email spoof must fail
  const unverifiedDb = testEnv.authenticatedContext("emp2_uid", {
    email: emp2Email,
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedDb.collection("members").doc("emp2_uid").set({
      uid: "emp2_uid",
      inviteKey: emp2Key,
      staffCode: "EMP-02",
      fullName: "Amit Jadhav",
      username: "amit",
      email: emp2Email,
      role: "EMPLOYEE",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Role escalation on invite claim must fail
  const verifiedDb = testEnv.authenticatedContext("emp2_uid", {
    email: emp2Email,
    email_verified: true,
  }).firestore();
  await assertFails(
    verifiedDb.collection("members").doc("emp2_uid").set({
      uid: "emp2_uid",
      inviteKey: emp2Key,
      staffCode: "EMP-02",
      fullName: "Amit Jadhav",
      username: "amit",
      email: emp2Email,
      role: "ADMIN",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid claim succeeds
  await assertSucceeds(
    verifiedDb.collection("members").doc("emp2_uid").set({
      uid: "emp2_uid",
      inviteKey: emp2Key,
      staffCode: "EMP-02",
      fullName: "Amit Jadhav",
      username: "amit",
      email: emp2Email,
      role: "EMPLOYEE",
      fieldEmployee: true,
      canGenerateAgreement: false,
      canEditOwnVisits: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("RBAC isolation on customers, marketing_visits, attendance, and payments", async () => {
  await seedOwnerAndEmployee();
  const now = pastDate(2000);
  const adminDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const empDb = testEnv.authenticatedContext(EMP_UID, { email: EMP_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Unauthenticated cannot read customers or visits
  await assertFails(unauthDb.collection("customers").get());
  await assertFails(unauthDb.collection("marketing_visits").get());

  // Employee creates marketing visit (own UID)
  await assertSucceeds(
    empDb.collection("marketing_visits").doc("visit_1").set({
      employeeUid: EMP_UID,
      employeeName: "Rahul Patil",
      staffCode: "EMP-01",
      shopName: "Shree Auto Garage",
      area: "Kothrud",
      address: "Near Karve Statue",
      visitDateKey: "2026-12-26",
      visitTimeText: "11:15 AM",
      purpose: "Business Finance Introduction",
      mobileConsent: false,
      followUpRequired: true,
      followUpDateKey: "2026-12-29",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employee filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    empDb.collection("marketing_visits").where("employeeUid", "==", EMP_UID).get()
  );
  await assertFails(empDb.collection("marketing_visits").get());

  // Admin unfiltered query succeeds
  await assertSucceeds(adminDb.collection("marketing_visits").get());

  // Employee cannot generate agreement without admin permission
  await assertFails(
    empDb.collection("agreements").doc("agr_1").set({
      customerId: "cust_1",
      customerName: "Test Customer",
      mobile: "9876543210",
      category: "VEHICLE_MORTGAGE",
      agreementDateKey: "2026-12-26",
      draftTitle: "Master Draft",
      renderedText: "Agreement body",
      employeeUid: EMP_UID,
      employeeName: "Rahul Patil",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attendance IN -> OUT transition allowed once; duplicate OUT denied
  await assertSucceeds(
    empDb.collection("attendance").doc("att_1").set({
      employeeUid: EMP_UID,
      employeeName: "Rahul Patil",
      staffCode: "EMP-01",
      dateKey: "2026-12-26",
      inTime: now,
      inTimeText: "10:02 AM",
      workingMinutes: 0,
      status: "IN",
      lateArrival: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    empDb.collection("attendance").doc("att_1").update({
      outTime: pastDate(500),
      outTimeText: "06:30 PM",
      workingMinutes: 508,
      status: "OUT",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    empDb.collection("attendance").doc("att_1").update({
      outTime: pastDate(100),
      outTimeText: "07:00 PM",
      workingMinutes: 538,
      status: "OUT",
      updatedAt: pastDate(100),
    })
  );

  // Payment creation by employee must be PENDING, not VERIFIED
  await assertFails(
    empDb.collection("payments").doc("pay_bad").set({
      receiptNo: "RCP-001",
      customerId: "cust_1",
      customerName: "Test Customer",
      mobile: "9876543210",
      amountReceived: 15000,
      paymentDateKey: "2026-12-26",
      paymentMode: "CASH",
      employeeUid: EMP_UID,
      employeeName: "Rahul Patil",
      verificationStatus: "VERIFIED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    empDb.collection("payments").doc("pay_1").set({
      receiptNo: "RCP-001",
      customerId: "cust_1",
      customerName: "Test Customer",
      mobile: "9876543210",
      amountReceived: 15000,
      paymentDateKey: "2026-12-26",
      paymentMode: "CASH",
      employeeUid: EMP_UID,
      employeeName: "Rahul Patil",
      verificationStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can verify payment
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      verificationStatus: "VERIFIED",
      verifiedByName: "Owner Admin",
      updatedAt: pastDate(500),
    })
  );
});

test("Audit logs are strictly append-only and admin-readable", async () => {
  await seedOwnerAndEmployee();
  const now = pastDate(1000);
  const adminDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const empDb = testEnv.authenticatedContext(EMP_UID, { email: EMP_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    empDb.collection("audit_logs").doc("log_1").set({
      actorUid: EMP_UID,
      actorName: "Rahul Patil",
      actorRole: "EMPLOYEE",
      action: "CREATE_VISIT",
      entityType: "marketing_visits",
      entityId: "visit_1",
      summary: "Added visit for Shree Auto Garage",
      createdAt: now,
    })
  );
  await assertFails(empDb.collection("audit_logs").get());
  await assertSucceeds(adminDb.collection("audit_logs").get());
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
  await assertFails(adminDb.collection("audit_logs").doc("log_1").update({ summary: "Tampered" }));
});
