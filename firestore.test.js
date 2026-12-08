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
const ADMIN_EMAIL = "rafaqatalibhutta70@gmail.com";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user can read app_config and public videos, but cannot read users or private videos", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("app_config").doc("ads_config").set({ isEnabled: true });
    await db.collection("app_config").doc("master_remote_config").set({ maintenanceMode: false });
    await db.collection("app_config").doc("bad_words_filter").set({ filterEnabled: true });
    await db.collection("videos").doc("pub_v1").set({
      userId: ALICE_UID,
      videoUrl: "https://example.com/pub.mp4",
      isPrivate: false,
    });
    await db.collection("videos").doc("priv_v1").set({
      userId: ALICE_UID,
      videoUrl: "https://example.com/priv.mp4",
      isPrivate: true,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("app_config").doc("ads_config").get());
  await assertSucceeds(unauthDb.collection("app_config").doc("master_remote_config").get());
  await assertSucceeds(unauthDb.collection("app_config").doc("bad_words_filter").get());
  await assertSucceeds(unauthDb.collection("videos").where("isPrivate", "==", false).get());
  await assertFails(unauthDb.collection("videos").doc("priv_v1").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      name: "Fake",
      username: "fake",
    })
  );
});

test("Owner can create, update privacySettings, earn daily coins, boost, and delete own account data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      name: "Alice",
      displayName: "Alice",
      username: "alice_v",
      isVerified: false,
      coinsBalance: 0,
      followersCount: 0,
      monetizeStatus: "none",
      monetizeBalancePkr: 0,
      monetizeLifetimeEarnedPkr: 0,
      monetizePendingWithdrawPkr: 0,
      verifiedInvitesCount: 0,
      pendingInvitesCount: 0,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      {
        privacySettings: {
          likesPrivacy: "Everyone",
          commentsPrivacy: "Everyone",
          followingListPrivacy: "Only Me",
          followersListPrivacy: "Only Me",
          isPrivateAccount: false,
          defaultVideoPrivacy: "Everyone",
          savedVideosPrivacy: "Only Me",
          activityStatus: true,
          directMessagesPrivacy: "Everyone",
          blockedUserIds: [],
        },
        lastActiveAt: Date.now(),
      },
      { merge: true }
    )
  );

  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      userId: ALICE_UID,
      videoUrl: "https://example.com/v1.mp4",
      isPrivate: false,
      viewsCount: 0,
      views: 0,
      likesCount: 0,
      likes: 0,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({ postsCount: 1 }, { merge: true })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_tasks")
      .doc("2026-12-06")
      .set({
        uploadRewardCount: 1,
        uploadCoinsToday: 50,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({ coinsBalance: 50 }, { merge: true })
  );

  // Cheating +1000 coins at once must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ coinsBalance: 1050 }, { merge: true })
  );

  await assertSucceeds(aliceDb.collection("videos").doc("vid_1").delete());
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_tasks")
      .doc("2026-12-06")
      .delete()
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Video interactions: recordVideoView, toggleLike, toggleSave, addVideoComment, toggleRepost work & prevent self-view", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("videos").doc("vid_social").set({
      userId: ALICE_UID,
      videoUrl: "https://example.com/social.mp4",
      isPrivate: false,
      viewsCount: 0,
      views: 0,
      likesCount: 0,
      likes: 0,
      savesCount: 0,
      commentsCount: 0,
      repostsCount: 0,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner cannot self-increment viewsCount
  await assertFails(
    aliceDb.collection("videos").doc("vid_social").update({ viewsCount: 1, views: 1 })
  );

  // Bob records view atomically with videos/{id}/views/{bob}
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const videoRef = bobDb.collection("videos").doc("vid_social");
      const viewRef = videoRef.collection("views").doc(BOB_UID);
      await tx.get(videoRef);
      tx.set(viewRef, { userId: BOB_UID, videoId: "vid_social", timestamp: Date.now() });
      tx.update(videoRef, { viewsCount: 1, views: 1 });
    })
  );

  // Bob likes, saves, comments, reposts
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const videoRef = bobDb.collection("videos").doc("vid_social");
      tx.set(videoRef.collection("likes").doc(BOB_UID), { userId: BOB_UID, videoId: "vid_social" });
      tx.update(videoRef, { likesCount: 1, likes: 1 });
    })
  );
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const videoRef = bobDb.collection("videos").doc("vid_social");
      tx.set(videoRef.collection("saves").doc(BOB_UID), { userId: BOB_UID, videoId: "vid_social" });
      tx.set(bobDb.collection("saves").doc(`vid_social_${BOB_UID}`), { userId: BOB_UID, videoId: "vid_social" });
      tx.update(videoRef, { savesCount: 1 });
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_social").collection("comments").add({
      videoId: "vid_social",
      userId: BOB_UID,
      username: "bob",
      text: "Great clip!",
      timestamp: Date.now(),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_social").update({ commentsCount: 1 })
  );
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const videoRef = bobDb.collection("videos").doc("vid_social");
      tx.set(videoRef.collection("reposts").doc(BOB_UID), { userId: BOB_UID, videoId: "vid_social" });
      tx.update(videoRef, { repostsCount: 1 });
    })
  );

  // Bob cannot impersonate Alice in a comment
  await assertFails(
    bobDb.collection("videos").doc("vid_social").collection("comments").add({
      videoId: "vid_social",
      userId: ALICE_UID,
      text: "Impersonated",
      timestamp: Date.now(),
    })
  );
});

