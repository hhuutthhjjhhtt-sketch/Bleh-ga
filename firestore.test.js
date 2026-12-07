const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const OWNER_UID = "owner_uid_3";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function makeLeaderboardEntry(uid, username, role = "PLAYER") {
  const now = pastDate();
  return {
    userId: uid,
    username,
    usernameLower: username.toLowerCase(),
    accountType: "google",
    role,
    level: 1,
    money: 0,
    diamond: 0,
    rainbow: 0,
    voidCrystals: 0,
    amethyst: 0,
    celestial: 0,
    highScore: 0,
    bestCombo: 0,
    matchWins: 0,
    arrowsSwiped: 0,
    countryCode: "US",
    equippedSkin: "classic_neon",
    unlockedSkins: ["classic_neon"],
    badges: [],
    achievements: [],
    isPublic: true,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("usernames").doc("alice").get());
  await assertFails(unauthDb.collection("leaderboard_entries").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("custom_badges").where("isActive", "==", true).get());
  await assertFails(unauthDb.collection("match_rooms").where("status", "==", "WAITING").get());
});

test("Private user profiles are strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      username: "AlicePro",
      usernameLower: "alicepro",
      preferredLanguage: "en",
      countryCode: "US",
      soundEnabled: true,
      hapticsEnabled: true,
      lastDailyClaimDay: 0,
      dailyStreak: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      username: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ghostField: "bad",
      updatedAt: pastDate(500),
    })
  );
});

test("Username uniqueness and bbuuiilol12 owner claim work atomically", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = pastDate();

  // Alice claims alicepro
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alicepro").set({
      ownerUid: ALICE_UID,
      username: "AlicePro",
      accountType: "google",
      createdAt: now,
    })
  );

  // Bob cannot overwrite alicepro
  await assertFails(
    bobDb.collection("usernames").doc("alicepro").set({
      ownerUid: BOB_UID,
      username: "alicepro",
      accountType: "google",
      createdAt: now,
    })
  );

  // Alice cannot self-assign OWNER with non-owner username
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set(makeLeaderboardEntry(ALICE_UID, "AlicePro", "OWNER"))
  );

  // Owner claims bbuuiilol12 atomically with staff_roles and leaderboard_entries
  const batch = ownerDb.batch();
  batch.set(ownerDb.collection("usernames").doc("bbuuiilol12"), {
    ownerUid: OWNER_UID,
    username: "bbuuiilol12",
    accountType: "google",
    createdAt: now,
  });
  batch.set(ownerDb.collection("staff_roles").doc(OWNER_UID), {
    userId: OWNER_UID,
    usernameLower: "bbuuiilol12",
    role: "OWNER",
    grantedByUid: OWNER_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(
    ownerDb.collection("leaderboard_entries").doc(OWNER_UID),
    makeLeaderboardEntry(OWNER_UID, "bbuuiilol12", "OWNER")
  );
  await assertSucceeds(batch.commit());
});

test("Leaderboard queries require isPublic filter and owner can execute admin commands", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "hhuutthhjjhhtt@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set(makeLeaderboardEntry(ALICE_UID, "AlicePro", "PLAYER"))
  );

  // Filtered query succeeds; unfiltered list fails
  await assertSucceeds(aliceDb.collection("leaderboard_entries").where("isPublic", "==", true).get());
  await assertFails(aliceDb.collection("leaderboard_entries").get());

  // Alice cannot self-promote to ADMIN
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Bootstrapped owner can set level, money, and role for Alice
  await assertSucceeds(
    ownerDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      level: 50,
      money: 99999,
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    ownerDb.collection("staff_roles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      usernameLower: "alicepro",
      role: "ADMIN",
      grantedByUid: OWNER_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Admin cannot escalate themselves to OWNER
  await assertFails(
    aliceDb.collection("staff_roles").doc(ALICE_UID).update({
      role: "OWNER",
      grantedByUid: ALICE_UID,
      updatedAt: pastDate(200),
    })
  );
});

