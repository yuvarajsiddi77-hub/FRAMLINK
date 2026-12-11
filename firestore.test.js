const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FARMER_UID = "farmer_123";
const BUYER_UID = "buyer_456";
const ADMIN_UID = "admin_789";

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

test("Unauthenticated users cannot read or write any marketplace collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("crop_listings").where("visibility", "==", "marketplace").get());
  await assertFails(unauthDb.collection("users").doc(FARMER_UID).get());
  await assertFails(unauthDb.collection("enquiries").where("buyerId", "==", BUYER_UID).get());
});

test("Users PII isolation & anti-privilege-escalation", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID, { email: "farmer@example.com", email_verified: true }).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, { email: "buyer@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Farmer cannot self-verify on creation
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Ramesh Naidu",
      role: "farmer",
      email: "farmer@example.com",
      phone: "+919876543210",
      district: "Guntur",
      town: "Tenali",
      farmOrCompanyName: "Green Valley Farm",
      verified: true,
      suspended: false,
      verificationRequested: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid creation succeeds
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Ramesh Naidu",
      role: "farmer",
      email: "farmer@example.com",
      phone: "+919876543210",
      district: "Guntur",
      town: "Tenali",
      farmOrCompanyName: "Green Valley Farm",
      verified: false,
      suspended: false,
      verificationRequested: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Buyer cannot read Farmer's private PII doc
  await assertFails(buyerDb.collection("users").doc(FARMER_UID).get());

  // Farmer cannot self-verify on update
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can verify Farmer
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "yuvarajsiddi77@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(FARMER_UID).update({
      verified: true,
      verificationRequested: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified admin email fails
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: "yuvarajsiddi77@gmail.com", email_verified: false }).firestore();
  await assertFails(
    spoofAdminDb.collection("users").doc(FARMER_UID).update({
      suspended: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Crop listings ownership, query alignment, and status updates", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validListing = {
    farmerId: FARMER_UID,
    farmerName: "Ramesh Naidu",
    farmerVerified: false,
    cropName: "Sona Masoori Paddy",
    variety: "BPT 5204",
    category: "Grains",
    quantity: 50,
    quantityUnit: "quintals",
    pricePerUnit: 2450,
    priceUnit: "quintal",
    qualityGrade: "Grade A (Premium)",
    harvestDate: "2026-12-01",
    availableFrom: "2026-12-05",
    district: "Guntur",
    town: "Tenali",
    description: "Clean sun-dried paddy ready for direct mill pickup.",
    transportAvailable: true,
    status: "Available",
    visibility: "marketplace",
    imageTokens: ["asset:paddy"],
    sampleData: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(farmerDb.collection("crop_listings").doc("listing_1").set(validListing));

  // Aligned marketplace query succeeds
  await assertSucceeds(buyerDb.collection("crop_listings").where("visibility", "==", "marketplace").get());

  // Unfiltered list query fails
  await assertFails(buyerDb.collection("crop_listings").get());

  // Buyer cannot edit farmer's listing
  await assertFails(
    buyerDb.collection("crop_listings").doc("listing_1").update({
      pricePerUnit: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Farmer can mark listing Reserved
  await assertSucceeds(
    farmerDb.collection("crop_listings").doc("listing_1").update({
      status: "Reserved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Enquiries protect farmer phone until farmer approves and lock terminal states", async () => {
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("crop_listings").doc("listing_1").set({
      farmerId: FARMER_UID,
      farmerName: "Ramesh Naidu",
      farmerVerified: true,
      cropName: "Sona Masoori Paddy",
      variety: "BPT 5204",
      category: "Grains",
      quantity: 50,
      quantityUnit: "quintals",
      pricePerUnit: 2450,
      priceUnit: "quintal",
      qualityGrade: "Grade A (Premium)",
      harvestDate: "2026-12-01",
      availableFrom: "2026-12-05",
      district: "Guntur",
      town: "Tenali",
      description: "Clean sun-dried paddy.",
      transportAvailable: true,
      status: "Available",
      visibility: "marketplace",
      imageTokens: ["asset:paddy"],
      sampleData: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const thirdPartyDb = testEnv.authenticatedContext("other_999").firestore();

  // Buyer cannot pre-populate farmerContactPhone
  await assertFails(
    buyerDb.collection("enquiries").doc("enq_1").set({
      listingId: "listing_1",
      cropName: "Sona Masoori Paddy",
      farmerId: FARMER_UID,
      farmerName: "Ramesh Naidu",
      buyerId: BUYER_UID,
      buyerName: "Srinivas Traders",
      requestedQuantity: 20,
      quantityUnit: "quintals",
      offeredPrice: 2400,
      priceUnit: "quintal",
      message: "Interested in 20 quintals.",
      status: "pending",
      farmerContactPhone: "+919999999999",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid buyer enquiry succeeds
  await assertSucceeds(
    buyerDb.collection("enquiries").doc("enq_1").set({
      listingId: "listing_1",
      cropName: "Sona Masoori Paddy",
      farmerId: FARMER_UID,
      farmerName: "Ramesh Naidu",
      buyerId: BUYER_UID,
      buyerName: "Srinivas Traders",
      requestedQuantity: 20,
      quantityUnit: "quintals",
      offeredPrice: 2400,
      priceUnit: "quintal",
      message: "Interested in 20 quintals.",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Third party cannot read enquiry
  await assertFails(thirdPartyDb.collection("enquiries").doc("enq_1").get());

  // Farmer approves and shares phone
  await assertSucceeds(
    farmerDb.collection("enquiries").doc("enq_1").update({
      status: "accepted",
      farmerContactPhone: "+919876543210",
      farmerReply: "Call me tomorrow morning.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: farmer cannot flip accepted back to rejected
  await assertFails(
    farmerDb.collection("enquiries").doc("enq_1").update({
      status: "rejected",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Saved listings, notifications, buyer requirements, reports, and market prices", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "yuvarajsiddi77@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Saved listings subcollection scoped to buyer
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("saved_listings").doc("listing_1").set({
      userId: BUYER_UID,
      listingId: "listing_1",
      cropName: "Sona Masoori Paddy",
      district: "Guntur",
      pricePerUnit: 2450,
      priceUnit: "quintal",
      createdAt: now,
    })
  );
  await assertSucceeds(buyerDb.collection("users").doc(BUYER_UID).collection("saved_listings").get());
  await assertFails(farmerDb.collection("users").doc(BUYER_UID).collection("saved_listings").get());

  // Buyer requirement
  await assertSucceeds(
    buyerDb.collection("buyer_requirements").doc("req_1").set({
      buyerId: BUYER_UID,
      buyerName: "Srinivas Traders",
      cropName: "Red Chilli",
      category: "Spices",
      requiredQuantity: 15,
      quantityUnit: "quintals",
      maxPricePerUnit: 16500,
      priceUnit: "quintal",
      preferredGrade: "Grade A (Premium)",
      district: "Guntur",
      town: "Guntur",
      notes: "Need Teja variety with low moisture.",
      status: "Open",
      visibility: "marketplace",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(farmerDb.collection("buyer_requirements").where("visibility", "==", "marketplace").get());

  // Notifications subcollection
  await assertSucceeds(
    farmerDb.collection("users").doc(BUYER_UID).collection("notifications").doc("notif_1").set({
      userId: BUYER_UID,
      senderId: FARMER_UID,
      title: "Enquiry Accepted",
      body: "Ramesh Naidu shared contact details.",
      type: "enquiry",
      relatedId: "enq_1",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Market prices writable only by admin
  await assertFails(
    buyerDb.collection("market_prices").doc("mp_1").set({
      cropName: "Paddy",
      variety: "Sona Masoori",
      mandi: "Guntur Yard",
      district: "Guntur",
      minPricePerQuintal: 2200,
      maxPricePerQuintal: 2600,
      modalPricePerQuintal: 2420,
      source: "Reference Sample (Agmarknet-style)",
      recordedDate: "2026-12-10",
      scope: "reference",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("market_prices").doc("mp_1").set({
      cropName: "Paddy",
      variety: "Sona Masoori",
      mandi: "Guntur Yard",
      district: "Guntur",
      minPricePerQuintal: 2200,
      maxPricePerQuintal: 2600,
      modalPricePerQuintal: 2420,
      source: "Reference Sample (Agmarknet-style)",
      recordedDate: "2026-12-10",
      scope: "reference",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(buyerDb.collection("market_prices").where("scope", "==", "reference").get());
});

test("User state/preferredLanguage, price_alerts privacy, price_predictions, and price_sync_logs", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID, { email: "farmer@example.com", email_verified: true }).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, { email: "buyer@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "yuvarajsiddi77@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // User profile with state and preferredLanguage succeeds
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Ramesh Naidu",
      role: "farmer",
      email: "farmer@example.com",
      phone: "+919876543210",
      state: "Andhra Pradesh",
      district: "Guntur",
      town: "Tenali",
      preferredLanguage: "te",
      farmOrCompanyName: "Green Valley Farm",
      verified: false,
      suspended: false,
      verificationRequested: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can create/read private price_alerts; other user cannot
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).collection("price_alerts").doc("alert_1").set({
      userId: FARMER_UID,
      commodityName: "Tomato",
      state: "Andhra Pradesh",
      district: "Guntur",
      targetPrice: 2800,
      priceUnit: "quintal",
      alertCondition: "ABOVE_TARGET",
      notificationEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(farmerDb.collection("users").doc(FARMER_UID).collection("price_alerts").get());
  await assertFails(buyerDb.collection("users").doc(FARMER_UID).collection("price_alerts").get());

  // Validated forecast creation succeeds for active signed-in user
  await assertSucceeds(
    farmerDb.collection("price_predictions").doc("pred_1").set({
      commodityName: "Tomato",
      location: "Guntur, Andhra Pradesh",
      state: "Andhra Pradesh",
      district: "Guntur",
      targetDate: "2026-12-20",
      predictedMinimum: 2150,
      predictedMaximum: 2780,
      predictedModal: 2460,
      priceUnit: "quintal",
      confidenceLevel: "Medium",
      modelVersion: "AgriBridge-EWMA-OLS-v1.0",
      factorsSummary: "Recent 14-day rising arrival demand.",
      dataPointsUsed: 8,
      scope: "forecast",
      generatedAt: now,
    })
  );
  await assertSucceeds(buyerDb.collection("price_predictions").where("scope", "==", "forecast").get());

  // Price sync logs writable only by admin, readable by signed-in users
  await assertFails(
    buyerDb.collection("price_sync_logs").doc("log_1").set({
      sourceName: "data.gov.in / AGMARKNET",
      syncStatus: "SUCCESS",
      recordsRetrieved: 42,
      duplicatesSkipped: 3,
      lastSyncTime: now,
      errorMessage: "",
      scope: "sync_log",
    })
  );
  await assertSucceeds(
    adminDb.collection("price_sync_logs").doc("log_1").set({
      sourceName: "data.gov.in / AGMARKNET",
      syncStatus: "SUCCESS",
      recordsRetrieved: 42,
      duplicatesSkipped: 3,
      lastSyncTime: now,
      errorMessage: "",
      scope: "sync_log",
    })
  );
  await assertSucceeds(farmerDb.collection("price_sync_logs").where("scope", "==", "sync_log").get());
});

