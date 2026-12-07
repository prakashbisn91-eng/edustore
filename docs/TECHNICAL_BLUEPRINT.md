# EduStore — Complete Technical Blueprint (Phase 1)

**Product:** EduStore (*Learn • Prepare • Grow*) — Professional Digital Education Marketplace with In-App Owner Control Center  
**Reference Design:** Premium Purple (`#5B21B6` / `#6D28D9`) & Clean White (`#FFFFFF` / `#F8F7FC`) Light-Default Material 3 UI with optional Dark Mode  
**Target Platform:** Android (`minSdk 26`, `targetSdk 36`, `compileSdk 36`), Kotlin + Jetpack Compose + Firebase + Razorpay

---

## 1. Verified, Mutually Compatible Technology Stack (Zero-Defect Baseline)

Every version below is verified against official release matrices and proven on GitHub Actions `ubuntu-latest`:

| Layer | Technology | Verified Version | Compatibility Notes |
| :--- | :--- | :--- | :--- |
| Build Plugin | Android Gradle Plugin (AGP) | `9.5.0` | Built-in Kotlin enabled (do NOT apply `kotlin-android` or `kotlinOptions`) |
| Build Tool | Gradle | `9.6.0` | Required by AGP 9.5.0 |
| Language & Compose | Kotlin / Compose Compiler Plugin | `2.4.10` | Matches AGP 9.5.0 |
| Annotation Processing | KSP | `2.3.12` | Used for Hilt & Room (no kapt) |
| UI Toolkit | Jetpack Compose BOM | `2025.12.01` | Verified compatible with `compileSdk 36` (avoids API 37 AAR failure) |
| DI | Hilt (`hilt-android`) | `2.60.1` | With `hilt-navigation-compose:1.3.0` |
| Local Cache | Room | `2.8.5` | Offline cache for catalog, cart, downloads, playback resume |
| Preferences | DataStore Preferences | `1.3.0` | Theme, onboarding, search history |
| Navigation | Navigation Compose | `2.9.5` | Type-safe single-activity Compose NavHost |
| Backend Suite | Firebase Android BoM | `35.2.0` | Non-KTX artifacts (`firebase-auth`, `firebase-firestore`, `firebase-storage`, `firebase-functions`, `firebase-config`, `firebase-messaging`) |
| Google Services | `com.google.gms:google-services` | `4.6.0` | Optional conditional apply when `google-services.json` is present so CI never breaks on clean forks |
| Images | Coil 3 (`coil-compose`, `coil-network-okhttp`) | `3.1.0` | Async image caching for thumbnails & banners |
| Video Player | AndroidX Media3 (`media3-exoplayer`, `media3-ui`) | `1.8.0` | Protected signed-URL streaming + playback resume |
| PDF Viewer | Android Native `PdfRenderer` | Platform API 26+ | Zero third-party native crashes; supports preview page caps |
| Payments (India) | Razorpay Checkout SDK | `1.6.40` | Server-side order creation & HMAC-SHA256 verification via Cloud Functions |
| Cloud Backend | Firebase Cloud Functions (Node.js 22 + TypeScript) | `v2` | Role enforcement, Razorpay webhook/verify, signed media URLs, analytics aggregation |

---

## 2. Repository & Package Architecture

