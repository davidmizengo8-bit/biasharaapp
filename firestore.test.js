const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_123";
const BOB_UID = "bob_seller_456";
const CHARLIE_UID = "charlie_other_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureTime = () => new Date(Date.now() + 60000);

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

async function seedBusiness(id = "biz_bob_1", ownerId = BOB_UID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("businesses").doc(id).set({
      ownerId,
      name: "Bob Kariakoo Hardware",
      category: "construction",
      description: "Quality building supplies across Dar es Salaam.",
      region: "Dar es Salaam",
      district: "Ilala",
      businessPhone: "+255712000111",
      offersDelivery: true,
      offersServices: false,
      status: "active",
      listingCount: 0,
      createdAt: pastTime(10000),
      updatedAt: pastTime(10000),
    });
  });
}

test("Unauthenticated guests can browse active catalog but cannot read private data or write", async () => {
  await seedBusiness();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("businesses").where("status", "==", "active").get());
  await assertSucceeds(unauthDb.collection("listings").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("businesses").get());
  await assertFails(unauthDb.collection("listings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("orders").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      region: "Arusha",
      district: "Arusha City",
      accountType: "customer",
      preferredLanguage: "sw",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    unauthDb.collection("businesses").doc("biz_unauth").set({
      ownerId: ALICE_UID,
      name: "Unauth Shop",
      category: "retail",
      description: "Must fail without auth.",
      region: "Arusha",
      district: "Arusha City",
      offersDelivery: false,
      offersServices: false,
      status: "active",
      listingCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile PII is strictly owner-only and rejects list scraping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Juma",
      email: "amina@example.com",
      phone: "+255754123456",
      region: "Dar es Salaam",
      district: "Kinondoni",
      accountType: "customer",
      preferredLanguage: "sw",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Switch language succeeds (partial update preserving createdAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user read & list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "sw",
      updatedAt: futureTime(),
    })
  );
});

test("Businesses and Listings enforce owner integrity and active discovery queries", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    bobDb.collection("businesses").doc("biz_1").set({
      ownerId: BOB_UID,
      name: "Kilimanjaro Tech Hub",
      category: "electronics",
      description: "Authorized electronics repair and accessories.",
      region: "Kilimanjaro",
      district: "Moshi Municipal",
      offersDelivery: true,
      offersServices: true,
      status: "active",
      listingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Active discovery query matches allow list rule; unfiltered query rejected
  await assertSucceeds(aliceDb.collection("businesses").where("status", "==", "active").get());
  await assertFails(aliceDb.collection("businesses").get());

  // Listing created by actual business owner succeeds; impersonator fails
  await assertSucceeds(
    bobDb.collection("listings").doc("lst_1").set({
      ownerId: BOB_UID,
      businessId: "biz_1",
      businessName: "Kilimanjaro Tech Hub",
      title: "Phone Screen Repair",
      description: "Same-day screen replacement service.",
      listingType: "service",
      category: "electronics",
      priceTzs: 45000,
      unit: "job",
      region: "Kilimanjaro",
      district: "Moshi Municipal",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("listings").doc("lst_fake").set({
      ownerId: ALICE_UID,
      businessId: "biz_1",
      businessName: "Kilimanjaro Tech Hub",
      title: "Hijacked Listing",
      description: "Should be denied by business owner check.",
      listingType: "product",
      category: "electronics",
      priceTzs: 1000,
      region: "Kilimanjaro",
      district: "Moshi Municipal",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extra @DocumentId 'id' key rejected
  await assertFails(
    bobDb.collection("listings").doc("lst_id_bad").set({
      id: "lst_id_bad",
      ownerId: BOB_UID,
      businessId: "biz_1",
      businessName: "Kilimanjaro Tech Hub",
      title: "Bad ID Field",
      description: "Should be rejected by hasOnly.",
      listingType: "product",
      category: "electronics",
      priceTzs: 1000,
      region: "Kilimanjaro",
      district: "Moshi Municipal",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("listings").where("status", "==", "active").get());
  await assertSucceeds(bobDb.collection("listings").where("ownerId", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("listings").get());
});

test("Orders enforce participant isolation, payment reference workflow, and terminal lock", async () => {
  await seedBusiness("biz_bob_1", BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      orderNumber: "SKL-1001",
      orderKind: "order",
      customerId: ALICE_UID,
      customerName: "Amina",
      sellerId: BOB_UID,
      businessId: "biz_bob_1",
      businessName: "Bob Kariakoo Hardware",
      itemTitle: "Cement Bags",
      quantity: 5,
      unitPriceTzs: 18000,
      totalTzs: 90000,
      region: "Dar es Salaam",
      district: "Ilala",
      paymentMethod: "mpesa",
      paymentStatus: "pending",
      status: "pending",
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Outsider cannot read or list
  await assertFails(charlieDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(
    aliceDb.collection("orders").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Customer submits M-Pesa payment reference
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      paymentReference: "RJK98AB123",
      paymentStatus: "submitted",
      updatedAt: pastTime(2000),
    })
  );

  // Customer cannot self-confirm payment
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      paymentStatus: "confirmed",
      updatedAt: pastTime(1500),
    })
  );

  // Seller confirms payment and completes order
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").update({
      paymentStatus: "confirmed",
      updatedAt: pastTime(1200),
    })
  );
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").update({
      status: "completed",
      updatedAt: pastTime(1000),
    })
  );

  // Terminal state lock rejects further updates
  await assertFails(
    bobDb.collection("orders").doc("ord_1").update({
      status: "cancelled",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(bobDb.collection("orders").doc("ord_1").delete());
});

test("Conversations and messages isolate participants strictly", async () => {
  await seedBusiness("biz_bob_1", BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      customerId: ALICE_UID,
      customerName: "Amina",
      sellerId: BOB_UID,
      businessId: "biz_bob_1",
      businessName: "Bob Kariakoo Hardware",
      subject: "Delivery to Mikocheni",
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Amina",
      body: "Habari, mnaweza kuleta Mikocheni leo?",
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages")
      .where("participantIds", "array-contains", BOB_UID).get()
  );

  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
});
