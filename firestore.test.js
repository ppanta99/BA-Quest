const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ba_123";
const BOB_UID = "bob_ba_456";
const PROJECT_DOC_ID = "proj-001-logistics";
const ATTEMPT_DOC_ID = "attempt-001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Alice Analyst",
    email: "alice@example.com",
    photoUrl: "https://example.com/alice.png",
    totalXp: 0,
    unlockedMilestoneLevels: [],
    questPassed: false,
    mentorModeEnabled: true,
    autoSpeakEnabled: true,
    themePreference: "SYSTEM",
    personaVoicePitchOverrides: {},
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validProjectPayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Express Parcel Tracking Portal",
    companyName: "SwiftBox Logistics",
    domain: "Logistics",
    summary: "Real-time parcel delivery visibility for retail shippers.",
    businessGoal: "Reduce WISMO support calls by 35% in Q3.",
    constraints: ["Legacy ERP sync every 5 min", "PCI-DSS compliant logging"],
    keyMetrics: ["WISMO call volume down 35%", "Tracking page load under 1.5s"],
    difficultyTier: 1,
    difficultyLabel: "Starter",
    userStories: [
      {
        id: "story-1",
        code: "US-01",
        title: "Live Delivery Timeline",
        description: "As a customer, I want to see live parcel checkpoints.",
        acceptanceCriteria: ["Given a tracking ID, when opened, then milestones show."],
        priority: "HIGH",
        storyPoints: 3,
        column: "BACKLOG",
      },
    ],
    chatsByPersona: {},
    roundtableMessages: [],
    stakeholderInsights: {
      BUSINESS_STAKEHOLDER: ["Support calls cost $4.20 each."],
    },
    bundledQuiz: [
      {
        id: "q-1",
        question: "Which KPI anchors this release?",
        options: ["WISMO reduction", "Dark mode", "Logo refresh", "Print labels"],
        correctIndex: 0,
        explanation: "Business goal targets 35% WISMO reduction.",
        baTopic: "Business Objectives",
      },
    ],
    analysisWorkspace: {
      requirementStatuses: {},
      storyMoscowRatings: {},
      problemStatementNote: "",
      riskAndAssumptionNote: "",
      requirementsConfirmed: false,
      confirmedAtMillis: 0,
    },
    createdAtMillis: Date.now() - 5000,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validQuizAttemptPayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    projectId: PROJECT_DOC_ID,
    projectTitle: "Express Parcel Tracking Portal",
    score: 4,
    totalQuestions: 5,
    xpEarned: 120,
    completedAtMillis: Date.now() - 5000,
    createdAt: timestamp,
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

// --- 1. UNAUTHENTICATED DENIAL ---

test("Unauthenticated user cannot read or write profiles, projects, or quiz attempts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJECT_DOC_ID)
      .set(validProjectPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get()
  );
});

// --- 2. USER PROFILE RULES (PII ISOLATION, LEVEL BADGES, SHADOW UPDATE) ---