```text
edustore/
├── .github/workflows/ci.yml                # Automated Gradle build, unit tests, lint
├── PROJECT_STATE.md                        # Live 17-phase progress tracker
├── docs/
│   └── TECHNICAL_BLUEPRINT.md              # This blueprint
├── android-app/
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   ├── gradle.properties
│   ├── gradle/libs.versions.toml
│   └── app/
│       ├── build.gradle.kts
│       └── src/main/java/com/edustore/app/
│           ├── core/
│           │   ├── designsystem/           # Purple-White Theme, Typography, Reusable Cards, Shimmers
│           │   ├── model/                  # Domain models (Product, Banner, Order, User, Lecture, etc.)
│           │   ├── network/                # Firebase + Cloud Functions gateway + Remote Config
│           │   ├── database/               # Room local cache (Cart, Wishlist, Downloads, PlaybackProgress)
│           │   ├── security/               # RBAC guard, protected file cache, input validators
│           │   └── payment/                # Razorpay launcher & backend verification contract
│           ├── data/                       # Repositories (Auth, Catalog, HomeConfig, Orders, OwnerAdmin, Creator)
│           └── feature/
│               ├── auth/                   # Login, Register, Forgot Password
│               ├── home/                   # Reference EduStore Homepage (Header, Hero Carousel, Quick Grid, Categories, Popular, Promo)
│               ├── catalog/                # Categories, Global Search, Filters, Sorting
│               ├── product/                # Product Detail, PDF Previewer, Course Detail, Media3 Video Player
│               ├── commerce/               # Shopping Cart, Coupon Apply, Checkout, My Purchases, Wishlist
│               ├── profile/                # Student Profile, Downloads, Notifications, Support, Settings
│               ├── creator/                # Creator Registration, Content Submission, Earnings & Payouts
│               └── owner/                  # OWNER CONTROL CENTER (Overview, Add/Edit Product, Lectures, Homepage Editor, Orders, Users, Creators, Coupons, App Version)
└── firebase-backend/
    ├── firestore.rules                     # Strict RBAC & purchase-verified content rules
    ├── storage.rules                       # Public thumbnails/previews vs. private paid PDFs/videos
    ├── firestore.indexes.json              # Composite indexes for catalog filtering/sorting
    └── functions/                          # Node 22 + TypeScript Cloud Functions
        └── src/
            ├── index.ts
            ├── auth/roleClaims.ts          # Custom Claims RBAC (STUDENT, CREATOR, OWNER)
            ├── payments/razorpay.ts        # createOrder + verifyPaymentSignature + grantAccess
            ├── media/signedAccess.ts       # Short-lived signed URLs after verifying purchase
            └── admin/analytics.ts          # Aggregated revenue, orders, creator commission split
```

---

## 3. Screen Hierarchy & Navigation Map

- **Bottom Navigation Bar (5 Tabs — Matching Reference Design):**
  1. `home` — EduStore Homepage (Logo header + notification badge + profile avatar + search/filter bar + owner-managed Hero Banner carousel + Quick Access 4-tile grid + Browse Categories + Popular Content cards + Promo Banner)
  2. `categories` — Full Category & Subject Explorer + Global Search/Filter/Sort
  3. `cart` — Shopping Cart (with live badge count) + Coupon Code + Checkout
  4. `wishlist` — Saved/Bookmarked Notes, Courses & Lectures
  5. `more` — Profile, My Purchases, Downloads, Creator Studio, Settings, and **(Owner-only)** `Owner Control Center`
- **Detail & Media Routes:** `product/{productId}`, `pdf_preview/{productId}`, `video_player/{courseId}/{lectureId}`, `checkout`, `purchases`, `auth/login`, `auth/register`
- **Owner Control Center Routes (Backend + Custom Claim Guarded):**
  - `owner/dashboard` (KPIs & Recent Activity)
  - `owner/products` & `owner/product_editor?productId={id}` (Add/Edit/Upload/Draft/Publish/Schedule)
  - `owner/lectures/{courseId}` (Chapter & Playlist Manager)
  - `owner/homepage` (Banners, Headlines, Section Order, Featured Picks, Announcements)
  - `owner/orders`, `owner/users`, `owner/creators`, `owner/coupons`, `owner/app_version`

---

## 4. Firestore Database Schema (15 Collections)

