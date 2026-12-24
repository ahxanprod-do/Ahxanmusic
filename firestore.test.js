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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write user data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, read, and update profile while preserving immutable fields", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahxan Listener",
      email: "listener@example.com",
      contentCountry: "IN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(db.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      photoUrl: "https://res.cloudinary.com/demo/image/upload/v1/avatar.webp",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & future timestamp & immutable createdAt change
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to playlists, favorites, history, and settings is denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("playlists").doc("pl_1").set({
      userId: BOB_UID,
      name: "Bob Chill",
      description: "Late night",
      trackCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("playlists").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("playlists").doc("pl_1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("favorites").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("settings").doc("preferences").get());
});

test("Favorites, playlist tracks, history, and settings match Kotlin payloads", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Playlist & track
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_romantic").set({
      userId: ALICE_UID,
      name: "Romantic Vibes",
      trackCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_romantic")
      .collection("tracks").doc("itunes_12345").set({
        userId: ALICE_UID,
        trackId: "itunes_12345",
        title: "Kesariya",
        artist: "Arijit Singh",
        album: "Brahmastra",
        artworkUrl: "https://is1-ssl.mzstatic.com/art.jpg",
        previewUrl: "https://audio-ssl.itunes.apple.com/preview.m4a",
        durationSec: 268,
        source: "itunes",
        addedAt: now,
      })
  );

  // Reject unexpected @DocumentId "id" key
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("favorites").doc("bad_fav").set({
      id: "bad_fav",
      userId: ALICE_UID,
      trackId: "bad_fav",
      title: "Track",
      artist: "Artist",
      source: "itunes",
      durationSec: 200,
      addedAt: now,
    })
  );

  // Valid favorite
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("favorites").doc("deezer_98765").set({
      userId: ALICE_UID,
      trackId: "deezer_98765",
      title: "Ishq Sufiyana",
      artist: "Kamal Khan",
      source: "deezer",
      durationSec: 320,
      addedAt: now,
    })
  );

  // Valid history entry
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("history").doc("hist_1").set({
      userId: ALICE_UID,
      trackId: "radio_bolly",
      title: "Bollywood Hits Radio",
      artist: "Live FM",
      source: "radio",
      durationSec: 0,
      playedAt: now,
    })
  );

  // Valid settings
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      themeMode: "DARK",
      liquidGlassEnabled: true,
      liquidGlassTint: 0.35,
      eqEnabled: true,
      eqBands: [0, 2, 1, 0, -1, 0, 2, 3, 2, 1],
      audio8dEnabled: false,
      rotationDirection: "RIGHT_TO_LEFT",
      rotationSpeedSec: 12,
      lyricsOffsetMs: 0,
      updatedAt: now,
    })
  );

  // Reject invalid source enum & out-of-range rotationSpeedSec
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("favorites").doc("bad_src").set({
      userId: ALICE_UID,
      trackId: "bad_src",
      title: "Bad",
      artist: "Bad",
      source: "pirated",
      durationSec: 100,
      addedAt: now,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      rotationSpeedSec: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
