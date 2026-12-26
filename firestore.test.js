const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "kgn_owner_uid";
const ADMIN_EMAIL = "kgnwatchco100@gmail.com";
const ALICE_UID = "customer_alice";
const BOB_UID = "customer_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProduct(overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    name: "Titan Edge Ceramic",
    brand: "Titan",
    modelCode: "TT-EDGE-01",
    category: "Wristwatches",
    description: "Ultra slim sapphire watch",
    price: 9499,
    originalPrice: 10999,
    rating: 4.8,
    reviewCount: 12,
    stockCount: 5,
    warrantyMonths: 24,
    installationEligible: true,
    installationFee: 149,
    imageKey: "wrist",
    specsPacked: "Case:40mm|Glass:Sapphire",
    catalogPublic: true,
    updatedByUid: ADMIN_UID,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validOrder(ownerUid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: ownerUid,
    orderNumber: "PS-12345",
    customerName: "Alice Sharma",
    customerPhone: "9820011223",
    deliveryAddress: "Near Chembur Station",
    deliveryCity: "Chembur, Mumbai",
    deliveryPincode: "400071",
    paymentMethod: "UPI QR Pay",
    subtotal: 9499,
    installationTotal: 149,
    deliveryFee: 0,
    totalAmount: 9648,
    status: "Placed",
    itemCount: 1,
    customerNote: "Call before delivery",
    itemsSummary: "1x Titan Edge Ceramic",
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Unauthenticated users cannot read catalog or write orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("catalogPublic", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").doc("PS-1").set(validOrder(ALICE_UID)));
});

test("Verified owner can create, update with compressed photoBase64, and delete products", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("products").doc("watch_01").set(validProduct()));
  await assertSucceeds(
    adminDb.collection("products").doc("watch_01").update({
      price: 8999,
      photoBase64: "AAAA",
      updatedAt: new Date(Date.now() - 1000),
      updatedByUid: ADMIN_UID,
    })
  );
  // Reject future timestamp
  await assertFails(
    adminDb.collection("products").doc("watch_01").update({
      price: 8500,
      updatedAt: new Date(Date.now() + 60000),
      updatedByUid: ADMIN_UID,
    })
  );
  // Reject ghost field
  await assertFails(
    adminDb.collection("products").doc("watch_02").set(validProduct({ ghost: true }))
  );
  // Reject oversized photoBase64
  await assertFails(
    adminDb.collection("products").doc("watch_03").set(validProduct({ photoBase64: "x".repeat(270000) }))
  );
  await assertSucceeds(adminDb.collection("products").doc("watch_01").delete());
});

test("Spoofed unverified email and normal customers cannot edit catalog", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("products").doc("watch_01").set(validProduct({ updatedByUid: "spoof_uid" })));

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(aliceDb.collection("products").doc("watch_01").set(validProduct({ updatedByUid: ALICE_UID })));
});

test("Customers can query live catalog with catalogPublic filter and cannot read unfiltered", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("products").doc("watch_01").set(validProduct());
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("products").where("catalogPublic", "==", true).get());
  await assertFails(aliceDb.collection("products").get());
});

test("Orders enforce strict per-user isolation and cancellation rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("PS-12345").set(validOrder(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("PS-12345").update({
      status: "Cancelled",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("PS-12345").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
});
