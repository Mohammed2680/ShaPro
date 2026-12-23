const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_1";
const BOB_UID = "bob_shop_2";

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

function sampleShopProfile(uid, ts) {
  return {
    userId: uid,
    shopName: "مؤسسة الشمس الذكية",
    phone: "0551234567",
    city: "الرياض",
    currency: "ر.س",
    peakSunHours: 5.5,
    defaultTerms: "يشمل التركيب والتمديدات الأساسية.",
    defaultWarrantyMonths: 24,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleQuote(uid, ts) {
  return {
    userId: uid,
    quoteNumber: "SP-2026-001",
    customerName: "أحمد محمد",
    customerPhone: "0509876543",
    packageTier: "BALANCED",
    batteryType: "LITHIUM",
    peakLoadWatts: 3200,
    dailyEnergyWh: 12400,
    inverterKw: 5.0,
    batteryKwh: 10.24,
    panelWattsEach: 550,
    panelCount: 6,
    totalPrice: 18500,
    currency: "ر.س",
    warrantyMonths: 60,
    status: "DRAFT",
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleInstallation(uid, ts) {
  return {
    userId: uid,
    customerName: "خالد العتيبي",
    customerPhone: "0555551122",
    city: "جدة",
    systemSummary: "انفرتر 5kW + بطارية ليثيوم 10kWh + 6 ألواح",
    packageTier: "BALANCED",
    batteryType: "LITHIUM",
    inverterSerial: "INV-5K-9910",
    batterySerial: "BAT-LFP-4421",
    panelsSerial: "PNL-550-001..006",
    panelCount: 6,
    inverterKw: 5.0,
    batteryKwh: 10.24,
    installedAtMillis: Date.now() - 86400000 * 30,
    warrantyMonths: 24,
    batteryWarrantyMonths: 60,
    nextMaintenanceMillis: Date.now() + 86400000 * 150,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any shop data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(sampleShopProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("installations").get());
});

test("Owner can create, read, and partially update ShopProfile; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleShopProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      shopName: "شمسي برو للطاقة",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ shopName: "Hack", updatedAt: new Date(Date.now() - 500) }));

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...sampleShopProfile(ALICE_UID, ts),
      isAdmin: true,
    })
  );
});

test("Owner can CRUD quotes; rejects @DocumentId id key, future timestamps, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_1").set(sampleQuote(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_1").update({
      status: "SENT",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_2").set({
      id: "quote_2",
      ...sampleQuote(ALICE_UID, ts),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_3").set({
      ...sampleQuote(ALICE_UID, new Date(Date.now() + 60000)),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_1").delete());
});

test("Installations and ServiceLogs enforce parent existence and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Orphan serviceLog fails before parent installation exists
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("serviceLogs").doc("log_orphan").set({
      userId: ALICE_UID,
      installationId: "inst_1",
      customerName: "خالد العتيبي",
      logType: "MAINTENANCE",
      title: "تنظيف الألواح",
      visitDateMillis: Date.now(),
      status: "SCHEDULED",
      cost: 150,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create installation then serviceLog
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("installations").doc("inst_1").set(sampleInstallation(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("serviceLogs").doc("log_1").set({
      userId: ALICE_UID,
      installationId: "inst_1",
      customerName: "خالد العتيبي",
      logType: "MAINTENANCE",
      title: "فحص بطارية الليثيوم وتنظيف الألواح",
      details: "تم فحص الجهد وكل شيء سليم",
      visitDateMillis: Date.now() + 86400000 * 10,
      status: "SCHEDULED",
      cost: 200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Complete visit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("serviceLogs").doc("log_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("installations").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("serviceLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("installations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("serviceLogs").get());

  // Changing installationId on update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("serviceLogs").doc("log_1").update({
      installationId: "inst_other",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Inventory enforces ownership, non-negative stock, allowed categories, and no extra id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").set({
      userId: ALICE_UID,
      name: "بطارية ليثيوم 5.12kWh",
      category: "BATTERY_LITHIUM",
      brand: "Growatt",
      specSummary: "48V 100Ah LiFePO4",
      sku: "BAT-LFP-5K",
      unitPrice: 5400,
      costPrice: 4300,
      stockQty: 8,
      lowStockThreshold: 2,
      warrantyMonths: 60,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").get());

  // Stock update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").update({
      stockQty: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative stock rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").update({
      stockQty: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_bad").set({
      userId: ALICE_UID,
      name: "صنف خاطئ",
      category: "UNKNOWN",
      unitPrice: 100,
      costPrice: 50,
      stockQty: 5,
      lowStockThreshold: 1,
      warrantyMonths: 12,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extra @DocumentId id key rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_id").set({
      id: "inv_id",
      userId: ALICE_UID,
      name: "لوح 550W",
      category: "PANEL",
      unitPrice: 470,
      costPrice: 360,
      stockQty: 20,
      lowStockThreshold: 5,
      warrantyMonths: 120,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("inventory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").delete());
});

