# Noir Social — End-to-End Setup & Deployment Guide

This guide explains how to connect **Noir Social** to your own Firebase project, official TikTok Developer app, Meta Instagram API app, and secure HTTPS backend so zero client secrets ever ship inside the Android APK.

---

## 1. Architecture & Security Boundary

- **Android App (`com.aistudio.noirsocial.vkmqzp`)**:
  - Authenticates users via **Google Sign-In (Jetpack Credential Manager)** + **Firebase Auth**.
  - Stores user-scoped drafts, media metadata, engagement state, and readiness records in **Cloud Firestore** (named database configured in `app/src/main/res/values/firebase_applet_config.xml`).
  - Launches official **OAuth 2.0 PKCE** flows in the browser using only public identifiers (`TIKTOK_CLIENT_KEY`, `INSTAGRAM_APP_ID`).
  - Never stores `TIKTOK_CLIENT_SECRET`, `INSTAGRAM_APP_SECRET`, or platform refresh tokens in the APK.
- **HTTPS Backend (`/backend-reference`)**:
  - Exchanges authorization codes for access/refresh tokens using server-side secrets.
  - Encrypts tokens with AES-256-GCM inside the server-only `server_tokens` Firestore collection.
  - Executes authorized Content Posting API uploads, comment replies, Instagram Professional Messaging replies, and webhooks.

---

## 2. Deploy the HTTPS Backend Reference

1. Navigate to `/backend-reference` and install dependencies:
   ```bash
   npm install
   npm run build
   ```
2. Set server-side secrets (via Firebase Secret Manager or Cloud Run):
   - `TIKTOK_CLIENT_KEY`
   - `TIKTOK_CLIENT_SECRET`
   - `INSTAGRAM_APP_ID`
   - `INSTAGRAM_APP_SECRET`
   - `INSTAGRAM_WEBHOOK_VERIFY_TOKEN`
   - `TOKEN_ENCRYPTION_KEY_BASE64` (generate with `openssl rand -base64 32`)
   - `FIREBASE_FIRESTORE_DATABASE_ID` (`ai-studio-android-noirsoci-cd38916f-56d8-4b50-a881-b36bce9f46b0`)
3. Deploy:
   ```bash
   firebase deploy --only functions
   ```
4. Copy the resulting HTTPS base URL (e.g., `https://us-central1-<project-id>.cloudfunctions.net/noirApi`) and paste it into **Profile -> Guided API Setup -> HTTPS Backend URL**, then tap **Verify Backend Health**.

---

## 3. Configure TikTok Developer Portal

1. Sign in at `https://developers.tiktok.com/` and create an app.
2. Add products: **Login Kit** and **Content Posting API**.
3. Under **Login Kit -> Redirect URI**, register both:
   - `noirsocial://oauth/tiktok/callback`
   - `https://<your-backend-host>/oauth/tiktok/callback`
4. Request scopes in your app configuration:
   - `user.info.basic`
   - `user.info.stats`
   - `video.list`
   - `video.upload`
   - `video.publish`
5. Paste the public **Client Key** into **Profile -> Guided API Setup -> TikTok Client Key** (or `TIKTOK_CLIENT_KEY` in AI Studio Secrets / `.env` at build time).

---

## 4. Configure Meta Instagram API (Instagram Login)

1. Sign in at `https://developers.facebook.com/` and create a Business/Other app.
2. Add the **Instagram** product (**Instagram API with Instagram Login**).
3. Switch your test/creator Instagram account to **Business** or **Creator** (Personal accounts do not support Publishing, Insights, Comment moderation, or Messenger API).
4. Add OAuth Redirect URIs:
   - `noirsocial://oauth/instagram/callback`
   - `https://<your-backend-host>/oauth/instagram/callback`
5. Optional Webhooks:
   - Callback URL: `https://<your-backend-host>/webhooks/instagram`
   - Verify Token: match `INSTAGRAM_WEBHOOK_VERIFY_TOKEN` on the backend.
6. Paste your **Instagram App ID** into **Profile -> Guided API Setup -> Instagram App ID**.

---

## 5. Build & Release Signing

- Debug builds use `debug.keystore` (`debugConfig`).
- For Google Play release APKs/AABs:
  1. Export `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in your CI/build environment.
  2. Add your Play App Signing SHA-1 / SHA-256 certificate fingerprints to Firebase Console -> Project Settings -> Android App.
  3. Run `./gradlew :app:bundleRelease`.
