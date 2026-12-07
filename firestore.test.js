const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "black_owner_uid";
const ADMIN_EMAIL = "raheel42441@gmail.com";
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

test("Unauthenticated users are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").where("status", "==", "live").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("gifts").where("active", "==", true).get());
});

test("User profile creation prevents self-role escalation and protects PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarUrl: "",
      frameId: "gold_classic",
      bio: "Hello",
      numericId: "100001",
      level: 1,
      xp: 0,
      vipLevel: 0,
      nobleTier: "None",
      coins: 1000,
      diamonds: 0,
      agencyId: "",
      role: "member",
      banned: false,
      searchable: true,
      adultConfirmed: false,
      hideVisitors: false,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Hacker",
      role: "super_admin",
      banned: false,
      searchable: true,
      coins: 999999,
      diamonds: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("BLACK Super Admin manages gifts, approvals, and immutable audit logs", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("gifts").doc("black_crown").set({
      name: "Black Crown",
      category: "Aristocracy",
      coinCost: 60000,
      diamondValue: 60000,
      iconKey: "crown",
      animationKey: "crown_gold",
      tagLabel: "VIP",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      action: "CREATE_GIFT",
      details: "Created Black Crown gift",
      createdAt: now,
    })
  );

  // Audit logs cannot be modified or deleted even by admin
  await assertFails(
    adminDb.collection("audit_logs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());

  // Non-admin cannot list audit logs or create gifts
  await assertFails(aliceDb.collection("audit_logs").get());
  await assertFails(
    aliceDb.collection("gifts").doc("fake").set({
      name: "Fake",
      category: "Honor",
      coinCost: 1,
      diamondValue: 1,
      iconKey: "star",
      animationKey: "star",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Voice room seats (1-50), lock enforcement, chat, and WebRTC signaling", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").set({
      numericId: "4197350",
      title: "BLACK Lounge",
      topic: "VIP Voice",
      category: "Country",
      countryFlag: "PK",
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      ownerAvatar: "",
      backgroundKey: "black_gold_castle",
      seatCapacity: 15,
      locked: false,
      passwordCode: "",
      managerUids: [],
      onlineCount: 1,
      speakerCount: 0,
      trophyCount: 0,
      pkPercent: 0,
      status: "live",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("seats").doc("seat_1").set({
      roomId: "room_1",
      seatNumber: 1,
      occupantUid: "",
      occupantName: "",
      occupantAvatar: "",
      locked: false,
      mutedByAdmin: false,
      selfMuted: false,
      speaking: false,
      giftHeat: 0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("seats").doc("seat_2").set({
      roomId: "room_1",
      seatNumber: 2,
      occupantUid: "",
      occupantName: "",
      occupantAvatar: "",
      locked: true,
      mutedByAdmin: false,
      selfMuted: false,
      speaking: false,
      giftHeat: 0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("seats").doc("seat_1").update({
      occupantUid: BOB_UID,
      occupantName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb.collection("rooms").doc("room_1").collection("seats").doc("seat_2").update({
      occupantUid: BOB_UID,
      occupantName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("signals").doc("sig_1").set({
      roomId: "room_1",
      fromUid: BOB_UID,
      toUid: ALICE_UID,
      signalType: "offer",
      payload: "v=0...",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("signals")
      .where("roomId", "==", "room_1")
      .where("toUid", "==", ALICE_UID)
      .get()
  );

  await assertFails(
    bobDb.collection("rooms").doc("room_1").collection("signals")
      .where("roomId", "==", "room_1")
      .get()
  );
});