test("Owner can create, read, and perform action-scoped updates on own UserProfile; listing users is forbidden", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create profile
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));

  // Get own profile succeeds; listing /users fails (PII protection)
  await assertSucceeds(profileRef.get());
  await assertFails(aliceDb.collection("users").get());

  // Action 1: XP, Level Badges (10..100), and Quest Passed update succeeds
  await assertSucceeds(
    profileRef.update({
      totalXp: 1200,
      unlockedMilestoneLevels: [10],
      questPassed: false,
      activeProjectId: PROJECT_DOC_ID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Preferences update succeeds
  await assertSucceeds(
    profileRef.update({
      themePreference: "DARK",
      mentorModeEnabled: false,
      autoSpeakEnabled: false,
      personaVoicePitchOverrides: { BUSINESS_STAKEHOLDER: 0.9 },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action 3: Google identity sync succeeds
  await assertSucceeds(
    profileRef.update({
      displayName: "Alice B. Analyst",
      email: "alice.updated@example.com",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Negative: Shadow update / Ghost field injection rejected
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Negative: Immutable createdAt mutation rejected
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Negative: Future timestamp rejected
  await assertFails(
    profileRef.update({
      totalXp: 1300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Negative: Invalid theme enum rejected
  await assertFails(
    profileRef.update({
      themePreference: "NEON",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user access to another user's profile, projects, and quiz attempts is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJECT_DOC_ID)
      .set(validProjectPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizAttempts")
      .doc(ATTEMPT_DOC_ID)
      .set(validQuizAttemptPayload(ALICE_UID))
  );

  // Bob cannot read, list, create, update, or delete Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalXp: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJECT_DOC_ID)
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJECT_DOC_ID)
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get()
  );

  // Bob cannot spoof Alice's userId inside Bob's own path
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(ALICE_UID))
  );
});

// --- 3. USER PROJECTS SUBCOLLECTION (PARENT GATE, QUERIES, ACTION UPDATES) ---

test("Project create enforces parent user existence, rejects @DocumentId id key, and supports Kotlin updates & list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Orphaned project create before parent UserProfile exists MUST fail
  await assertFails(
    projectsCol.doc(PROJECT_DOC_ID).set(validProjectPayload(ALICE_UID))
  );

  // Create parent UserProfile first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Listing empty user-scoped subcollection succeeds (no existing() crash)
  await assertSucceeds(projectsCol.get());

  // Creating project with forbidden @DocumentId "id" key fails
  await assertFails(
    projectsCol.doc("proj-bad-id").set({
      id: "proj-bad-id",
      ...validProjectPayload(ALICE_UID),
    })
  );

  // Valid Kotlin create succeeds
  await assertSucceeds(
    projectsCol.doc(PROJECT_DOC_ID).set(validProjectPayload(ALICE_UID))
  );

  // List & orderBy query matching Kotlin repository succeeds
  await assertSucceeds(projectsCol.orderBy("createdAtMillis", "desc").get());

  // Action: Update analysisWorkspace (requirements confirmation & BA analysis)
  await assertSucceeds(
    projectsCol.doc(PROJECT_DOC_ID).update({
      analysisWorkspace: {
        requirementStatuses: { goal: "CONFIRMED" },
        storyMoscowRatings: { "US-01": "MUST_HAVE" },
        problemStatementNote: "Manual tracking drives support cost.",
        riskAndAssumptionNote: "ERP latency could delay updates.",
        requirementsConfirmed: true,
        confirmedAtMillis: Date.now() - 1000,
      },
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Action: Update chats & roundtable
  await assertSucceeds(
    projectsCol.doc(PROJECT_DOC_ID).update({
      chatsByPersona: {
        BUSINESS_STAKEHOLDER: [
          {
            id: "m1",
            sender: "USER",
            personaKey: "BUSINESS_STAKEHOLDER",
            text: "What is our primary KPI?",
            timestampMillis: Date.now() - 700,
            isDecisionPinned: false,
          },
        ],
      },
      roundtableMessages: [],
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Action: Update userStories
  await assertSucceeds(
    projectsCol.doc(PROJECT_DOC_ID).update({
      userStories: [
        {
          id: "story-1",
          code: "US-01",
          title: "Live Delivery Timeline",
          description: "As a customer, I want live parcel checkpoints.",
          acceptanceCriteria: ["Given a tracking ID, milestones appear."],
          priority: "HIGH",
          storyPoints: 3,
          column: "IN_PROGRESS",
        },
      ],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Negative: Mutating immutable title or createdAtMillis fails
  await assertFails(
    projectsCol.doc(PROJECT_DOC_ID).update({
      title: "Tampered Title",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    projectsCol.doc(PROJECT_DOC_ID).update({
      createdAtMillis: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner can delete own project
  await assertSucceeds(projectsCol.doc(PROJECT_DOC_ID).delete());
});

// --- 4. QUIZ ATTEMPTS SUBCOLLECTION (IMMUTABILITY & BOUNDS) ---

test("Quiz attempts enforce bounds, immutability on update, and owner-scoped list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const attemptsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quizAttempts");

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Valid quiz attempt create succeeds
  await assertSucceeds(
    attemptsCol.doc(ATTEMPT_DOC_ID).set(validQuizAttemptPayload(ALICE_UID))
  );

  // List query succeeds
  await assertSucceeds(attemptsCol.orderBy("completedAtMillis", "desc").get());

  // Score > totalQuestions rejected
  await assertFails(
    attemptsCol.doc("attempt-bad-score").set({
      ...validQuizAttemptPayload(ALICE_UID),
      score: 7,
      totalQuestions: 5,
    })
  );

  // Updating an immutable quiz attempt is forbidden
  await assertFails(
    attemptsCol.doc(ATTEMPT_DOC_ID).update({
      score: 5,
    })
  );
});
