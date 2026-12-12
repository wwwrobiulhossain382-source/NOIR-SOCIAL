# Noir Social — Official API Approval & Platform Policy Checklist

Noir Social strictly enforces real capability boundaries. Features remain locked with explicit remediation guidance until the corresponding platform scopes and developer reviews are approved.

---

## 1. TikTok Official APIs (`developers.tiktok.com`)

| Scope / Product | Review Required? | Purpose in Noir Social | Unaudited Sandbox vs. Production Behavior |
|---|---|---|---|
| `user.info.basic` | Standard Login Kit | Avatar, display name, `open_id` | Works for Sandbox test users immediately; requires Login Kit approval for public users. |
| `user.info.stats` | App Review | Follower, following, likes, video counts | Gated behind review; missing scope disables stats sync. |
| `video.list` | App Review | Owned public videos, thumbnails, share URLs | Lists only authorized user's own videos. |
| `video.upload` | Content Posting Audit | Upload drafts to TikTok Creator Inbox | Unaudited apps are restricted to private/draft self-only mode. |
| `video.publish` | Content Posting Audit | Direct Post with privacy/duet/stitch/comment controls | **Requires TikTok Content Posting API Audit** for public visibility. |
| `video.manage` | Restricted Review | Post management | Disabled by default unless explicitly granted to your TikTok app. |
| **TikTok Direct Messages / For You Feed / Auto-Like** | **Not Supported** | N/A | **Officially unavailable** via general TikTok APIs; permanently disabled in Noir Social. |

---

## 2. Meta Instagram API with Instagram Login (`developers.facebook.com`)

> **Account Requirement:** Instagram **Personal** accounts are unsupported by official publishing, insights, comment moderation, and messaging APIs. Noir Social detects Personal accounts and guides users to switch to a **Business** or **Creator** Professional account.

| Scope | Verification / Review Required? | Purpose in Noir Social |
|---|---|---|
| `instagram_business_basic` | Meta App Review + Business Verification | Profile identity, follower count, owned media list |
| `instagram_business_content_publish` | Meta App Review + Business Verification | Photo, Video, Carousel & Reels publishing |
| `instagram_business_manage_comments` | Meta App Review + Business Verification | Fetch comments on owned media & post replies |
| `instagram_business_manage_messages` | Meta App Review + Business Verification + Advanced Access | Unified Inbox threads & replies |
| `instagram_business_manage_insights` | Meta App Review + Business Verification | Reach, views, impressions & engagement metrics |

---

## 3. Google Play Policy Compliance

- **Photo Selection:** Uses zero-permission Android Photo Picker (`PickVisualMedia`); does **not** declare `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE`.
- **Credential Hygiene:** Never embeds `TIKTOK_CLIENT_SECRET` or `INSTAGRAM_APP_SECRET` in `BuildConfig` or Kotlin sources.
- **No Unofficial Automation:** Zero WebView credential harvesting, scraping, or unauthorized private API calls.
