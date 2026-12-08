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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    name: "Sara",
    age: 16,
    grade: "Grade 10",
    hobbies: ["Football", "Space"],
    challenges: ["theory_heavy"],
    onboardingCompleted: true,
    xp: 50,
    coins: 25,
    streakDays: 1,
    lastStudyEpochDay: 20430,
    unlockedBadges: ["first_book"],
    themeMode: "WARM_PAPER",
    accentStyle: "EMERALD",
    buttonShape: "ROUNDED",
    fontScale: "STANDARD",
    soundEnabled: true,
    teacherPersona: "LAYLA",
    createdAt: now,
    updatedAt: now,
  };
}

function validBookPayload(uid, now) {
  return {
    userId: uid,
    title: "Forces and Motion Foundations",
    fileName: "Forces_and_Motion.pdf",
    localPath: "/data/user/0/app/files/book.pdf",
    pageCount: 6,
    processedPages: 2,
    totalLessons: 4,
    readyLessons: 1,
    processingComplete: false,
    thumbnailPath: "/data/user/0/app/files/thumb.png",
    createdAt: now,
    updatedAt: now,
  };
}

function validLessonPayload(uid, bookId, now) {
  return {
    userId: uid,
    bookId,
    lessonIndex: 1,
    title: "Lesson 1: Relative Motion",
    startPage: 1,
    endPage: 2,
    topicFocus: "Relative Motion, Speed & Velocity",
    ready: true,
    explanationRead: false,
    understandingPassed: false,
    studentExplanation: "",
    understandingFeedback: "",
    quizCompleted: false,
    quizScore: 0,
    totalQuestions: 15,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Sara",
      level: 1,
      xp: 50,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, partial-update, and query their own profile, books, and lessons", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 125,
      coins: 45,
      themeMode: "MIDNIGHT_STUDY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field or immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Books
  const bookRef = aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1");
  await assertSucceeds(bookRef.set(validBookPayload(ALICE_UID, created)));
  await assertSucceeds(
    bookRef.update({
      readyLessons: 4,
      processedPages: 6,
      processingComplete: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("books").get());

  // Lessons
  const lessonRef = aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1");
  await assertSucceeds(lessonRef.set(validLessonPayload(ALICE_UID, "book_1", created)));
  await assertSucceeds(
    lessonRef.update({
      explanationRead: true,
      understandingPassed: true,
      studentExplanation: "Speed with direction equals velocity.",
      understandingFeedback: "Great job!",
      quizCompleted: true,
      quizScore: 14,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").where("bookId", "==", "book_1").get()
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("books").doc("book_1").set(validBookPayload(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").set(validLessonPayload(ALICE_UID, "book_1", created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Leaderboard allows signed-in reads and owner-only writes without future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Sara",
      level: 2,
      xp: 310,
      streakDays: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in peer can read leaderboard
  await assertSucceeds(bobDb.collection("leaderboard").get());

  // Peer cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      xp: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      level: 1,
      xp: 10,
      streakDays: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
