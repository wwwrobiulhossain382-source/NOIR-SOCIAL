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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated requests are denied across user root and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("drafts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("connected_accounts").doc("tiktok_primary").set({
      userId: ALICE_UID,
      platform: "TIKTOK",
      connectionStatus: "DISCONNECTED",
      handle: "",
      displayName: "TikTok",
      accountType: "CREATOR",
      followerCount: 0,
      followingCount: 0,
      mediaCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserProfile: owner create, partial update, cross-user denial, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      email: "alice@noir.social",
      preferredTheme: "DARK",
      notificationsEnabled: true,
      hapticsEnabled: true,
      analyticsWindowDays: 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTheme: "LIGHT",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      email: "spoof@noir.social",
      preferredTheme: "DARK",
      notificationsEnabled: true,
      hapticsEnabled: true,
      analyticsWindowDays: 30,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});

test("ConnectedAccounts, OAuthTokens, and Permissions: Kotlin-mirrored payloads and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("connected_accounts").doc("tiktok_primary").set({
      userId: ALICE_UID,
      platform: "TIKTOK",
      connectionStatus: "CONFIG_REQUIRED",
      handle: "",
      displayName: "TikTok Account",
      accountType: "CREATOR",
      followerCount: 0,
      followingCount: 0,
      mediaCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject storing @DocumentId `id` field inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("connected_accounts").doc("ig_primary").set({
      id: "ig_primary",
      userId: ALICE_UID,
      platform: "INSTAGRAM",
      connectionStatus: "CONFIG_REQUIRED",
      handle: "",
      displayName: "Instagram",
      accountType: "BUSINESS",
      followerCount: 0,
      followingCount: 0,
      mediaCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("oauth_tokens").doc("tok_tiktok").set({
      userId: ALICE_UID,
      accountId: "tiktok_primary",
      platform: "TIKTOK",
      tokenState: "NOT_AUTHORIZED",
      backendManaged: true,
      refreshSupported: true,
      expiresAtEpochMs: 0,
      scopeSummary: "user.info.basic,video.list,video.publish",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("permissions").doc("perm_tt_publish").set({
      userId: ALICE_UID,
      platform: "TIKTOK",
      scopeName: "video.publish",
      capabilityName: "Direct Video Publishing",
      status: "MISSING",
      requiresAppReview: true,
      requiresBusinessVerification: false,
      rationale: "Required by TikTok Content Posting API for direct publishing.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("permissions").doc("perm_tt_publish").update({
      status: "PENDING_REVIEW",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("permissions").get()
  );
});

test("Drafts, PublishingJobs, PublishingResults, and Terminal State Locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("drafts").doc("draft_1").set({
      userId: ALICE_UID,
      title: "Launch Reel",
      captionTikTok: "Studio drop #noir",
      captionInstagram: "Studio drop #noir #creator",
      hashtags: "#noir #creator",
      targetPlatforms: ["TIKTOK", "INSTAGRAM"],
      mediaType: "VIDEO",
      tiktokPrivacy: "SELF_ONLY",
      allowComments: true,
      allowDuet: true,
      allowStitch: false,
      shareToFeed: true,
      publishAsReel: true,
      status: "DRAFT",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_jobs").doc("job_1").set({
      userId: ALICE_UID,
      draftId: "draft_1",
      idempotencyKey: "idem_draft_1_100",
      targetPlatforms: ["TIKTOK", "INSTAGRAM"],
      overallStatus: "IN_PROGRESS",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_results").doc("res_tt_1").set({
      userId: ALICE_UID,
      jobId: "job_1",
      draftId: "draft_1",
      platform: "TIKTOK",
      status: "PUBLISHED",
      progressPercent: 100,
      externalPostId: "tt_vid_99",
      retryCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Terminal PUBLISHED result cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_results").doc("res_tt_1").update({
      status: "FAILED",
      progressPercent: 0,
      updatedAt: pastDate(500),
    })
  );

  // Complete job then verify terminal COMPLETED job cannot be mutated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_jobs").doc("job_1").update({
      overallStatus: "COMPLETED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_jobs").doc("job_1").update({
      overallStatus: "FAILED",
      updatedAt: pastDate(200),
    })
  );
});

test("Posts, Comments, Conversations, Notifications, Analytics, MediaFiles, and ScheduledPosts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      platform: "INSTAGRAM",
      externalPostId: "ig_12345",
      caption: "Behind the scenes",
      mediaType: "REEL",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      viewCount: 0,
      reachCount: 0,
      metricsAvailable: false,
      syncSource: "official_graph_api",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("com_1").set({
      userId: ALICE_UID,
      platform: "INSTAGRAM",
      externalCommentId: "ig_com_1",
      postExternalId: "ig_12345",
      authorHandle: "@studio_fan",
      text: "Great framing!",
      canReply: true,
      replied: false,
      hidden: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      platform: "INSTAGRAM",
      externalThreadId: "thread_99",
      participantHandle: "@collab",
      participantName: "Studio Collab",
      lastMessagePreview: "Let's collaborate",
      unreadCount: 1,
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      platform: "SYSTEM",
      category: "PERMISSION",
      title: "Configure OAuth Client Keys",
      body: "Add your TikTok Client Key and Instagram App ID to activate OAuth.",
      read: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics_snapshots").doc("snap_1").set({
      userId: ALICE_UID,
      platform: "COMBINED",
      period: "DAILY",
      dateLabel: "2026-12-12",
      followers: 0,
      reach: 0,
      impressions: 0,
      views: 0,
      engagement: 0,
      commentsCount: 0,
      postsCount: 0,
      dataAvailable: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("media_files").doc("media_1").set({
      userId: ALICE_UID,
      localUri: "content://media/picker/0/item/10",
      displayName: "studio_clip.mp4",
      mimeType: "video/mp4",
      mediaType: "VIDEO",
      sizeBytes: 4200000,
      durationMs: 15000,
      width: 1080,
      height: 1920,
      reusedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduled_posts").doc("sched_1").set({
      userId: ALICE_UID,
      draftId: "draft_1",
      platform: "INSTAGRAM",
      caption: "Scheduled drop",
      mediaType: "VIDEO",
      scheduledForEpochMs: Date.now() + 3600000,
      executionMode: "BACKEND_TRIGGER",
      status: "SCHEDULED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List queries succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("media_files").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scheduled_posts").get());
});