test("Custom badges can only be managed by privileged staff", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "hhuutthhjjhhtt@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertFails(
    aliceDb.collection("custom_badges").doc("gold_badge").set({
      name: "Gold",
      description: "Saw a golden arrow",
      iconKey: "gold",
      autoTrigger: "GOLD_ARROW",
      createdByUid: ALICE_UID,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("custom_badges").doc("gold_badge").set({
      name: "Gold",
      description: "Saw a golden arrow",
      iconKey: "gold",
      autoTrigger: "GOLD_ARROW",
      createdByUid: OWNER_UID,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("custom_badges").where("isActive", "==", true).get());
  await assertFails(aliceDb.collection("custom_badges").get());
});

test("Match rooms allow host creation, guest join, and member score updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_1").set({
      hostUid: ALICE_UID,
      hostName: "AlicePro",
      hostLevel: 12,
      hostRole: "ADMIN",
      hostBadges: ["Gold"],
      memberUids: [ALICE_UID],
      difficulty: "EXTREME",
      startLevel: 5,
      status: "WAITING",
      hostScore: 0,
      guestScore: 0,
      seed: 123456,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("match_rooms").where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("match_rooms").get());

  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_1").update({
      guestUid: BOB_UID,
      guestName: "BobPro",
      guestLevel: 8,
      guestRole: "PLAYER",
      guestBadges: ["Gold"],
      memberUids: [ALICE_UID, BOB_UID],
      status: "PLAYING",
      updatedAt: pastDate(500),
    })
  );

  // Non-member cannot update match score
  await assertFails(
    ownerDb.collection("match_rooms").doc("room_1").update({
      hostScore: 999,
      updatedAt: pastDate(200),
    })
  );

  // Member can update their own score & removed arrow IDs
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_1").update({
      guestScore: 420,
      guestRemovedIds: [1, 3],
      guestLastArrowId: 3,
      updatedAt: pastDate(200),
    })
  );

  // Guest cannot modify host's screen state
  await assertFails(
    bobDb.collection("match_rooms").doc("room_1").update({
      hostScore: 999,
      updatedAt: pastDate(150),
    })
  );
});

test("Multi-screen 2-to-6 match rooms and levels 1-9999 enforce participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = pastDate();

  const createBatch = aliceDb.batch();
  const roomRef = aliceDb.collection("match_rooms").doc("room_multi");
  createBatch.set(roomRef, {
    hostUid: ALICE_UID,
    hostName: "AlicePro",
    hostLevel: 2500,
    hostRole: "ADMIN",
    hostBadges: ["Gold"],
    memberUids: [ALICE_UID],
    maxPlayers: 4,
    difficulty: "CELESTIAL",
    startLevel: 9999,
    status: "WAITING",
    hostScore: 0,
    guestScore: 0,
    seed: 987654,
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(roomRef.collection("participants").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "AlicePro",
    level: 2500,
    role: "ADMIN",
    badges: ["Gold"],
    score: 0,
    removedIds: [],
    clearedBoard: false,
    joinedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(createBatch.commit());

  // Bob joins 4-screen room (stays WAITING since 2 < 4)
  const joinBatch = bobDb.batch();
  const bobRoomRef = bobDb.collection("match_rooms").doc("room_multi");
  joinBatch.update(bobRoomRef, {
    guestUid: BOB_UID,
    guestName: "BobPro",
    guestLevel: 400,
    guestRole: "PLAYER",
    guestBadges: [],
    memberUids: [ALICE_UID, BOB_UID],
    status: "WAITING",
    updatedAt: pastDate(500),
  });
  joinBatch.set(bobRoomRef.collection("participants").doc(BOB_UID), {
    userId: BOB_UID,
    username: "BobPro",
    level: 400,
    role: "PLAYER",
    badges: [],
    score: 0,
    removedIds: [],
    clearedBoard: false,
    joinedAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  await assertSucceeds(joinBatch.commit());

  // Non-member cannot write participant doc
  await assertFails(
    ownerDb.collection("match_rooms").doc("room_multi").collection("participants").doc(OWNER_UID).set({
      userId: OWNER_UID,
      username: "OwnerDude",
      level: 1,
      role: "PLAYER",
      badges: [],
      score: 0,
      removedIds: [],
      clearedBoard: false,
      joinedAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Host starts match early with 2/4 players
  await assertSucceeds(
    roomRef.update({
      status: "PLAYING",
      updatedAt: pastDate(250),
    })
  );

  // Bob updates his own live screen state; cannot update Alice's screen state
  await assertSucceeds(
    bobRoomRef.collection("participants").doc(BOB_UID).update({
      score: 1200,
      removedIds: [2, 5],
      lastArrowId: 5,
      clearedBoard: false,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobRoomRef.collection("participants").doc(ALICE_UID).update({
      score: 99999,
      removedIds: [1],
      lastArrowId: 1,
      clearedBoard: true,
      updatedAt: pastDate(100),
    })
  );

  // When all screens complete Level 1, atomic level-advance resets participants and adds +20s bonus
  const advanceBatch = bobDb.batch();
  advanceBatch.update(bobRoomRef, {
    currentLevel: 2,
    bonusSecondsTotal: 20,
    seed: 100001,
    updatedAt: pastDate(50),
  });
  advanceBatch.update(bobRoomRef.collection("participants").doc(ALICE_UID), {
    removedIds: [],
    lastArrowId: null,
    clearedBoard: false,
    updatedAt: pastDate(50),
  });
  advanceBatch.update(bobRoomRef.collection("participants").doc(BOB_UID), {
    removedIds: [],
    lastArrowId: null,
    clearedBoard: false,
    updatedAt: pastDate(50),
  });
  await assertSucceeds(advanceBatch.commit());
});
