const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "cust_ali_123";
const PARTNER_UID = "partner_khan_456";
const RIDER_UID = "rider_bilal_789";
const ADMIN_UID = "admin_sophia_001";
const ADMIN_EMAIL = "sophiadec92@gmail.com";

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

test("Unauthenticated user cannot read or write users, restaurants, or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("restaurants").where("active", "==", true).get());
  await assertFails(unauthDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
});

test("User profile: owner can create CUSTOMER profile and update preferences, cannot escalate role", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "ali@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject self-assigned ADMIN role
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Ali",
      email: "ali@example.com",
      phone: "",
      role: "ADMIN",
      walletBalance: 0,
      loyaltyPoints: 150,
      referralCode: "PHRCUST",
      preferredLanguage: "en",
      darkMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid CUSTOMER profile create
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Ali Khan",
      email: "ali@example.com",
      phone: "+92 300 1234567",
      role: "CUSTOMER",
      walletBalance: 0,
      loyaltyPoints: 150,
      referralCode: "PHRCUST",
      preferredLanguage: "en",
      darkMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid preference update
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).update({
      darkMode: true,
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read fails
  const otherDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
});

test("Partner restaurant & menu: partner creates restaurant, manages own menu, cannot approve self", async () => {
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);

  // Partner cannot self-approve
  await assertFails(
    partnerDb.collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Paharpur Tikka",
      description: "Charcoal BBQ",
      category: "BBQ",
      area: "Main Bazaar, Paharpur",
      phone: "+92 300 9998887",
      openingHours: "10:00 AM",
      closingHours: "11:30 PM",
      deliveryFee: 60,
      minOrder: 300,
      prepTimeMinutes: 25,
      rating: 4.7,
      reviewCount: 1,
      commissionRate: 12,
      active: true,
      approved: true,
      featured: false,
      openNow: true,
      imageKey: "bbq",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partner registration (approved: false)
  await assertSucceeds(
    partnerDb.collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Paharpur Tikka",
      description: "Charcoal BBQ",
      category: "BBQ",
      area: "Main Bazaar, Paharpur",
      phone: "+92 300 9998887",
      openingHours: "10:00 AM",
      closingHours: "11:30 PM",
      deliveryFee: 60,
      minOrder: 300,
      prepTimeMinutes: 25,
      rating: 4.7,
      reviewCount: 1,
      commissionRate: 12,
      active: true,
      approved: false,
      featured: false,
      openNow: true,
      imageKey: "bbq",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin approves restaurant
  await assertSucceeds(
    adminDb.collection("restaurants").doc("rest_1").update({
      approved: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partner adds menu item
  await assertSucceeds(
    partnerDb.collection("menu_items").doc("item_1").set({
      restaurantId: "rest_1",
      ownerId: PARTNER_UID,
      restaurantName: "Paharpur Tikka",
      category: "BBQ",
      name: "Chicken Tikka",
      description: "Smoky leg piece",
      price: 380,
      discountPercent: 0,
      available: true,
      bestSeller: true,
      recommended: true,
      imageKey: "bbq",
      variants: ["Regular"],
      addons: ["Mint Raita (+Rs. 50)"],
      rating: 4.8,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer can list active restaurants & available menu items, cannot delete partner dish
  await assertSucceeds(custDb.collection("restaurants").where("active", "==", true).get());
  await assertSucceeds(custDb.collection("menu_items").where("available", "==", true).get());
  await assertFails(custDb.collection("restaurants").get()); // unfiltered rejected
  await assertFails(custDb.collection("menu_items").doc("item_1").delete());
});

test("End-to-end order lifecycle: customer places, partner prepares, rider claims & delivers, terminal state locked", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Paharpur Tikka",
      category: "BBQ",
      area: "Main Bazaar, Paharpur",
      deliveryFee: 60,
      minOrder: 300,
      prepTimeMinutes: 25,
      rating: 4.8,
      reviewCount: 10,
      commissionRate: 12,
      active: true,
      approved: true,
      featured: true,
      openNow: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Rider registers
  await assertSucceeds(
    riderDb.collection("riders").doc(RIDER_UID).set({
      userId: RIDER_UID,
      name: "Bilal Rider",
      phone: "+92 301 5556667",
      vehicleType: "Motorbike",
      vehicleNumber: "DIK-402",
      area: "Main Bazaar, Paharpur",
      online: true,
      approvalStatus: "PENDING",
      completedDeliveries: 0,
      totalEarnings: 0,
      rating: 4.9,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer places order + open delivery request
  await assertSucceeds(
    custDb.collection("orders").doc("ord_1").set({
      orderNumber: "PHR-12345",
      customerId: CUSTOMER_UID,
      customerName: "Ali Khan",
      customerPhone: "+92 300 1234567",
      deliveryAddress: "House 14, Street 3",
      deliveryArea: "Main Bazaar, Paharpur",
      restaurantId: "rest_1",
      restaurantName: "Paharpur Tikka",
      restaurantOwnerId: PARTNER_UID,
      restaurantArea: "Main Bazaar, Paharpur",
      riderId: "",
      riderName: "",
      riderPhone: "",
      items: [{ menuItemId: "item_1", name: "Chicken Tikka", variant: "Regular", addons: [], quantity: 1, unitPrice: 380, instructions: "" }],
      subtotal: 380,
      deliveryFee: 60,
      taxAmount: 19,
      discountAmount: 0,
      totalAmount: 459,
      commissionAmount: 45.6,
      paymentMethod: "COD",
      paymentStatus: "PENDING",
      status: "PLACED",
      deliveryOtp: "4821",
      qrToken: "QR-ORD1-4821",
      prepTimeMinutes: 25,
      etaMinutes: 40,
      riderLat: 32.1045,
      riderLng: 70.9718,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    custDb.collection("delivery_requests").doc("ord_1").set({
      orderId: "ord_1",
      orderNumber: "PHR-12345",
      restaurantId: "rest_1",
      restaurantName: "Paharpur Tikka",
      restaurantOwnerId: PARTNER_UID,
      restaurantArea: "Main Bazaar, Paharpur",
      deliveryArea: "Main Bazaar, Paharpur",
      payoutAmount: 60,
      status: "OPEN",
      riderId: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped queries succeed, unfiltered fail
  await assertSucceeds(custDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(partnerDb.collection("orders").where("restaurantOwnerId", "==", PARTNER_UID).get());
  await assertSucceeds(riderDb.collection("delivery_requests").where("status", "==", "OPEN").get());
  await assertFails(custDb.collection("orders").get());

  // Partner confirms & marks ready
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_1").update({
      status: "READY",
      prepTimeMinutes: 10,
      etaMinutes: 22,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Rider claims delivery request & order
  await assertSucceeds(
    riderDb.collection("delivery_requests").doc("ord_1").update({
      status: "CLAIMED",
      riderId: RIDER_UID,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_1").update({
      riderId: RIDER_UID,
      riderName: "Bilal Rider",
      riderPhone: "+92 301 5556667",
      status: "RIDER_ASSIGNED",
      riderLat: 32.1045,
      riderLng: 70.9718,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Rider completes delivery
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      paymentStatus: "CONFIRMED",
      etaMinutes: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state locking: customer & rider cannot mutate DELIVERED order
  await assertFails(
    custDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      cancelReason: "Late",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Subcollections & Admin flows: addresses, favorites, reviews, coupons, support tickets, audit logs", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "ali@example.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(PARTNER_UID, { email: "khan@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 3000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Paharpur Tikka",
      category: "BBQ",
      area: "Main Bazaar, Paharpur",
      deliveryFee: 60,
      minOrder: 300,
      prepTimeMinutes: 25,
      rating: 4.8,
      reviewCount: 10,
      commissionRate: 12,
      active: true,
      approved: true,
      featured: true,
      openNow: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Addresses: owner create & cross-user isolation
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_1").set({
      userId: CUSTOMER_UID,
      label: "Home",
      street: "Mohallah Saddar Lane 2",
      area: "Main Bazaar, Paharpur",
      landmark: "Near Grid Station",
      latitude: 32.1045,
      longitude: 70.9718,
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());

  // Favorites: owner create
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("favorites").doc("restaurant_rest_1").set({
      userId: CUSTOMER_UID,
      targetType: "RESTAURANT",
      targetId: "rest_1",
      title: "Paharpur Tikka",
      subtitle: "BBQ • Main Bazaar",
      rating: 4.8,
      createdAt: now,
    })
  );

  // Reviews: customer creates review, update blocked
  await assertSucceeds(
    custDb.collection("reviews").doc("rev_1").set({
      userId: CUSTOMER_UID,
      userName: "Ali Khan",
      restaurantId: "rest_1",
      rating: 5,
      comment: "Best seekh kabab in Paharpur!",
      createdAt: now,
    })
  );
  await assertFails(custDb.collection("reviews").doc("rev_1").update({ rating: 1 }));

  // Coupons: only admin creates, authenticated user lists active
  await assertFails(
    custDb.collection("coupons").doc("c1").set({
      code: "FREE100",
      title: "Hack",
      discountType: "PERCENT",
      discountValue: 90,
      minOrderAmount: 0,
      maxDiscount: 5000,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("coupons").doc("c1").set({
      code: "PAHARPUR20",
      title: "20% Off",
      description: "Launch Promo",
      discountType: "PERCENT",
      discountValue: 20,
      minOrderAmount: 400,
      maxDiscount: 250,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(custDb.collection("coupons").where("active", "==", true).get());

  // Support tickets & immutable audit logs
  await assertSucceeds(
    custDb.collection("support_tickets").doc("t_1").set({
      userId: CUSTOMER_UID,
      userName: "Ali Khan",
      subject: "Late rider",
      message: "Please check ETA",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("t_1").update({
      adminReply: "Rider is 2 minutes away.",
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorId: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "RESOLVE_TICKET",
      targetCollection: "support_tickets",
      targetId: "t_1",
      details: "status=RESOLVED",
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
});