test("Referral flow: claimInviteCode (pending) + verifyPendingReferralOnPublicUpload promotes inviter atomically", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      name: "Alice",
      inviteCode: "VBZ-ALICE1",
      pendingInvitesCount: 0,
      verifiedInvitesCount: 0,
    });
    await db.collection("users").doc(BOB_UID).set({
      name: "Bob",
      referredByUid: "",
      referredByCode: "",
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Step 1: Bob claims Alice's invite code as pending
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const myRef = bobDb.collection("users").doc(BOB_UID);
      const inviterRef = bobDb.collection("users").doc(ALICE_UID);
      const referralRef = bobDb.collection("referrals").doc(BOB_UID);
      tx.set(myRef, { referredByUid: ALICE_UID, referredByCode: "VBZ-ALICE1" }, { merge: true });
      tx.set(referralRef, {
        inviterUid: ALICE_UID,
        inviteeUid: BOB_UID,
        inviteCode: "VBZ-ALICE1",
        status: "pending",
        createdAt: Date.now(),
        verifiedAt: 0,
      });
      tx.set(inviterRef, { pendingInvitesCount: 1 }, { merge: true });
    })
  );

  // Step 2: Bob posts first public clip -> promotes pending referral to verified
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const referralRef = bobDb.collection("referrals").doc(BOB_UID);
      const inviterRef = bobDb.collection("users").doc(ALICE_UID);
      tx.update(referralRef, { status: "verified", verifiedAt: Date.now() });
      tx.set(inviterRef, { verifiedInvitesCount: 1, pendingInvitesCount: 0 }, { merge: true });
    })
  );

  // Step 3: Alice can observe her referrals query
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("referrals").where("inviterUid", "==", ALICE_UID).get()
  );
});

test("Monetization apply, withdraw, chats, and follow flows align with rules", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      name: "Alice",
      followersCount: 600,
      verifiedInvitesCount: 4,
      monetizeStatus: "none",
      monetizeBalancePkr: 0,
      monetizePendingWithdrawPkr: 0,
    });
    await db.collection("users").doc(BOB_UID).set({
      name: "Bob",
      followersCount: 10,
      followingCount: 0,
      monetizeStatus: "active",
      monetizeBalancePkr: 5000,
      monetizePendingWithdrawPkr: 0,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Apply for monetization (Alice meets 500 followers + 3 invites)
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      tx.set(aliceDb.collection("users").doc(ALICE_UID), { monetizeStatus: "pending", monetizeAppliedAt: Date.now() }, { merge: true });
      tx.set(aliceDb.collection("monetization_requests").doc(ALICE_UID), {
        userId: ALICE_UID,
        followersCount: 600,
        totalLikes: 6000,
        totalViews: 50000,
        verifiedInvitesCount: 4,
        status: "pending",
        timestamp: Date.now(),
      });
    })
  );

  // Bob withdraws 3000 PKR atomically
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      tx.set(
        bobDb.collection("users").doc(BOB_UID),
        { monetizeBalancePkr: 2000, monetizePendingWithdrawPkr: 3000 },
        { merge: true }
      );
      tx.set(bobDb.collection("withdraw_requests").doc("w_1"), {
        userId: BOB_UID,
        amount: 3000,
        method: "EasyPaisa",
        accountInfo: "03001234567",
        accountTitle: "Bob",
        source: "monetization_pkr",
        status: "pending",
        timestamp: Date.now(),
      });
    })
  );

  // Bob follows Alice
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      tx.set(bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID), { userId: ALICE_UID, followerId: BOB_UID });
      tx.set(bobDb.collection("users").doc(ALICE_UID).collection("followers").doc(BOB_UID), { userId: BOB_UID, followerId: BOB_UID });
      tx.update(bobDb.collection("users").doc(BOB_UID), { followingCount: 1 });
      tx.update(bobDb.collection("users").doc(ALICE_UID), { followersCount: 601 });
    })
  );

  // Direct chat + filtered chat query
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set(
      {
        participants: [ALICE_UID, BOB_UID],
        lastMessage: "Salam",
        lastTimestamp: Date.now(),
      },
      { merge: true }
    )
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").add({
      chatId,
      senderUid: ALICE_UID,
      text: "Salam",
      timestamp: Date.now(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").where("participants", "array-contains", ALICE_UID).get()
  );
});

test("User cannot delete or tamper with another user's account, verified stats, or super-admin docs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      name: "Bob",
      isVerified: false,
      coinsBalance: 0,
      followersCount: 0,
    });
    await ctx.firestore().collection("videos").doc("bob_vid").set({
      userId: BOB_UID,
      videoUrl: "https://example.com/bob.mp4",
      isPrivate: false,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(aliceDb.collection("videos").doc("bob_vid").delete());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      name: "Cheater",
      isVerified: true,
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("ads_config").set({ isEnabled: false })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("ads_config").set({ isEnabled: true })
  );
});
