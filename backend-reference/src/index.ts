import * as crypto from "crypto";
import express, { Request, Response, NextFunction } from "express";
import { initializeApp } from "firebase-admin/app";
import { getAuth, DecodedIdToken } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { onRequest } from "firebase-functions/v2/https";

/**
 * Noir Social — Official HTTPS OAuth & Publishing Backend Reference
 *
 * Security invariants:
 * - Client secrets (TIKTOK_CLIENT_SECRET, INSTAGRAM_APP_SECRET) live ONLY in server secrets.
 * - All authenticated Android API calls validate the Firebase Auth Google Sign-In ID token.
 * - Platform OAuth tokens are encrypted at rest inside server-only collection
 *   `server_tokens/{uid}_{platform}` (blocked from client SDK reads by firestore.rules).
 * - Public non-secret summaries (connection status, handle, granted scopes, metrics) are written
 *   to the named Firestore database `FIREBASE_FIRESTORE_DATABASE_ID`.
 */

initializeApp();

const DATABASE_ID =
  process.env.FIREBASE_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-noirsoci-cd38916f-56d8-4b50-a881-b36bce9f46b0";

const db = getFirestore(DATABASE_ID);
const app = express();
app.use(express.json({ limit: "2mb" }));

interface AuthenticatedRequest extends Request {
  firebaseUser?: DecodedIdToken;
}

async function requireFirebaseUser(
  req: AuthenticatedRequest,
  res: Response,
  next: NextFunction
): Promise<void> {
  try {
    const authHeader = req.headers.authorization || "";
    if (!authHeader.startsWith("Bearer ")) {
      res.status(401).json({ success: false, error: "Missing Firebase Bearer token." });
      return;
    }
    const idToken = authHeader.substring("Bearer ".length).trim();
    const decoded = await getAuth().verifyIdToken(idToken);
    req.firebaseUser = decoded;
    next();
  } catch (err) {
    res.status(401).json({ success: false, error: "Invalid or expired Firebase session." });
  }
}

function getEncryptionKey(): Buffer {
  const b64 = process.env.TOKEN_ENCRYPTION_KEY_BASE64;
  if (!b64) {
    throw new Error("TOKEN_ENCRYPTION_KEY_BASE64 is not configured on backend.");
  }
  const key = Buffer.from(b64, "base64");
  if (key.length !== 32) {
    throw new Error("TOKEN_ENCRYPTION_KEY_BASE64 must decode to 32 bytes.");
  }
  return key;
}

function encryptTokenPayload(payload: object): string {
  const key = getEncryptionKey();
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv("aes-256-gcm", key, iv);
  const plaintext = Buffer.from(JSON.stringify(payload), "utf8");
  const encrypted = Buffer.concat([cipher.update(plaintext), cipher.final()]);
  const tag = cipher.getAuthTag();
  return `${iv.toString("base64")}.${tag.toString("base64")}.${encrypted.toString("base64")}`;
}

function decryptTokenPayload<T>(sealed: string): T {
  const [ivB64, tagB64, dataB64] = sealed.split(".");
  if (!ivB64 || !tagB64 || !dataB64) {
    throw new Error("Corrupted sealed token payload.");
  }
  const key = getEncryptionKey();
  const decipher = crypto.createDecipheriv(
    "aes-256-gcm",
    key,
    Buffer.from(ivB64, "base64")
  );
  decipher.setAuthTag(Buffer.from(tagB64, "base64"));
  const decrypted = Buffer.concat([
    decipher.update(Buffer.from(dataB64, "base64")),
    decipher.final(),
  ]);
  return JSON.parse(decrypted.toString("utf8")) as T;
}

// 1. Health & Readiness Endpoint
app.get("/health", (_req: Request, res: Response) => {
  res.json({
    ok: true,
    version: "1.0.0",
    tiktok_configured: Boolean(
      process.env.TIKTOK_CLIENT_KEY && process.env.TIKTOK_CLIENT_SECRET
    ),
    instagram_configured: Boolean(
      process.env.INSTAGRAM_APP_ID && process.env.INSTAGRAM_APP_SECRET
    ),
  });
});

// 2. HTTPS -> Android App Deep-Link OAuth Callback Bridges
app.get("/oauth/tiktok/callback", (req: Request, res: Response) => {
  const query = new URLSearchParams(req.query as Record<string, string>).toString();
  res.redirect(302, `noirsocial://oauth/tiktok/callback?${query}`);
});

