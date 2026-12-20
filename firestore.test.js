const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";

const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const pastTs = () => new Date(Date.now() - 2000);

test("Unauthenticated users are denied across private and public collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("public_profiles").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("squads").where("privateSquad", "==", false).get());
});

test("Private user account isolates PII to owner only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      username: "alice_x",
      displayName: "Alice",
      email: "alice@example.com",
      bio: "Hello SquadX",
      accentHex: 0xFFA855F7,
      online: true,
      points: 150,
      accountPrivate: false,
      showOnlineStatus: true,
      allowDmsFromStrangers: true,
      notifyMessages: true,
      notifyInvites: true,
      notifyMentions: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ displayName: "Hacked", updatedAt: pastTs() }));
  await assertFails(aliceDb.collection("users").doc(ALICE).update({ createdAt: new Date(Date.now() - 500), updatedAt: pastTs() }));
});

test("Public profiles allow filtered list query but block cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE).set({
      userId: ALICE,
      username: "alice_x",
      displayName: "Alice",
      bio: "Gamer",
      accentHex: 0xFFA855F7,
      online: true,
      points: 200,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("public_profiles").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("public_profiles").get());
  await assertFails(bobDb.collection("public_profiles").doc(ALICE).update({ points: 9999, updatedAt: pastTs() }));
});

test("Squads enforce private membership isolation and allow public join", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("squads").doc("sq_pub").set({
      name: "NightShift",
      handle: "nightshift",
      description: "Gaming squad",
      category: "Gaming",
      coverKey: "gaming",
      privateSquad: false,
      inviteCode: "SQX-NIGHT-1234",
      creatorId: ALICE,
      memberUids: [ALICE],
      modUids: [],
      memberCount: 1,
      accentHex: 0xFFA855F7,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("squads").doc("sq_priv").set({
      name: "Secret",
      handle: "secret",
      description: "Private squad",
      category: "Community",
      coverKey: "hero",
      privateSquad: true,
      inviteCode: "SQX-SEC-9999",
      creatorId: ALICE,
      memberUids: [ALICE],
      modUids: [],
      memberCount: 1,
      accentHex: 0xFF00E5FF,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read public squad & join it, but cannot read private squad
  await assertSucceeds(bobDb.collection("squads").doc("sq_pub").get());
  await assertFails(bobDb.collection("squads").doc("sq_priv").get());
  await assertSucceeds(
    bobDb.collection("squads").doc("sq_pub").update({
      memberUids: [ALICE, BOB],
      memberCount: 2,
      updatedAt: pastTs(),
    })
  );
});

test("Threads and messages isolate access to participantUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("threads").doc("th_1").set({
      groupChat: true,
      squadId: "sq_pub",
      title: "NightShift",
      subtitle: "Squad chat",
      coverKey: "gaming",
      accentHex: 0xFFA855F7,
      participantUids: [ALICE],
      lastMessage: "Hello",
      lastMessageAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("threads").doc("th_1").collection("messages").doc("msg_1").set({
      senderId: ALICE,
      senderName: "Alice",
      text: "Hey squad!",
      messageType: "TEXT",
      voiceDurationSec: 0,
      reactionsRaw: "",
      participantUids: [ALICE],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("threads").where("participantUids", "array-contains", ALICE).get());
  await assertFails(bobDb.collection("threads").doc("th_1").get());
  await assertFails(bobDb.collection("threads").doc("th_1").collection("messages").doc("msg_1").get());
  await assertFails(bobDb.collection("threads").doc("th_1").collection("messages").get());
  const bobFiltered = await assertSucceeds(
    bobDb.collection("threads").doc("th_1").collection("messages").where("participantUids", "array-contains", BOB).get()
  );
  if (bobFiltered.size !== 0) throw new Error("Non-participant should see 0 messages");

  // After Bob joins sq_pub, Bob can join th_1 participantUids
  await assertSucceeds(
    aliceDb.collection("squads").doc("sq_pub").set({
      name: "NightShift",
      handle: "nightshift",
      description: "Gaming squad",
      category: "Gaming",
      coverKey: "gaming",
      privateSquad: false,
      inviteCode: "SQX-NIGHT-1234",
      creatorId: ALICE,
      memberUids: [ALICE, BOB],
      modUids: [],
      memberCount: 2,
      accentHex: 0xFFA855F7,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("threads").doc("th_1").get());
  await assertSucceeds(
    bobDb.collection("threads").doc("th_1").update({
      participantUids: [ALICE, BOB],
      updatedAt: pastTs(),
    })
  );
});

test("Posts, comments, and polls reject future timestamps and unowned deletes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertFails(
    aliceDb.collection("posts").doc("p_future").set({
      authorId: ALICE,
      authorName: "Alice",
      authorHandle: "@alice_x",
      content: "Tampered clock",
      likedByUids: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("p_1").set({
      authorId: ALICE,
      authorName: "Alice",
      authorHandle: "@alice_x",
      content: "Valid post",
      likedByUids: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").doc("p_1").delete());

  await assertSucceeds(
    bobDb.collection("polls").doc("poll_1").set({
      squadName: "NightShift",
      authorId: BOB,
      authorName: "Bob",
      question: "Best mode?",
      optionsPipe: "Ranked|Trivia",
      anonymous: false,
      multipleChoice: false,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("polls").doc("poll_1").collection("votes").doc(`${ALICE}_0`).set({
      pollId: "poll_1",
      voterId: ALICE,
      optionIndex: 0,
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("polls").doc("poll_1").collection("votes").doc(`${ALICE}_0`).delete()
  );
});
