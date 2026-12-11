const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SHEIKH_UID = "sheikh_uid_1";
const SHEIKH_EMAIL = "khalafkdp@gmail.com";
const LEGACY_SHEIKH_UID = "legacy_sheikh_uid";
const LEGACY_SHEIKH_EMAIL = "khalaf.md2004@gmail.com";
const STAFF_UID = "staff_uid_2";
const STAFF_EMAIL = "staff.admin@example.com";
const STAFF_INVITE_ID = "staff_admin_example_com";
const OUTSIDER_UID = "outsider_uid_3";
const OUTSIDER_EMAIL = "stranger@example.com";
const TRIBE_ID = "diwan_main";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsPast(ms = 2000) {
  return new Date(Date.now() - ms);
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

async function seedSheikhAndTribe() {
  const now = tsPast(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users_profiles").doc(SHEIKH_UID).set({
      uid: SHEIKH_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: SHEIKH_EMAIL,
      displayName: "الشيخ",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tribes").doc(TRIBE_ID).set({
      name: "ديوان العشيرة",
      description: "الديوان الرسمي",
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("branches").doc("branch_1").set({
      tribeId: TRIBE_ID,
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      name: "فخذ البو سالم",
      demoData: false,
      archived: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("families").doc("family_1").set({
      tribeId: TRIBE_ID,
      branchId: "branch_1",
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      name: "عائلة الحاج جاسم",
      demoData: false,
      archived: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc("member_1").set({
      tribeId: TRIBE_ID,
      branchId: "branch_1",
      familyId: "family_1",
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      membershipNumber: "SH-1001",
      fullName: "حيدر جاسم محمد",
      fatherName: "جاسم",
      grandFatherName: "محمد",
      birthDateMillis: 631152000000,
      primaryPhone: "07700000001",
      consentRecorded: true,
      status: "ACTIVE",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedSheikhAndTribe();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("members").doc("member_1").get());
  await assertFails(unauthDb.collection("members").where("staffUids", "array-contains", SHEIKH_UID).get());
  await assertFails(unauthDb.collection("branches").doc("b2").set({ name: "Test" }));
});

test("Email spoofing and self-promotion to SHEIKH are rejected", async () => {
  const now = tsPast();
  // Unverified email pretending to be bootstrapped Sheikh
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: SHEIKH_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofedDb.collection("users_profiles").doc("spoof_uid").set({
      uid: "spoof_uid",
      ownerUid: "spoof_uid",
      tribeId: TRIBE_ID,
      email: SHEIKH_EMAIL,
      displayName: "Spoof",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Random verified user cannot register without invite
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, {
    email: OUTSIDER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    outsiderDb.collection("users_profiles").doc(OUTSIDER_UID).set({
      uid: OUTSIDER_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: OUTSIDER_EMAIL,
      displayName: "Stranger",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Bootstrapped Sheikh profile creation, invite flow, and staff permission isolation", async () => {
  const now = tsPast(3000);
  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();

  // Sheikh creates own profile
  await assertSucceeds(
    sheikhDb.collection("users_profiles").doc(SHEIKH_UID).set({
      uid: SHEIKH_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: SHEIKH_EMAIL,
      displayName: "الشيخ",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sheikh invites staff with ONLY payment permission
  await assertSucceeds(
    sheikhDb.collection("invites").doc(STAFF_INVITE_ID).set({
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      staffName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "PENDING",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();

  // Staff cannot escalate permissions when claiming invite
  await assertFails(
    staffDb.collection("users_profiles").doc(STAFF_UID).set({
      uid: STAFF_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      displayName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: true, // forbidden escalation!
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Staff claims invite with exact permissions
  await assertSucceeds(
    staffDb.collection("users_profiles").doc(STAFF_UID).set({
      uid: STAFF_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      displayName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Staff cannot update own role or permissions
  await assertFails(
    staffDb.collection("users_profiles").doc(STAFF_UID).update({
      role: "SHEIKH",
      updatedAt: tsPast(500),
    })
  );
  await assertFails(
    staffDb.collection("users_profiles").doc(STAFF_UID).update({
      canManageMembers: true,
      updatedAt: tsPast(500),
    })
  );
});

test("Branch, Family, Member, Case, CaseMember, Payment, AuditLog lifecycle and constraints", async () => {
  await seedSheikhAndTribe();
  const now = tsPast(2000);
  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();

  // Client-aligned filtered query succeeds, unfiltered fails
  await assertSucceeds(
    sheikhDb.collection("members").where("staffUids", "array-contains", SHEIKH_UID).get()
  );
  await assertFails(sheikhDb.collection("members").get());

  // Shadow update with ghost field fails
  await assertFails(
    sheikhDb.collection("branches").doc("branch_1").update({
      name: "فخذ محدث",
      isVerified: true,
      updatedAt: tsPast(500),
    })
  );

  // Create case and case_member in batch (mirrors Kotlin batch create)
  const batch = sheikhDb.batch();
  batch.set(sheikhDb.collection("cases").doc("case_1"), {
    tribeId: TRIBE_ID,
    ownerUid: SHEIKH_UID,
    staffUids: [SHEIKH_UID, STAFF_UID],
    referenceNumber: "DY-2026-001",
    title: "دية حادث مروري",
    targetAmount: 10000000,
    totalSharesAmount: 5000000,
    totalCollectedAmount: 0,
    includedCount: 1,
    status: "OPEN",
    demoData: false,
    createdByUid: SHEIKH_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(sheikhDb.collection("case_members").doc("cm_1"), {
    tribeId: TRIBE_ID,
    caseId: "case_1",
    memberId: "member_1",
    branchId: "branch_1",
    familyId: "family_1",
    ownerUid: SHEIKH_UID,
    staffUids: [SHEIKH_UID, STAFF_UID],
    memberName: "حيدر جاسم محمد",
    branchName: "فخذ البو سالم",
    familyName: "عائلة الحاج جاسم",
    shareAmount: 5000000,
    paidAmount: 0,
    remainingAmount: 5000000,
    paymentStatus: "UNPAID",
    demoData: false,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Payment cannot exceed shareAmount
  await assertFails(
    sheikhDb.collection("case_members").doc("cm_1").update({
      paidAmount: 6000000,
      remainingAmount: 0,
      paymentStatus: "COMPLETED",
      updatedAt: tsPast(400),
    })
  );

  // Valid partial payment + audit log
  await assertSucceeds(
    sheikhDb.collection("payments").doc("pay_1").set({
      tribeId: TRIBE_ID,
      caseId: "case_1",
      caseMemberId: "cm_1",
      memberId: "member_1",
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      memberName: "حيدر جاسم محمد",
      caseTitle: "دية حادث مروري",
      amount: 2000000,
      paymentType: "PAYMENT",
      paymentDateMillis: Date.now(),
      receiverName: "الشيخ",
      recordedByUid: SHEIKH_UID,
      recordedByName: "الشيخ",
      demoData: false,
      createdAt: tsPast(300),
      updatedAt: tsPast(300),
    })
  );

  await assertSucceeds(
    sheikhDb.collection("audit_logs").doc("log_1").set({
      tribeId: TRIBE_ID,
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      actorUid: SHEIKH_UID,
      actorName: "الشيخ",
      actionType: "PAYMENT_RECORD",
      entityType: "PAYMENT",
      entityId: "pay_1",
      summary: "تسجيل دفعة بمبلغ 2,000,000 د.ع",
      createdAt: tsPast(200),
    })
  );

  // Audit log cannot be updated or deleted
  await assertFails(sheikhDb.collection("audit_logs").doc("log_1").update({ summary: "tampered" }));
  await assertFails(sheikhDb.collection("audit_logs").doc("log_1").delete());
});

test("Full first-time Sheikh bootstrap, atomic invite claim with tribe sync, and re-invite after revoke", async () => {
  const now = tsPast(3000);
  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();

  // 1. Pre-bootstrap existence checks on missing docs succeed for bootstrapped Sheikh
  await assertSucceeds(sheikhDb.collection("users_profiles").doc(SHEIKH_UID).get());
  await assertSucceeds(sheikhDb.collection("tribes").doc(TRIBE_ID).get());
  await assertSucceeds(sheikhDb.collection("app_settings").doc(TRIBE_ID).get());

  // 2. Atomic Sheikh bootstrap batch succeeds
  const bootBatch = sheikhDb.batch();
  bootBatch.set(sheikhDb.collection("users_profiles").doc(SHEIKH_UID), {
    uid: SHEIKH_UID,
    ownerUid: SHEIKH_UID,
    tribeId: TRIBE_ID,
    email: SHEIKH_EMAIL,
    displayName: "الشيخ",
    role: "SHEIKH",
    status: "ACTIVE",
    canManageMembers: true,
    canManageCases: true,
    canRecordPayments: true,
    canViewReports: true,
    createdAt: now,
    updatedAt: now,
  });
  bootBatch.set(sheikhDb.collection("tribes").doc(TRIBE_ID), {
    name: "الديوان العشائري",
    description: "الديوان المركزي",
    ownerUid: SHEIKH_UID,
    staffUids: [SHEIKH_UID],
    createdAt: now,
    updatedAt: now,
  });
  bootBatch.set(sheikhDb.collection("app_settings").doc(TRIBE_ID), {
    tribeId: TRIBE_ID,
    ownerUid: SHEIKH_UID,
    staffUids: [SHEIKH_UID],
    adultAgeThreshold: 18,
    currencyCode: "IQD",
    privacyPolicyText: "سياسة الخصوصية",
    retentionPolicyDays: 1825,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(bootBatch.commit());

  // 3. Sheikh checks missing invite doc, creates invite, revokes, then re-invites via update
  await assertSucceeds(sheikhDb.collection("invites").doc(STAFF_INVITE_ID).get());
  await assertSucceeds(
    sheikhDb.collection("invites").doc(STAFF_INVITE_ID).set({
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      staffName: "موظف الديوان",
      role: "ADMIN_STAFF",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sheikhDb.collection("invites").doc(STAFF_INVITE_ID).update({
      status: "REVOKED",
      updatedAt: tsPast(1500),
    })
  );
  await assertSucceeds(
    sheikhDb.collection("invites").doc(STAFF_INVITE_ID).update({
      staffName: "موظف الديوان المعتمد",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      updatedAt: tsPast(1000),
    })
  );

  // 4. Invited staff claims invite atomically AND joins tribe + settings staffUids
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  const claimBatch = staffDb.batch();
  claimBatch.set(staffDb.collection("users_profiles").doc(STAFF_UID), {
    uid: STAFF_UID,
    ownerUid: SHEIKH_UID,
    tribeId: TRIBE_ID,
    email: STAFF_EMAIL,
    displayName: "موظف الديوان المعتمد",
    role: "ADMIN_STAFF",
    status: "ACTIVE",
    canManageMembers: true,
    canManageCases: false,
    canRecordPayments: true,
    canViewReports: true,
    createdAt: tsPast(500),
    updatedAt: tsPast(500),
  });
  claimBatch.update(staffDb.collection("invites").doc(STAFF_INVITE_ID), {
    status: "ACCEPTED",
    acceptedByUid: STAFF_UID,
    updatedAt: tsPast(500),
  });
  claimBatch.update(staffDb.collection("tribes").doc(TRIBE_ID), {
    staffUids: [SHEIKH_UID, STAFF_UID],
    updatedAt: tsPast(500),
  });
  claimBatch.update(staffDb.collection("app_settings").doc(TRIBE_ID), {
    staffUids: [SHEIKH_UID, STAFF_UID],
    updatedAt: tsPast(500),
  });
  await assertSucceeds(claimBatch.commit());

  // 5. Staff can now read tribe & settings immediately
  await assertSucceeds(staffDb.collection("tribes").doc(TRIBE_ID).get());
  await assertSucceeds(staffDb.collection("app_settings").doc(TRIBE_ID).get());

  // 6. Outsider cannot inject themselves into tribe staffUids
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, {
    email: OUTSIDER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    outsiderDb.collection("tribes").doc(TRIBE_ID).update({
      staffUids: [SHEIKH_UID, STAFF_UID, OUTSIDER_UID],
      updatedAt: tsPast(200),
    })
  );
});

test("Legacy email is rejected and khalafkdp@gmail.com executes safe one-time ownership transfer preserving all data", async () => {
  const assert = require("node:assert/strict");
  const now = tsPast(5000);

  // Seed a full existing Diwan owned by LEGACY_SHEIKH_UID (khalaf.md2004@gmail.com)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users_profiles").doc(LEGACY_SHEIKH_UID).set({
      uid: LEGACY_SHEIKH_UID,
      ownerUid: LEGACY_SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: LEGACY_SHEIKH_EMAIL,
      displayName: "الشيخ السابق",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users_profiles").doc(STAFF_UID).set({
      uid: STAFF_UID,
      ownerUid: LEGACY_SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      displayName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("invites").doc(STAFF_INVITE_ID).set({
      ownerUid: LEGACY_SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      staffName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "ACCEPTED",
      acceptedByUid: STAFF_UID,
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tribes").doc(TRIBE_ID).set({
      name: "الديوان العشائري",
      description: "بيانات قائمة",
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("app_settings").doc(TRIBE_ID).set({
      tribeId: TRIBE_ID,
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      adultAgeThreshold: 18,
      currencyCode: "IQD",
      privacyPolicyText: "سياسة الخصوصية",
      retentionPolicyDays: 1825,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("branches").doc("branch_1").set({
      tribeId: TRIBE_ID,
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      name: "فخذ البو سالم",
      demoData: false,
      archived: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("families").doc("family_1").set({
      tribeId: TRIBE_ID,
      branchId: "branch_1",
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      name: "عائلة الحاج جاسم",
      demoData: false,
      archived: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc("member_1").set({
      tribeId: TRIBE_ID,
      branchId: "branch_1",
      familyId: "family_1",
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      membershipNumber: "SH-1001",
      fullName: "حيدر جاسم محمد",
      fatherName: "جاسم",
      grandFatherName: "محمد",
      birthDateMillis: 631152000000,
      primaryPhone: "07700000001",
      consentRecorded: true,
      status: "ACTIVE",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("cases").doc("case_1").set({
      tribeId: TRIBE_ID,
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      referenceNumber: "DY-2026-001",
      title: "دية قائمة",
      targetAmount: 10000000,
      totalSharesAmount: 5000000,
      totalCollectedAmount: 1000000,
      includedCount: 1,
      status: "OPEN",
      demoData: false,
      createdByUid: LEGACY_SHEIKH_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("case_members").doc("cm_1").set({
      tribeId: TRIBE_ID,
      caseId: "case_1",
      memberId: "member_1",
      branchId: "branch_1",
      familyId: "family_1",
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      memberName: "حيدر جاسم محمد",
      branchName: "فخذ البو سالم",
      familyName: "عائلة الحاج جاسم",
      shareAmount: 5000000,
      paidAmount: 1000000,
      remainingAmount: 4000000,
      paymentStatus: "PARTIAL",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("payments").doc("pay_1").set({
      tribeId: TRIBE_ID,
      caseId: "case_1",
      caseMemberId: "cm_1",
      memberId: "member_1",
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      memberName: "حيدر جاسم محمد",
      caseTitle: "دية قائمة",
      amount: 1000000,
      paymentType: "PAYMENT",
      paymentDateMillis: Date.now(),
      receiverName: "الشيخ السابق",
      recordedByUid: LEGACY_SHEIKH_UID,
      recordedByName: "الشيخ السابق",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("audit_logs").doc("log_1").set({
      tribeId: TRIBE_ID,
      ownerUid: LEGACY_SHEIKH_UID,
      staffUids: [LEGACY_SHEIKH_UID, STAFF_UID],
      actorUid: LEGACY_SHEIKH_UID,
      actorName: "الشيخ السابق",
      actionType: "PAYMENT_RECORD",
      entityType: "PAYMENT",
      entityId: "pay_1",
      summary: "دفعة سابقة",
      createdAt: now,
    });
  });

  // 1. Legacy email (if signing in with a new UID) can no longer bootstrap as SHEIKH
  const legacyNewUidDb = testEnv.authenticatedContext("legacy_new_uid", {
    email: LEGACY_SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    legacyNewUidDb.collection("users_profiles").doc("legacy_new_uid").set({
      uid: "legacy_new_uid",
      ownerUid: "legacy_new_uid",
      tribeId: TRIBE_ID,
      email: LEGACY_SHEIKH_EMAIL,
      displayName: "Legacy",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: tsPast(1000),
      updatedAt: tsPast(1000),
    })
  );

  // 2. Outsider cannot read or transfer ownership
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, {
    email: OUTSIDER_EMAIL,
    email_verified: true,
    name: "khalafkdp",
  }).firestore();
  await assertFails(outsiderDb.collection("tribes").doc(TRIBE_ID).get());
  await assertFails(
    outsiderDb.collection("tribes").doc(TRIBE_ID).update({
      ownerUid: OUTSIDER_UID,
      staffUids: [OUTSIDER_UID, STAFF_UID],
      updatedAt: tsPast(900),
    })
  );

  // 3. Verified khalafkdp@gmail.com reads existing tribe + settings and executes safe one-time transfer
  const newSheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
    name: "khalafkdp",
  }).firestore();

  const tribeSnap = await assertSucceeds(newSheikhDb.collection("tribes").doc(TRIBE_ID).get());
  assert.equal(tribeSnap.data().ownerUid, LEGACY_SHEIKH_UID);
  await assertSucceeds(newSheikhDb.collection("app_settings").doc(TRIBE_ID).get());

  // Step 1: Create new Sheikh profile
  await assertSucceeds(
    newSheikhDb.collection("users_profiles").doc(SHEIKH_UID).set({
      uid: SHEIKH_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: SHEIKH_EMAIL,
      displayName: "khalafkdp",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: tsPast(800),
      updatedAt: tsPast(800),
    })
  );

  // Step 2: Query oldOwnerUid collections and transfer without deleting data
  const oldProfiles = await assertSucceeds(
    newSheikhDb.collection("users_profiles").where("ownerUid", "==", LEGACY_SHEIKH_UID).get()
  );
  assert.equal(oldProfiles.size, 2);

  // Demote old Sheikh profile
  await assertSucceeds(
    newSheikhDb.collection("users_profiles").doc(LEGACY_SHEIKH_UID).update({
      ownerUid: SHEIKH_UID,
      role: "ADMIN_STAFF",
      status: "SUSPENDED",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: false,
      canViewReports: false,
      updatedAt: tsPast(700),
    })
  );
  // Transfer staff profile (cannot alter staff role/permissions during transfer)
  await assertSucceeds(
    newSheikhDb.collection("users_profiles").doc(STAFF_UID).update({
      ownerUid: SHEIKH_UID,
      updatedAt: tsPast(700),
    })
  );
  // Transfer invite
  await assertSucceeds(
    newSheikhDb.collection("invites").where("ownerUid", "==", LEGACY_SHEIKH_UID).get()
  );
  await assertSucceeds(
    newSheikhDb.collection("invites").doc(STAFF_INVITE_ID).update({
      ownerUid: SHEIKH_UID,
      updatedAt: tsPast(700),
    })
  );

  // Transfer clan, case, payment, and audit docs preserving content
  for (const [col, docId] of [
    ["branches", "branch_1"],
    ["families", "family_1"],
    ["members", "member_1"],
    ["cases", "case_1"],
    ["case_members", "cm_1"],
    ["payments", "pay_1"],
  ]) {
    const qSnap = await assertSucceeds(
      newSheikhDb.collection(col).where("ownerUid", "==", LEGACY_SHEIKH_UID).get()
    );
    assert.equal(qSnap.size, 1);
    await assertSucceeds(
      newSheikhDb.collection(col).doc(docId).update({
        ownerUid: SHEIKH_UID,
        staffUids: [SHEIKH_UID, STAFF_UID],
        updatedAt: tsPast(600),
      })
    );
  }

  // Audit log transfer keeps all content immutable
  await assertSucceeds(
    newSheikhDb.collection("audit_logs").where("ownerUid", "==", LEGACY_SHEIKH_UID).get()
  );
  await assertFails(
    newSheikhDb.collection("audit_logs").doc("log_1").update({
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      summary: "tampered",
    })
  );
  await assertSucceeds(
    newSheikhDb.collection("audit_logs").doc("log_1").update({
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
    })
  );

  // Step 3: Transfer tribe & settings + log transfer
  await assertSucceeds(
    newSheikhDb.collection("tribes").doc(TRIBE_ID).update({
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      updatedAt: tsPast(500),
    })
  );
  await assertSucceeds(
    newSheikhDb.collection("app_settings").doc(TRIBE_ID).update({
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      updatedAt: tsPast(500),
    })
  );
  await assertSucceeds(
    newSheikhDb.collection("audit_logs").doc("log_transfer").set({
      tribeId: TRIBE_ID,
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      actorUid: SHEIKH_UID,
      actorName: "khalafkdp",
      actionType: "SHEIKH_TRANSFER",
      entityType: "SYSTEM",
      entityId: TRIBE_ID,
      summary: "نقل ملكية الديوان وصلاحيات الشيخ الرئيسي",
      createdAt: tsPast(400),
    })
  );

  // 4. Verify old Sheikh is now suspended & locked out of Diwan data
  const oldSheikhDb = testEnv.authenticatedContext(LEGACY_SHEIKH_UID, {
    email: LEGACY_SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(oldSheikhDb.collection("members").doc("member_1").get());
  await assertFails(oldSheikhDb.collection("tribes").doc(TRIBE_ID).get());

  // 5. Verify new Sheikh & preserved active staff retain full authorized access
  await assertSucceeds(newSheikhDb.collection("members").where("staffUids", "array-contains", SHEIKH_UID).get());
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(staffDb.collection("members").doc("member_1").get());
});

test("Bootstrapped Sheikh can repair an existing downgraded profile under own UID while staff cannot", async () => {
  const now = tsPast(4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users_profiles").doc(SHEIKH_UID).set({
      uid: SHEIKH_UID,
      ownerUid: LEGACY_SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: SHEIKH_EMAIL,
      displayName: "khalafkdp",
      role: "ADMIN_STAFF",
      status: "SUSPENDED",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: false,
      canViewReports: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users_profiles").doc(STAFF_UID).set({
      uid: STAFF_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      displayName: "موظف",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    sheikhDb.collection("users_profiles").doc(SHEIKH_UID).update({
      ownerUid: SHEIKH_UID,
      displayName: "khalafkdp",
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      updatedAt: tsPast(500),
    })
  );

  // Staff still cannot upgrade themselves to SHEIKH
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    staffDb.collection("users_profiles").doc(STAFF_UID).update({
      ownerUid: STAFF_UID,
      role: "SHEIKH",
      status: "ACTIVE",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      updatedAt: tsPast(400),
    })
  );
});

test("Only platform owner can invite new Sheikhs and each Sheikh gets an isolated tribe", async () => {
  await seedSheikhAndTribe();
  const now = tsPast(3000);
  const NEW_SHEIKH_UID = "sheikh_uid_2";
  const NEW_SHEIKH_EMAIL = "sheikh.two@example.com";
  const NEW_SHEIKH_INVITE_ID = "sheikh_two_example_com";
  const NEW_TRIBE_ID = "tribe_al_nasser_01";

  const platformOwnerDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();

  // 1. Platform owner sends a SHEIKH invite for a new isolated tribe
  await assertSucceeds(
    platformOwnerDb.collection("invites").doc(NEW_SHEIKH_INVITE_ID).set({
      ownerUid: SHEIKH_UID,
      tribeId: NEW_TRIBE_ID,
      tribeName: "ديوان عشيرة البو ناصر",
      email: NEW_SHEIKH_EMAIL,
      staffName: "الشيخ خالد الناصري",
      role: "SHEIKH",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Random outsider or staff cannot create a SHEIKH invite
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    staffDb.collection("invites").doc("sneaky_sheikh_example_com").set({
      ownerUid: STAFF_UID,
      tribeId: "tribe_sneaky",
      tribeName: "ديوان وهمي",
      email: "sneaky.sheikh@example.com",
      staffName: "متسلل",
      role: "SHEIKH",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Invited new Sheikh claims invite atomically, creating their own isolated tribe & settings
  const newSheikhDb = testEnv.authenticatedContext(NEW_SHEIKH_UID, {
    email: NEW_SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();
  const claimBatch = newSheikhDb.batch();
  claimBatch.set(newSheikhDb.collection("tribes").doc(NEW_TRIBE_ID), {
    name: "ديوان عشيرة البو ناصر",
    description: "الديوان العشائري — ديوان عشيرة البو ناصر",
    ownerUid: NEW_SHEIKH_UID,
    staffUids: [NEW_SHEIKH_UID],
    createdAt: now,
    updatedAt: now,
  });
  claimBatch.set(newSheikhDb.collection("app_settings").doc(NEW_TRIBE_ID), {
    tribeId: NEW_TRIBE_ID,
    ownerUid: NEW_SHEIKH_UID,
    staffUids: [NEW_SHEIKH_UID],
    adultAgeThreshold: 18,
    currencyCode: "IQD",
    privacyPolicyText: "سياسة الخصوصية",
    retentionPolicyDays: 1825,
    createdAt: now,
    updatedAt: now,
  });
  claimBatch.set(newSheikhDb.collection("users_profiles").doc(NEW_SHEIKH_UID), {
    uid: NEW_SHEIKH_UID,
    ownerUid: NEW_SHEIKH_UID,
    tribeId: NEW_TRIBE_ID,
    email: NEW_SHEIKH_EMAIL,
    displayName: "الشيخ خالد الناصري",
    role: "SHEIKH",
    status: "ACTIVE",
    canManageMembers: true,
    canManageCases: true,
    canRecordPayments: true,
    canViewReports: true,
    createdAt: now,
    updatedAt: now,
  });
  claimBatch.update(newSheikhDb.collection("invites").doc(NEW_SHEIKH_INVITE_ID), {
    status: "ACCEPTED",
    acceptedByUid: NEW_SHEIKH_UID,
    updatedAt: tsPast(1000),
  });
  await assertSucceeds(claimBatch.commit());

  // 4. Strict isolation: New Sheikh CANNOT read platform owner's tribe or members
  await assertFails(newSheikhDb.collection("tribes").doc(TRIBE_ID).get());
  await assertFails(newSheikhDb.collection("members").doc("member_1").get());

  // 5. New Sheikh CANNOT invite another SHEIKH (only platform owner can!)
  await assertFails(
    newSheikhDb.collection("invites").doc("third_sheikh_example_com").set({
      ownerUid: NEW_SHEIKH_UID,
      tribeId: "tribe_third",
      tribeName: "عشيرة ثالثة",
      email: "third.sheikh@example.com",
      staffName: "شيخ ثالث",
      role: "SHEIKH",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: true,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: tsPast(900),
      updatedAt: tsPast(900),
    })
  );

  // 6. New Sheikh CAN invite their own ADMIN_STAFF and write inside their own tribe
  await assertSucceeds(
    newSheikhDb.collection("invites").doc("nasir_staff_example_com").set({
      ownerUid: NEW_SHEIKH_UID,
      tribeId: NEW_TRIBE_ID,
      email: "nasir.staff@example.com",
      staffName: "موظف الناصري",
      role: "ADMIN_STAFF",
      status: "PENDING",
      canManageMembers: true,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: tsPast(800),
      updatedAt: tsPast(800),
    })
  );
  await assertSucceeds(
    newSheikhDb.collection("branches").doc("branch_nasir_1").set({
      tribeId: NEW_TRIBE_ID,
      ownerUid: NEW_SHEIKH_UID,
      staffUids: [NEW_SHEIKH_UID],
      name: "فخذ البو ناصر الأول",
      demoData: false,
      archived: false,
      createdAt: tsPast(700),
      updatedAt: tsPast(700),
    })
  );

  // 7. New Sheikh CANNOT list other Sheikhs' profiles, while Platform Owner CAN list & suspend/reactivate
  await assertFails(
    newSheikhDb.collection("users_profiles").where("role", "==", "SHEIKH").get()
  );
  await assertSucceeds(
    platformOwnerDb.collection("users_profiles").where("role", "==", "SHEIKH").get()
  );
  await assertSucceeds(
    platformOwnerDb.collection("users_profiles").doc(NEW_SHEIKH_UID).update({
      status: "SUSPENDED",
      updatedAt: tsPast(500),
    })
  );
  // Once suspended, new Sheikh cannot read their own tribe branch
  await assertFails(newSheikhDb.collection("branches").doc("branch_nasir_1").get());
});

test("Diyah participant classifications (REFUSED, NOT_INCLUDED, EXEMPTED) enforce math and permissions", async () => {
  await seedSheikhAndTribe();
  const now = tsPast(3000);
  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed staff profile with ONLY payment permission (cannot manage cases)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users_profiles").doc(STAFF_UID).set({
      uid: STAFF_UID,
      ownerUid: SHEIKH_UID,
      tribeId: TRIBE_ID,
      email: STAFF_EMAIL,
      displayName: "أمين الصندوق",
      role: "ADMIN_STAFF",
      status: "ACTIVE",
      canManageMembers: false,
      canManageCases: false,
      canRecordPayments: true,
      canViewReports: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("cases").doc("case_diyah_1").set({
      tribeId: TRIBE_ID,
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      referenceNumber: "DY-2026-010",
      title: "دية صلح",
      targetAmount: 1000000,
      totalSharesAmount: 1000000,
      totalCollectedAmount: 250000,
      includedCount: 1,
      status: "OPEN",
      demoData: false,
      createdByUid: SHEIKH_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("case_members").doc("cm_diyah_1").set({
      tribeId: TRIBE_ID,
      caseId: "case_diyah_1",
      memberId: "member_1",
      branchId: "branch_1",
      familyId: "family_1",
      ownerUid: SHEIKH_UID,
      staffUids: [SHEIKH_UID, STAFF_UID],
      memberName: "حيدر جاسم محمد",
      branchName: "فخذ البو سالم",
      familyName: "عائلة الحاج جاسم",
      shareAmount: 1000000,
      paidAmount: 250000,
      remainingAmount: 750000,
      paymentStatus: "PARTIAL",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  // 1. Payment-only staff CANNOT mark a member REFUSED or NOT_INCLUDED
  await assertFails(
    staffDb.collection("case_members").doc("cm_diyah_1").update({
      paymentStatus: "REFUSED",
      refusalReason: "رفض غير مصرح",
      updatedAt: tsPast(500),
    })
  );

  // 2. Sheikh CAN mark member REFUSED while keeping remainingAmount = shareAmount - paidAmount
  await assertSucceeds(
    sheikhDb.collection("case_members").doc("cm_diyah_1").update({
      paymentStatus: "REFUSED",
      refusalReason: "امتنع عن السداد",
      refusalNotes: "تم التواصل هاتفياً",
      updatedAt: tsPast(450),
    })
  );

  // 3. Payment-only staff CAN still record a partial/full payment on a REFUSED member
  await assertSucceeds(
    staffDb.collection("case_members").doc("cm_diyah_1").update({
      paidAmount: 500000,
      remainingAmount: 500000,
      paymentStatus: "PARTIAL",
      updatedAt: tsPast(400),
    })
  );

  // 4. NOT_INCLUDED requires remainingAmount == 0 while preserving prior paidAmount
  await assertFails(
    sheikhDb.collection("case_members").doc("cm_diyah_1").update({
      paymentStatus: "NOT_INCLUDED",
      remainingAmount: 500000, // invalid: NOT_INCLUDED must have remainingAmount == 0
      updatedAt: tsPast(350),
    })
  );
  await assertSucceeds(
    sheikhDb.collection("case_members").doc("cm_diyah_1").update({
      paymentStatus: "NOT_INCLUDED",
      shareAmount: 500000,
      remainingAmount: 0,
      exclusionReason: "تبين عدم شموله",
      excludedByUid: SHEIKH_UID,
      excludedByName: "الشيخ",
      updatedAt: tsPast(300),
    })
  );

  // 5. Sheikh can restore and exempt with exemptionApprovedBy
  await assertSucceeds(
    sheikhDb.collection("case_members").doc("cm_diyah_1").update({
      paymentStatus: "EXEMPTED",
      shareAmount: 1000000,
      remainingAmount: 0,
      exemptionReason: "ظرف قاهر",
      exemptionApprovedBy: "مجلس الشيوخ",
      updatedAt: tsPast(200),
    })
  );
});

test("Centralized app_releases only allows platform owner to publish and enforces HTTPS + SHA-256", async () => {
  await seedSheikhAndTribe();
  const now = tsPast(3000);
  const validSha = "8d69fa025eda47f4ccfc2e0d612d3f364c7889e05833828869515bb6bb1fc4cb";
  const sheikhDb = testEnv.authenticatedContext(SHEIKH_UID, {
    email: SHEIKH_EMAIL,
    email_verified: true,
  }).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  const otherSheikhDb = testEnv.authenticatedContext("other_sheikh_uid", {
    email: "other.sheikh@gmail.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // 1. Unauthenticated read/write is rejected
  await assertFails(unauthDb.collection("app_releases").doc("latest").get());
  await assertFails(
    unauthDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "تحديث جديد",
      mandatory: false,
      publishedByUid: "anon",
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Staff and other Sheikhs CANNOT publish or update releases
  await assertFails(
    staffDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "محاولة غير مخولة",
      mandatory: true,
      publishedByUid: STAFF_UID,
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    otherSheikhDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "محاولة شيخ آخر",
      mandatory: false,
      publishedByUid: "other_sheikh_uid",
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Platform owner rejects insecure HTTP URL or malformed SHA-256
  await assertFails(
    sheikhDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "http://insecure.example.com/app.apk",
      sha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "رابط غير آمن",
      mandatory: false,
      publishedByUid: SHEIKH_UID,
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    sheikhDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: "short_hash",
      fileSizeBytes: 26000000,
      releaseNotes: "تجزئة غير صالحة",
      mandatory: false,
      publishedByUid: SHEIKH_UID,
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Platform owner succeeds publishing latest + history doc
  await assertSucceeds(
    sheikhDb.collection("app_releases").doc("latest").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: validSha,
      expectedSigningSha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "إصلاح أمني وتحسينات في الأداء",
      mandatory: false,
      publishedByUid: SHEIKH_UID,
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sheikhDb.collection("app_releases").doc("v_3").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      minSupportedVersionCode: 2,
      apkUrl: "https://github.com/example/alsheikh/releases/download/v1.2.0/app-debug.apk",
      sha256: validSha,
      expectedSigningSha256: validSha,
      fileSizeBytes: 26000000,
      releaseNotes: "إصلاح أمني وتحسينات في الأداء",
      mandatory: false,
      publishedByUid: SHEIKH_UID,
      publishedByEmail: SHEIKH_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Authenticated clients can read /app_releases/latest, cannot list history or delete
  await assertSucceeds(staffDb.collection("app_releases").doc("latest").get());
  await assertSucceeds(otherSheikhDb.collection("app_releases").doc("latest").get());
  await assertFails(staffDb.collection("app_releases").get());
  await assertFails(staffDb.collection("app_releases").doc("v_3").get());
  await assertFails(sheikhDb.collection("app_releases").doc("latest").delete());

  // 6. Platform owner CAN list history and update latest into mandatory
  await assertSucceeds(sheikhDb.collection("app_releases").get());
  await assertSucceeds(
    sheikhDb.collection("app_releases").doc("latest").update({
      mandatory: true,
      releaseNotes: "تحديث إجباري عاجل",
      updatedAt: tsPast(200),
    })
  );
});