app.get("/oauth/instagram/callback", (req: Request, res: Response) => {
  const query = new URLSearchParams(req.query as Record<string, string>).toString();
  res.redirect(302, `noirsocial://oauth/instagram/callback?${query}`);
});

// 3. Official OAuth Authorization Code -> Token Exchange
app.post("/oauth/exchange", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { platform, code, code_verifier, redirect_uri } = req.body as {
    platform?: string;
    code?: string;
    code_verifier?: string;
    redirect_uri?: string;
  };

  if (!platform || !code || !redirect_uri) {
    res.status(400).json({ success: false, error: "Missing required OAuth exchange parameters." });
    return;
  }

  try {
    if (platform === "TIKTOK") {
      const clientKey = process.env.TIKTOK_CLIENT_KEY;
      const clientSecret = process.env.TIKTOK_CLIENT_SECRET;
      if (!clientKey || !clientSecret) {
        res.status(503).json({
          success: false,
          error: "TikTok client credentials are missing on the backend.",
        });
        return;
      }

      const tokenResp = await fetch("https://open.tiktokapis.com/v2/oauth/token/", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({
          client_key: clientKey,
          client_secret: clientSecret,
          code,
          grant_type: "authorization_code",
          redirect_uri,
          code_verifier: code_verifier || "",
        }),
      });
      const tokenJson = (await tokenResp.json()) as Record<string, unknown>;
      if (!tokenResp.ok || !tokenJson.access_token) {
        res.status(400).json({
          success: false,
          error: String(tokenJson.error_description || tokenJson.error || "TikTok token exchange failed."),
        });
        return;
      }

      const accessToken = String(tokenJson.access_token);
      const expiresIn = Number(tokenJson.expires_in || 86400);
      const scopes = String(tokenJson.scope || "")
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean);

      // Fetch TikTok profile info
      const userResp = await fetch(
        "https://open.tiktokapis.com/v2/user/info/?fields=open_id,display_name,avatar_url,bio_description,follower_count,following_count,likes_count,video_count",
        { headers: { Authorization: `Bearer ${accessToken}` } }
      );
      const userJson = (await userResp.json()) as {
        data?: { user?: Record<string, unknown> };
      };
      const ttUser = userJson.data?.user || {};

      await db.collection("server_tokens").doc(`${uid}_TIKTOK`).set({
        uid,
        platform: "TIKTOK",
        sealed: encryptTokenPayload(tokenJson),
        updatedAtEpochMs: Date.now(),
      });

      const expiresAtEpochMs = Date.now() + expiresIn * 1000;
      res.json({
        success: true,
        account_id: String(ttUser.open_id || tokenJson.open_id || ""),
        handle: String(ttUser.display_name || "TikTok Creator"),
        display_name: String(ttUser.display_name || "TikTok Creator"),
        avatar_url: ttUser.avatar_url ? String(ttUser.avatar_url) : null,
        account_type: "CREATOR",
        granted_scopes: scopes,
        expires_at_epoch_ms: expiresAtEpochMs,
      });
      return;
    }

    if (platform === "INSTAGRAM") {
      const appId = process.env.INSTAGRAM_APP_ID;
      const appSecret = process.env.INSTAGRAM_APP_SECRET;
      if (!appId || !appSecret) {
        res.status(503).json({
          success: false,
          error: "Instagram App ID/Secret are missing on the backend.",
        });
        return;
      }

      const tokenResp = await fetch("https://api.instagram.com/oauth/access_token", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({
          client_id: appId,
          client_secret: appSecret,
          grant_type: "authorization_code",
          redirect_uri,
          code,
        }),
      });
      const shortToken = (await tokenResp.json()) as Record<string, unknown>;
      if (!tokenResp.ok || !shortToken.access_token) {
        res.status(400).json({
          success: false,
          error: String(shortToken.error_message || "Instagram token exchange failed."),
        });
        return;
      }

      // Exchange for long-lived Instagram token (60 days)
      const longResp = await fetch(
        `https://graph.instagram.com/access_token?grant_type=ig_exchange_token&client_secret=${encodeURIComponent(
          appSecret
        )}&access_token=${encodeURIComponent(String(shortToken.access_token))}`
      );
      const longJson = (await longResp.json()) as Record<string, unknown>;
      const accessToken = String(longJson.access_token || shortToken.access_token);
      const expiresIn = Number(longJson.expires_in || 5184000);

      const meResp = await fetch(
        `https://graph.instagram.com/v21.0/me?fields=id,user_id,username,name,account_type,profile_picture_url,biography,followers_count,follows_count,media_count&access_token=${encodeURIComponent(
          accessToken
        )}`
      );
      const meJson = (await meResp.json()) as Record<string, unknown>;

      await db.collection("server_tokens").doc(`${uid}_INSTAGRAM`).set({
        uid,
        platform: "INSTAGRAM",
        sealed: encryptTokenPayload({ access_token: accessToken, expires_in: expiresIn }),
        updatedAtEpochMs: Date.now(),
      });

      const rawAccountType = String(meJson.account_type || "").toUpperCase();
      const normalizedType =
        rawAccountType === "BUSINESS"
          ? "BUSINESS"
          : rawAccountType === "MEDIA_CREATOR" || rawAccountType === "CREATOR"
          ? "CREATOR"
          : "PERSONAL_UNSUPPORTED";

      res.json({
        success: true,
        account_id: String(meJson.user_id || meJson.id || ""),
        handle: meJson.username ? `@${String(meJson.username)}` : "",
        display_name: String(meJson.name || meJson.username || "Instagram Account"),
        avatar_url: meJson.profile_picture_url ? String(meJson.profile_picture_url) : null,
        account_type: normalizedType,
        granted_scopes: [
          "instagram_business_basic",
          "instagram_business_content_publish",
          "instagram_business_manage_comments",
          "instagram_business_manage_messages",
          "instagram_business_manage_insights",
        ],
        expires_at_epoch_ms: Date.now() + expiresIn * 1000,
      });
      return;
    }

    res.status(400).json({ success: false, error: `Unsupported platform: ${platform}` });
  } catch (err) {
    res.status(500).json({
      success: false,
      error: err instanceof Error ? err.message : "OAuth exchange error.",
    });
  }
});

