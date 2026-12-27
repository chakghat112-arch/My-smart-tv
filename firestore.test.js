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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read catalog or write profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("channels").get());
  await assertFails(unauthDb.collection("movies").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profile creation, update, isolation, and anti-escalation", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Valid create matching SmartTvRepository.ensureUserProfileExists()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      subscriptionPlan: "FREE",
      subscriptionStatus: "ACTIVE",
      role: "USER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned ADMIN role on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      subscriptionPlan: "FREE",
      subscriptionStatus: "ACTIVE",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can update display name & subscription plan
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Cinema",
      subscriptionPlan: "ULTRA_4K",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Non-owner cannot read or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Watch history & favorites are isolated to owner", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").doc("mv_tears_of_steel").set({
      contentId: "mv_tears_of_steel",
      contentType: "MOVIE",
      title: "Tears of Steel",
      subtitle: "Sci-Fi",
      thumbnailKey: "cosmos",
      streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
      positionMs: 12000,
      durationMs: 734000,
      updatedAt: now,
    })
  );

  // Filtered list query matching repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").orderBy("updatedAt", "desc").get()
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchHistory").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("movie_mv_tears_of_steel").set({
      contentId: "mv_tears_of_steel",
      contentType: "MOVIE",
      title: "Tears of Steel",
      category: "Sci-Fi",
      thumbnailKey: "cosmos",
      createdAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("movie_mv_tears_of_steel").delete()
  );
});

test("Admin can manage catalog; regular users and spoofed emails cannot", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rm0345729@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedDb = testEnv.authenticatedContext("spoof_1", {
    email: "rm0345729@gmail.com",
    email_verified: false,
  }).firestore();
  const viewerDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const channelPayload = {
    title: "Apex Sports HD",
    number: 201,
    category: "Sports",
    description: "Live sports highlight stream",
    streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
    thumbnailKey: "sports",
    qualityLabel: "1080p HD",
    liveNow: true,
    createdAt: now,
    updatedAt: now,
  };

  // Spoofed unverified admin email rejected
  await assertFails(spoofedDb.collection("channels").doc("ch_apex_sports").set(channelPayload));

  // Regular user rejected
  await assertFails(viewerDb.collection("channels").doc("ch_apex_sports").set(channelPayload));

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("channels").doc("ch_apex_sports").set(channelPayload));

  // Viewer can read & list catalog
  await assertSucceeds(viewerDb.collection("channels").get());

  // Non-https stream URL rejected even for admin
  await assertFails(
    adminDb.collection("channels").doc("ch_insecure").set({
      ...channelPayload,
      streamUrl: "http://insecure.example.com/live.m3u8",
    })
  );

  // Admin can create series and episode; orphan episode rejected
  await assertFails(
    adminDb.collection("series").doc("sr_missing").collection("episodes").doc("ep_1").set({
      seriesId: "sr_missing",
      seasonNumber: 1,
      episodeNumber: 1,
      title: "Orphan",
      description: "Missing parent",
      durationMinutes: 10,
      streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
      thumbnailKey: "cyber",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("series").doc("sr_open_cinema").set({
      title: "Open Cinema",
      description: "Anthology",
      genre: "Thriller",
      releaseYear: 2025,
      rating: "TV-14",
      thumbnailKey: "cyber",
      seasonsCount: 2,
      popular: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("series").doc("sr_open_cinema").collection("episodes").doc("ep_1").set({
      seriesId: "sr_open_cinema",
      seasonNumber: 1,
      episodeNumber: 1,
      title: "Pilot",
      description: "First chapter",
      durationMinutes: 12,
      streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
      thumbnailKey: "cyber",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Reject future timestamps and extra ghost fields", async () => {
  const future = new Date(Date.now() + 60000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_future").set({
      contentId: "mv_1",
      contentType: "MOVIE",
      title: "Future Test",
      category: "Sci-Fi",
      thumbnailKey: "cosmos",
      createdAt: future,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_ghost").set({
      id: "fav_ghost", // @DocumentId must never be stored in body
      contentId: "mv_1",
      contentType: "MOVIE",
      title: "Ghost Test",
      category: "Sci-Fi",
      thumbnailKey: "cosmos",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});
