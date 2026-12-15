const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_za_123";
const BOB_UID = "bob_za_456";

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

function validOrderPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    orderNumber: "COOP-4812",
    customerName: "Thabo Mokoena",
    phone: "0821234567",
    email: "thabo@example.co.za",
    fulfillmentType: "DELIVERY",
    deliveryAddress: "42 Jan Smuts Ave",
    suburb: "Rosebank",
    deliveryInstructions: "Ring the intercom at gate 2",
    paymentMethod: "CARD_ON_DELIVERY",
    orderNotes: "Extra serviettes please",
    items: [
      {
        productId: "meal_peri_quarter",
        productName: "Flame-Grilled Quarter Chicken",
        sizeName: "Regular",
        extrasSummary: "Extra Peri-Peri Sauce",
        quantity: 2,
        unitPriceCents: 11100,
        lineTotalCents: 22200,
        specialInstructions: "Medium spice",
      },
    ],
    subtotalCents: 22200,
    deliveryFeeCents: 3500,
    totalCents: 25700,
    status: "RECEIVED",
    estimatedMinutes: 35,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write profiles, orders, or categories", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set(validOrderPayload())
  );
});

test("Authenticated owner can create and partially update profile, cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Thabo Mokoena",
      phone: "0821234567",
      email: "thabo@example.co.za",
      defaultSuburb: "Rosebank",
      defaultAddress: "42 Jan Smuts Ave",
      dietaryNote: "Mild peri-peri",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultSuburb: "Sandton",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Order pricing integrity and fulfillment rules enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid delivery order (< R350 -> R35 fee)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").set(validOrderPayload())
  );

  // Valid collection order -> R0 fee
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_2")
      .set(
        validOrderPayload({
          fulfillmentType: "COLLECTION",
          deliveryAddress: "",
          suburb: "",
          deliveryFeeCents: 0,
          totalCents: 22200,
        })
      )
  );

  // Tampered totalCents must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_tampered_total")
      .set(validOrderPayload({ totalCents: 100 }))
  );

  // Delivery with waived fee below R350 threshold must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_tampered_fee")
      .set(validOrderPayload({ deliveryFeeCents: 0, totalCents: 22200 }))
  );

  // Initial status other than RECEIVED must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_bad_status")
      .set(validOrderPayload({ status: "COMPLETED" }))
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_future_ts")
      .set(validOrderPayload({ createdAt: new Date(Date.now() + 60000) }))
  );
});

test("Order live tracking transitions and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_track_1");

  await assertSucceeds(orderRef.set(validOrderPayload()));

  // Cross-user read & list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_track_1").get());

  // Cannot skip directly from RECEIVED to COMPLETED
  await assertFails(
    orderRef.update({
      status: "COMPLETED",
      estimatedMinutes: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid sequential transitions
  await assertSucceeds(
    orderRef.update({ status: "PREPARING", estimatedMinutes: 25, updatedAt: new Date(Date.now() - 500) })
  );
  await assertSucceeds(
    orderRef.update({ status: "QUALITY_CHECK", estimatedMinutes: 15, updatedAt: new Date(Date.now() - 400) })
  );
  await assertSucceeds(
    orderRef.update({ status: "OUT_FOR_DELIVERY", estimatedMinutes: 10, updatedAt: new Date(Date.now() - 300) })
  );
  await assertSucceeds(
    orderRef.update({ status: "COMPLETED", estimatedMinutes: 0, updatedAt: new Date(Date.now() - 200) })
  );

  // Terminal state lock: cannot modify COMPLETED order
  await assertFails(
    orderRef.update({ status: "CANCELLED", estimatedMinutes: 0, updatedAt: new Date(Date.now() - 100) })
  );

  // Cannot delete order
  await assertFails(orderRef.delete());
});

test("Editable categories CRUD scoped to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_wings").set({
      name: "Wings",
      subtitle: "Sticky glazed & crispy",
      sortOrder: 3,
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_wings").update({
      name: "Peri Wings",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_wings").delete()
  );
});