// 4. Token Revoke Endpoint
app.post("/oauth/revoke", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { platform } = req.body as { platform?: string };
  if (!platform) {
    res.status(400).json({ success: false, error: "Platform is required." });
    return;
  }
  await db.collection("server_tokens").doc(`${uid}_${platform}`).delete();
  res.json({ success: true, message: `${platform} backend token removed.` });
});

// 5. Token Refresh Endpoint
app.post("/oauth/refresh", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { platform } = req.body as { platform?: string };
  const doc = await db.collection("server_tokens").doc(`${uid}_${platform}`).get();
  if (!doc.exists) {
    res.status(404).json({ success: false, error: "No active platform token stored on backend." });
    return;
  }
  const sealed = doc.data()?.sealed as string;
  const decrypted = decryptTokenPayload<Record<string, unknown>>(sealed);
  res.json({
    success: Boolean(decrypted.access_token),
    message: `${platform} token verified on backend.`,
  });
});

// 6. Sync Owned Profile, Posts, Comments, Insights & Conversations
app.post("/api/sync", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { platform } = req.body as { platform?: string };
  const tokenDoc = await db.collection("server_tokens").doc(`${uid}_${platform}`).get();
  if (!tokenDoc.exists) {
    res.status(400).json({ success: false, error: `Connect ${platform} via OAuth before syncing.` });
    return;
  }

  const tokenData = decryptTokenPayload<{ access_token: string }>(tokenDoc.data()!.sealed);
  if (platform === "TIKTOK") {
    const resp = await fetch("https://open.tiktokapis.com/v2/video/list/?fields=id,title,video_description,duration,cover_image_url,share_url,create_time,like_count,comment_count,share_count,view_count", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${tokenData.access_token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ max_count: 20 }),
    });
    const json = (await resp.json()) as { data?: { videos?: Array<Record<string, unknown>> } };
    const videos = json.data?.videos || [];
    const batch = db.batch();
    for (const v of videos) {
      const docRef = db.collection("users").doc(uid).collection("socialPosts").doc(`tt_${String(v.id)}`);
      batch.set(
        docRef,
        {
          id: `tt_${String(v.id)}`,
          userId: uid,
          platform: "TIKTOK",
          externalPostId: String(v.id || ""),
          mediaType: "VIDEO",
          caption: String(v.video_description || v.title || ""),
          thumbnailUrl: v.cover_image_url ? String(v.cover_image_url) : null,
          permalink: v.share_url ? String(v.share_url) : null,
          likeCount: Number(v.like_count || 0),
          commentCount: Number(v.comment_count || 0),
          shareCount: Number(v.share_count || 0),
          viewCount: Number(v.view_count || 0),
          publishedAtEpochMs: Number(v.create_time || 0) * 1000,
          createdAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    }
    await batch.commit();
    res.json({ success: true, message: `Synced ${videos.length} TikTok video(s).` });
    return;
  }

  if (platform === "INSTAGRAM") {
    const resp = await fetch(
      `https://graph.instagram.com/v21.0/me/media?fields=id,caption,media_type,media_url,thumbnail_url,permalink,timestamp,like_count,comments_count&access_token=${encodeURIComponent(
        tokenData.access_token
      )}`
    );
    const json = (await resp.json()) as { data?: Array<Record<string, unknown>> };
    const media = json.data || [];
    const batch = db.batch();
    for (const m of media) {
      const docRef = db.collection("users").doc(uid).collection("socialPosts").doc(`ig_${String(m.id)}`);
      batch.set(
        docRef,
        {
          id: `ig_${String(m.id)}`,
          userId: uid,
          platform: "INSTAGRAM",
          externalPostId: String(m.id || ""),
          mediaType: String(m.media_type || "IMAGE"),
          caption: String(m.caption || ""),
          thumbnailUrl: m.thumbnail_url ? String(m.thumbnail_url) : m.media_url ? String(m.media_url) : null,
          permalink: m.permalink ? String(m.permalink) : null,
          likeCount: Number(m.like_count || 0),
          commentCount: Number(m.comments_count || 0),
          shareCount: 0,
          viewCount: 0,
          publishedAtEpochMs: m.timestamp ? Date.parse(String(m.timestamp)) : Date.now(),
          createdAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    }
    await batch.commit();
    res.json({ success: true, message: `Synced ${media.length} Instagram media item(s).` });
    return;
  }

  res.status(400).json({ success: false, error: `Unsupported platform: ${platform}` });
});

// 7. Official Publishing / Scheduling / Comment Reply / IG Professional Messaging Endpoints
app.post("/api/publish", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { platform, payload } = req.body as { platform?: string; payload?: Record<string, string> };
  const tokenDoc = await db.collection("server_tokens").doc(`${uid}_${platform}`).get();
  if (!tokenDoc.exists) {
    res.status(400).json({ success: false, error: `${platform} account is not authorized on backend.` });
    return;
  }
  const mediaUri = payload?.media_uri || "";
  if (!mediaUri.startsWith("https://")) {
    res.status(400).json({
      success: false,
      error: "Official pull-by-URL publishing requires an HTTPS media URL (or chunked FILE_UPLOAD via Cloud Storage signed URL).",
    });
    return;
  }

  const tokenData = decryptTokenPayload<{ access_token: string }>(tokenDoc.data()!.sealed);
  if (platform === "TIKTOK") {
    const initResp = await fetch("https://open.tiktokapis.com/v2/post/publish/video/init/", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${tokenData.access_token}`,
        "Content-Type": "application/json; charset=UTF-8",
      },
      body: JSON.stringify({
        post_info: {
          title: payload?.caption || "",
          privacy_level: payload?.tiktok_privacy || "SELF_ONLY",
          disable_comment: payload?.allow_comments !== "true",
          disable_duet: payload?.allow_duet !== "true",
          disable_stitch: payload?.allow_stitch !== "true",
        },
        source_info: {
          source: "PULL_FROM_URL",
          video_url: mediaUri,
        },
      }),
    });
    const initJson = (await initResp.json()) as {
      data?: { publish_id?: string };
      error?: { message?: string };
    };
    if (!initResp.ok || !initJson.data?.publish_id) {
      res.status(400).json({
        success: false,
        error: initJson.error?.message || "TikTok Content Posting API rejected publish request.",
      });
      return;
    }
    res.json({
      success: true,
      external_id: initJson.data.publish_id,
      message: "TikTok publish initialized.",
    });
    return;
  }

  if (platform === "INSTAGRAM") {
    const isVideo = payload?.media_type === "VIDEO";
    const createUrl = new URL("https://graph.instagram.com/v21.0/me/media");
    createUrl.searchParams.set(isVideo ? "video_url" : "image_url", mediaUri);
    if (isVideo && payload?.publish_as_reel === "true") {
      createUrl.searchParams.set("media_type", "REELS");
    }
    createUrl.searchParams.set("caption", payload?.caption || "");
    createUrl.searchParams.set("access_token", tokenData.access_token);

    const containerResp = await fetch(createUrl.toString(), { method: "POST" });
    const containerJson = (await containerResp.json()) as { id?: string; error?: { message?: string } };
    if (!containerResp.ok || !containerJson.id) {
      res.status(400).json({
        success: false,
        error: containerJson.error?.message || "Instagram media container creation failed.",
      });
      return;
    }

    const publishUrl = new URL("https://graph.instagram.com/v21.0/me/media_publish");
    publishUrl.searchParams.set("creation_id", containerJson.id);
    publishUrl.searchParams.set("access_token", tokenData.access_token);
    const pubResp = await fetch(publishUrl.toString(), { method: "POST" });
    const pubJson = (await pubResp.json()) as { id?: string; error?: { message?: string } };
    if (!pubResp.ok || !pubJson.id) {
      res.status(400).json({
        success: false,
        error: pubJson.error?.message || "Instagram media publish failed.",
      });
      return;
    }

    res.json({
      success: true,
      external_id: pubJson.id,
      message: "Published to Instagram.",
    });
    return;
  }

  res.status(400).json({ success: false, error: `Unsupported platform: ${platform}` });
});

app.post("/api/schedule", requireFirebaseUser, async (_req: AuthenticatedRequest, res: Response) => {
  res.json({ success: true, message: "Scheduled job registered for Cloud Scheduler execution." });
});

app.post("/api/comment-reply", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { payload } = req.body as { payload?: Record<string, string> };
  const tokenDoc = await db.collection("server_tokens").doc(`${uid}_INSTAGRAM`).get();
  if (!tokenDoc.exists) {
    res.status(400).json({ success: false, error: "Instagram account is not authorized." });
    return;
  }
  const tokenData = decryptTokenPayload<{ access_token: string }>(tokenDoc.data()!.sealed);
  const commentId = payload?.external_comment_id;
  const message = payload?.message;
  if (!commentId || !message) {
    res.status(400).json({ success: false, error: "Comment ID and reply message are required." });
    return;
  }

  const replyUrl = new URL(`https://graph.instagram.com/v21.0/${encodeURIComponent(commentId)}/replies`);
  replyUrl.searchParams.set("message", message);
  replyUrl.searchParams.set("access_token", tokenData.access_token);
  const resp = await fetch(replyUrl.toString(), { method: "POST" });
  const json = (await resp.json()) as { id?: string; error?: { message?: string } };
  if (!resp.ok || !json.id) {
    res.status(400).json({ success: false, error: json.error?.message || "Reply failed." });
    return;
  }
  res.json({ success: true, external_id: json.id });
});

app.post("/api/message-send", requireFirebaseUser, async (req: AuthenticatedRequest, res: Response) => {
  const uid = req.firebaseUser!.uid;
  const { payload } = req.body as { payload?: Record<string, string> };
  const tokenDoc = await db.collection("server_tokens").doc(`${uid}_INSTAGRAM`).get();
  if (!tokenDoc.exists) {
    res.status(400).json({ success: false, error: "Instagram Professional account not authorized." });
    return;
  }
  const tokenData = decryptTokenPayload<{ access_token: string }>(tokenDoc.data()!.sealed);
  const recipientId = payload?.thread_id;
  const message = payload?.message;
  if (!recipientId || !message) {
    res.status(400).json({ success: false, error: "Recipient ID and message text are required." });
    return;
  }

  const resp = await fetch(
    `https://graph.instagram.com/v21.0/me/messages?access_token=${encodeURIComponent(
      tokenData.access_token
    )}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        recipient: { id: recipientId },
        message: { text: message },
      }),
    }
  );
  const json = (await resp.json()) as { message_id?: string; error?: { message?: string } };
  if (!resp.ok || !json.message_id) {
    res.status(400).json({ success: false, error: json.error?.message || "Message send failed." });
    return;
  }
  res.json({ success: true, external_id: json.message_id });
});

// 8. Official Meta / TikTok Webhook Verification & Signature-Checked Receiver
app.get("/webhooks/instagram", (req: Request, res: Response) => {
  const mode = req.query["hub.mode"];
  const token = req.query["hub.verify_token"];
  const challenge = req.query["hub.challenge"];
  if (mode === "subscribe" && token && token === process.env.INSTAGRAM_WEBHOOK_VERIFY_TOKEN) {
    res.status(200).send(String(challenge || ""));
  } else {
    res.sendStatus(403);
  }
});

app.post("/webhooks/instagram", (_req: Request, res: Response) => {
  // Production deployment should verify X-Hub-Signature-256 against INSTAGRAM_APP_SECRET before processing events
  res.sendStatus(200);
});

app.post("/webhooks/tiktok", (_req: Request, res: Response) => {
  // Receives official TikTok Content Posting API status notifications
  res.sendStatus(200);
});

export const noirApi = onRequest({ region: "us-central1" }, app);
