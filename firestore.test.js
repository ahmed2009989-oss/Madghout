const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOrderPayload(uid, createdDate) {
  return {
    userId: uid,
    orderNumber: "MA-1042",
    invoiceNumber: "INV-2026-1042",
    branchId: "laban",
    branchName: "فرع ظهرة لبن",
    customerName: "أحمد السعيد",
    customerPhone: "0551234567",
    addressText: "حي ظهرة لبن، شارع الشفا، فيلا 14",
    customerLat: 24.6425,
    customerLng: 46.5482,
    paymentMethod: "MADA",
    notes: "بدون شطة، دقوس إضافي",
    items: [
      {
        itemId: "madghout_chicken",
        name: "مضغوط 1000 دجاج",
        variant: "نصف حبة - أرز مزة",
        unitPrice: 30,
        qty: 2,
      },
    ],
    subtotal: 60,
    deliveryFee: 12,
    vatAmount: 10.8,
    total: 82.8,
    status: "NEW",
    sentVia: "SERVER",
    driverProgress: 0.0,
    driverLat: 24.6345,
    driverLng: 46.5401,
    etaMinutes: 28,
    createdAt: createdDate,
    updatedAt: createdDate,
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

test("Unauthenticated user cannot read or write users or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set(validOrderPayload(ALICE_UID, new Date(Date.now() - 1000)))
  );
});

test("User profile create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "أحمد السعيد",
      phone: "0551234567",
      addressText: "الرياض - ظهرة لبن",
      preferredBranchId: "laban",
      lat: 24.6425,
      lng: 46.5482,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      addressText: "الرياض - قرطبة",
      preferredBranchId: "qurtubah",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hack", updatedAt: new Date(Date.now() - 500) }));
});

test("Order full lifecycle: create, kitchen progress, courier tracking, delivery, rating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("orders").doc("ord_1042").set(validOrderPayload(ALICE_UID, ts)));

  // Reject ghost field / @DocumentId 'id' inside body
  await assertFails(
    aliceDb.collection("orders").doc("ord_1043").set({
      ...validOrderPayload(ALICE_UID, ts),
      id: "ord_1043",
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("orders").doc("ord_1044").set(validOrderPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Kitchen moves to PREPARING & assigns courier
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1042").update({
      status: "PREPARING",
      driverName: "فهد العتيبي",
      driverPhone: "0509876543",
      etaMinutes: 22,
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Courier moves OUT_FOR_DELIVERY with live progress
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1042").update({
      status: "OUT_FOR_DELIVERY",
      driverProgress: 0.65,
      driverLat: 24.6398,
      driverLng: 46.5450,
      etaMinutes: 8,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Delivered
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1042").update({
      status: "DELIVERED",
      driverProgress: 1.0,
      driverLat: 24.6425,
      driverLng: 46.5482,
      etaMinutes: 0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Terminal state lock: cannot revert DELIVERED to NEW
  await assertFails(
    aliceDb.collection("orders").doc("ord_1042").update({
      status: "NEW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Allowed post-delivery rating
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1042").update({
      ratingStars: 5,
      ratingComment: "الأكل حار ووصل بسرعة!",
      ratingTags: ["سرعة التوصيل", "الأكل ساخن"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate rating twice
  await assertFails(
    aliceDb.collection("orders").doc("ord_1042").update({
      ratingStars: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation and query alignment on orders", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("bob_ord").set(validOrderPayload(BOB_UID, new Date(Date.now() - 10000)));
    await ctx.firestore().collection("orders").doc("alice_ord").set(validOrderPayload(ALICE_UID, new Date(Date.now() - 9000)));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("orders").doc("bob_ord").get());
  await assertFails(aliceDb.collection("orders").get()); // unfiltered list denied
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
});