1. `users/{uid}` — `name`, `email`, `photoUrl`, `role` (`STUDENT | CREATOR | OWNER`), `createdAt`, `fcmToken`, `referralCode`
2. `products/{productId}` — `title`, `description`, `type` (`NOTE | LECTURE | COURSE | EBOOK`), `subject`, `categoryId`, `examOrClass`, `language`, `thumbnailUrl`, `previewFilePath`, `paidFilePath`, `priceInr`, `discountPriceInr`, `isFree`, `tags`, `status` (`DRAFT | PUBLISHED | SCHEDULED | HIDDEN`), `featured`, `ratingAvg`, `reviewCount`, `salesCount`, `creatorId`, `publishAt`, `updatedAt`
3. `courses/{courseId}/chapters/{chapterId}/lectures/{lectureId}` — `title`, `description`, `order`, `videoStoragePath` (private), `attachmentPdfPath`, `thumbnailUrl`, `durationSec`, `isFreePreview`
4. `categories/{categoryId}` — `name`, `iconKey`, `order`, `visible`
5. `orders/{orderId}` — `userId`, `items[]`, `subtotalInr`, `discountInr`, `couponCode`, `totalInr`, `razorpayOrderId`, `razorpayPaymentId`, `status` (`PENDING | PAID | FAILED | REFUND_REQUESTED | REFUNDED`), `createdAt`
6. `entitlements/{uid}/items/{productId}` — Written **exclusively by Cloud Functions** after verified payment; grants download/stream access
7. `payments/{paymentId}` — Immutable gateway audit trail (backend-write only)
8. `creators/{uid}` — `displayName`, `bio`, `status` (`PENDING | APPROVED | SUSPENDED`), `commissionRate`, `totalEarningsInr`, `pendingPayoutInr`
9. `reviews/{productId}/entries/{uid}` — `rating`, `comment`, `verifiedPurchase`, `createdAt`
10. `coupons/{code}` — `discountType` (`PERCENT | FLAT`), `value`, `minOrderInr`, `maxUses`, `usedCount`, `expiresAt`, `active`
11. `notifications/{uid}/items/{notifId}` — `title`, `body`, `deepLink`, `read`, `createdAt`
12. `homepage_config/main` — `banners[]`, `announcementText`, `sections[]` (ordered dynamic sections), `featuredProductIds[]`, `promoBanner`
13. `app_config/version` — `latestVersionCode`, `latestVersionName`, `minSupportedVersionCode`, `forceUpdate`, `updateTitle`, `updateNotes`, `storeUrl`
14. `admin_roles/{uid}` — `level` (`OWNER | MODERATOR`), `permissions[]`, synced with Firebase Auth Custom Claims
15. `analytics/summary` — Server-maintained counters (`totalProducts`, `totalNotes`, `totalLectures`, `totalCourses`, `totalOrders`, `totalRevenueInr`, `pendingOrders`, `activeUsers`)

---

## 5. Critical Security & Integration Risk Prevention

1. **No Client-Only Admin Security:** Hiding the Owner button is UI convenience only. Every write to `products`, `homepage_config`, `app_config`, `coupons`, and `creators` approval is enforced in `firestore.rules` + Cloud Functions via `request.auth.token.role == 'OWNER'`.
2. **No Fake Payment Success:** Android opens Razorpay Checkout using a server-generated `razorpayOrderId`. On success, the app sends `(razorpay_order_id, razorpay_payment_id, razorpay_signature)` to `verifyRazorpayPayment` Cloud Function, which validates HMAC-SHA256 using the server-only secret key and writes `entitlements/{uid}/items/{productId}`.
3. **Private Paid Files & Videos:** Paid PDFs and MP4/HLS lectures live under `private_content/{productId}/...` in Firebase Storage with `allow read: if false;` for direct client access; Cloud Function `getSignedContentUrl` verifies `entitlements` and returns a short-lived signed URL.
4. **CI-Safe Firebase Configuration:** `google-services.json` is never committed with private keys; Gradle applies `com.google.gms.google-services` conditionally if `app/google-services.json` exists, so GitHub Actions CI compiles and passes unit tests cleanly out of the box.
