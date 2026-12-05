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

function validPetPayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    name: "پوچی",
    hunger: 80,
    happiness: 85,
    energy: 90,
    hygiene: 90,
    coins: 120,
    xp: 10,
    level: 1,
    sleeping: false,
    skinId: "caramel",
    accessoryId: "none",
    outfitId: "none",
    unlockedSkins: ["caramel"],
    unlockedAccessories: ["none"],
    unlockedOutfits: ["none"],
    foodInventory: {
      apple: 3,
      cake: 2,
      pizza: 1,
      juice: 2,
      icecream: 1,
      carrot: 3,
      kebab: 1,
      potion: 1,
      growth_potion: 2,
    },
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated user: cannot read or write pets or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pets").doc("main").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pets").doc("main").set(validPetPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("messages").get());
});

test("Authenticated owner: valid Kotlin PetProfile create and action updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("main");
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(petRef.set(validPetPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("pets").get());

  // Care / Feed / Bath / Mini-game reward partial update
  await assertSucceeds(
    petRef.update({
      hunger: 95,
      happiness: 90,
      hygiene: 100,
      xp: 25,
      coins: 155,
      "foodInventory.apple": 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shop / Wardrobe partial update (skins + outfits)
  await assertSucceeds(
    petRef.update({
      coins: 75,
      skinId: "mint",
      unlockedSkins: ["caramel", "mint"],
      outfitId: "hoodie",
      unlockedOutfits: ["none", "hoodie"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rename partial update
  await assertSucceeds(
    petRef.update({
      name: "فندق",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Security bounds: reject cross-user access, ghost fields, future timestamps, and out-of-range stats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const alicePetRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("main");
  await assertSucceeds(alicePetRef.set(validPetPayload(ALICE_UID)));

  // Cross-user denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pets").doc("main").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pets").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pets").doc("main").update({
      name: "hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("alt").set({
      ...validPetPayload(ALICE_UID),
      id: "alt",
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    alicePetRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    alicePetRef.update({
      hunger: 90,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject out-of-range stat (> 100)
  await assertFails(
    alicePetRef.update({
      hunger: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Chat messages: owner can create & list, cannot update, non-owner denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1");

  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      sender: "user",
      text: "سلام پوچی!",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      userId: ALICE_UID,
      sender: "pet",
      text: "سلام رفیق! این آهنگ و عکس قشنگ رو برات پیدا کردم!",
      mood: "happy",
      imageUrl: "https://upload.wikimedia.org/example.jpg",
      audioUrl: "https://audio-ssl.itunes.apple.com/example.m4a",
      audioTitle: "آهنگ شاد",
      audioArtist: "هنرمند",
      sourceTitles: ["ویکی‌پدیا"],
      sourceUrls: ["https://fa.wikipedia.org/"],
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-HTTPS media URL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_bad_url").set({
      userId: ALICE_UID,
      sender: "pet",
      text: "bad url",
      imageUrl: "http://insecure.example.com/img.png",
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Matches Kotlin query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").orderBy("createdAt").limitToLast(40).get()
  );

  // Messages are immutable
  await assertFails(msgRef.update({ text: "tampered" }));

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_3").set({
      userId: BOB_UID,
      sender: "user",
      text: "intruder",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});
