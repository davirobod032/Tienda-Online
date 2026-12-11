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

test("Unauthenticated user: cannot read or write merchant collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sales").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      userId: ALICE_UID,
      name: "Test",
      category: "Moda",
      description: "Desc",
      price: 35000,
      cost: 14000,
      emoji: "🕶️",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid product create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      userId: ALICE_UID,
      name: "Anillos de promesa",
      category: "Joyería",
      description: "Set de 2 anillos",
      price: 35000,
      cost: 14000,
      emoji: "💍",
      stock: 20,
      drawableKey: "jewelry",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").update({
      price: 39000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("p2").set({
      id: "p2",
      userId: ALICE_UID,
      name: "Bad",
      category: "Moda",
      description: "",
      price: 1000,
      cost: 500,
      emoji: "📦",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").update({ price: 1 }));
});

test("Authenticated owner: sales, expenses, discounts, and storeConfig validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sales").doc("s1").set({
      userId: ALICE_UID,
      date: "2026-12-10",
      productName: "Reloj esqueleto",
      qty: 1,
      total: 89000,
      cost: 38000,
      customer: "Camila",
      tracking: "TS-9X2A1",
      status: "pendiente",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid status fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sales").doc("s1").update({
      status: "invalido",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid status update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sales").doc("s1").update({
      status: "enviado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("e1").set({
      userId: ALICE_UID,
      date: "2026-12-10",
      concept: "Pauta Meta Ads",
      category: "Publicidad",
      amount: 25000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d1").set({
      userId: ALICE_UID,
      code: "BIENVENIDA10",
      discountType: "percent",
      value: 10,
      minAmount: 0,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeConfig").doc("main").set({
      userId: ALICE_UID,
      name: "Tendencia Shop",
      whatsapp: "573000000000",
      promo: "Pide por WhatsApp",
      envios: "Envíos a todo el país",
      pagos: "Contraentrega y transferencia",
      cambios: "Garantía 30 días",
      freeShipOver: 80000,
      shipFlat: 6000,
      lowStock: 5,
      instagram: "tendenciashop",
      tiktok: "tendenciashop",
      adminPin: "2398",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Product reviews: owner CRUD, rating bounds, ghost-field and cross-user rejection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reviews").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_1").set({
      userId: ALICE_UID,
      productId: "p1",
      authorName: "Valentina R.",
      rating: 5,
      comment: "Excelente acabado metálico, llegaron súper rápido.",
      date: "2026-12-10",
      verifiedPurchase: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_1").update({
      rating: 4,
      comment: "Muy buena calidad y empaque.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-bounds rating (6 or 0)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_bad_rating").set({
      userId: ALICE_UID,
      productId: "p1",
      authorName: "Test",
      rating: 6,
      comment: "Rating fuera de rango",
      date: "2026-12-10",
      verifiedPurchase: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_bad_id").set({
      id: "r_bad_id",
      userId: ALICE_UID,
      productId: "p1",
      authorName: "Test",
      rating: 5,
      comment: "Incluye campo id prohibido",
      date: "2026-12-10",
      verifiedPurchase: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reviews").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_1").delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("r_1").delete()
  );
});

test("Cart items: owner CRUD, quantity bounds, immutable productId, and cross-user isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cart").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p1").set({
      userId: ALICE_UID,
      productId: "p1",
      quantity: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p1").update({
      quantity: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject quantity < 1 or > 999
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p1").update({
      quantity: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p2").set({
      userId: ALICE_UID,
      productId: "p2",
      quantity: 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mismatched productId or ghost id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p2").set({
      userId: ALICE_UID,
      productId: "p3",
      quantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p2").set({
      id: "p2",
      userId: ALICE_UID,
      productId: "p2",
      quantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").doc("p1").delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p1").delete()
  );
});

test("Discounts: configurable fields, percent<=100 check, usage increment, optional field deletion, and isolation", async () => {
  const rulesUnitPaths = [require.resolve("@firebase/rules-unit-testing")];
  const fb = require(require.resolve("firebase/compat/app", { paths: rulesUnitPaths })).default;
  require(require.resolve("firebase/compat/firestore", { paths: rulesUnitPaths }));
  const { FieldValue } = fb.firestore;
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("discounts").get());

  // Valid configurable coupon create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_vip").set({
      userId: ALICE_UID,
      code: "VIP20",
      discountType: "percent",
      value: 20,
      minAmount: 80000,
      active: true,
      description: "20% en compras mayores a $80.000",
      expiresAt: "2027-12-31",
      usageLimit: 50,
      usedCount: 0,
      showInCart: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Increment usage count and update description
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_vip").update({
      usedCount: FieldValue.increment(1),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Clear optional expiresAt and usageLimit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_vip").update({
      expiresAt: FieldValue.delete(),
      usageLimit: FieldValue.delete(),
      showInCart: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject percent > 100
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_bad_pct").set({
      userId: ALICE_UID,
      code: "OVER100",
      discountType: "percent",
      value: 105,
      minAmount: 0,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid expiration format
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_bad_date").set({
      userId: ALICE_UID,
      code: "BADDATE",
      discountType: "fixed",
      value: 10000,
      minAmount: 0,
      active: true,
      expiresAt: "12/31/2027",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_ghost").set({
      id: "d_ghost",
      userId: ALICE_UID,
      code: "GHOST10",
      discountType: "percent",
      value: 10,
      minAmount: 0,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("discounts").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_vip").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("discounts").doc("d_vip").delete()
  );
});

