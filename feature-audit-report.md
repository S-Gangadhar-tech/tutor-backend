# Feature Audit Report — Real vs Dummy / Unimplemented

Audit date: 2026-08-15
Scope: `tutor-backend` (Spring Boot) + `tutor-frontend` (Next.js App Router)

Classification:
- ✅ **Real** — wired end-to-end (UI → API → DB / external service)
- ⚠️ **Simulated** — code path runs, but the effect is fake
- ❌ **Broken** — UI calls an endpoint that does not exist on the backend
- 🎭 **Prototype** — UI only, no backend behind it

---

## ✅ Real & working (end-to-end)

### Authentication & accounts
| Feature | Backend | Frontend |
| :--- | :--- | :--- |
| Register + 6-digit OTP email verification | `AuthController /register`, `/verify-email`, `/resend-otp`, `EmailService` (Brevo API) | `/register`, `/verify-email` |
| Login (JWT access + refresh) | `/login`, `/refresh`, `JwtService`, `JwtAuthenticationFilter` | `/login`, NextAuth Credentials provider |
| Social login (Google, Facebook) | `/social` | NextAuth Google/Facebook providers → backend sync in `signIn` callback |
| Forgot / reset password (emailed link) | `/forgot-password`, `/reset-password` | `/forgot-password`, `/reset-password` |
| Logout / refresh-token revocation | `/logout`, `RefreshTokenRepository` | `use-auth`, axios interceptor |
| Role selection after signup | `PATCH /auth/onboarding` | `/onboarding` |
| Role-based route protection | `SecurityConfig`, `@PreAuthorize` | `middleware.ts`, `/unauthorized` |
| Rate limiting | `RateLimitInterceptor`, `RateLimitingService` | — |
| Admin account auto-bootstrap on first start | `AdminBootstrapService` | — |

### Tutor verification pipeline (fully functional)
Onboarding form + profile image upload to S3 → admin allocates interview slots → tutor books a slot → admin verifies or rejects. Email notifications sent at each stage.

- Backend: `TutorVerificationController` (`/tutor/onboarding`, `/tutor/available-slots`, `/tutor/book-slot`, `/admin/tutors`, `/admin/tutor/allocate-slots`, `/admin/tutor/{id}/verify`, `/admin/tutor/{id}/reject`), `TutorVerificationService`, `VerificationSlot`, `S3Service`
- Frontend: `/tutor/verification` (form + review), `/admin/tutor-applications`, `/admin/tutors`, `/admin/tutors/[status]` with detail drawer and allocate-slots modal

### Marketplace
- Tutor listing with pagination and text/subject search — `GET /api/v1/tutors` (`TutorMarketplaceService`, JPA `Specification`)
- Tutor detail page — `GET /api/v1/tutors/{id}` → `/tutors/[id]`
- Tutor's own profile view/update incl. multipart image upload — `GET/PUT /api/v1/tutors/profile` → `/tutor/profile`
- Student search page — `/student/search-tutors`

### Booking & monthly contracts
- Tutor weekly availability template — `GET/PUT /booking/tutor/availability` → Schedule → Availability tab
- Student-facing availability engine with tutor/student collision detection — `GET /booking/student/tutors/{id}/availability-status`
- Monthly contract creation with pricing (sessions/week × 4 × hourly rate) — `POST /booking/student/contracts/create-order`
- Contract activation after payment verification — `POST /booking/student/contracts/verify`
- Contract listing — `GET /booking/student/contracts` (`/student/billing`, `/student/my-bookings`), `GET /booking/tutor/contracts` (`/tutor/my-students`)
- Tutor earnings computed from contracts — `GET /booking/tutor/earnings` → `/tutor/earnings`, `/tutor/dashboard`

### Messaging
Send / chat history / conversation list / mark-as-read, real DB persistence — `MessageController`, `MessageService`, `Message` entity → `/student/messages`, `/tutor/messages`.
Note: near-real-time via **5-second `refetchInterval` polling**; there is no WebSocket/SSE.

### Other working features
- Saved tutors (save / unsave / list / status) — `SavedTutorController` → `/student/saved-tutors`
- Tutor resources: upload to S3, list, delete (with S3 cleanup) — `TutorResourceController` → `/tutor/resources`
- Reviews **read** path — `GET /reviews/tutor/{id}` → `/tutor/reviews`, tutor dashboard, tutor detail page
- Admin: user list, block/unblock, activity log — `AdminController` → `/admin/users`
- Admin: transactions list + stats — `AdminTransactionController` → `/admin/transactions`, `/admin/dashboard`
- Admin: platform settings persisted to DB — `AdminSettingsController` → `/admin/settings`
- User settings (first/last name only) — `PUT /users/settings`
- Flyway migrations V1–V15, full JPA schema

---

## ⚠️ Simulated (runs, but fake)

### Payments — the biggest gap
- `application.properties`: `app.payment.provider=${PAYMENT_PROVIDER:dummy}` and `.env` sets **no** `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET`, so the active bean is **`DummyPaymentServiceImpl`**.
- `DummyPaymentServiceImpl.createOrder()` returns `DUMMY_ORDER_…` + `keyId: "dummy_key"`; `verifyPayment()` **always returns true**.
- `components/shared/booking-modal.tsx` never opens a Razorpay checkout — it calls `create-order`, then immediately calls `verifyPayment` with client-generated `pay_simulated_<random>` and `"simulated_signature"`. UI shows a "Demo Payment Mode" banner: *"Razorpay integration coming soon."*
- `RazorpayPaymentServiceImpl` is fully written (order creation + signature verification) but is `@ConditionalOnProperty(havingValue = "razorpay")`, has no keys, and no frontend checkout integration.
- **Consequence:** any student can activate a paid contract for free; earnings, revenue, and transaction figures shown to tutors and admins are derived from these fake payments.

### S3 fallback
`S3Service` silently returns `/placeholder-avatar.png` or `/placeholder-resource.pdf` when the S3 client isn't configured, so uploads appear to succeed while storing nothing. (AWS keys *are* present in the current `.env`, so this path is inactive today.)

---

## ❌ Broken — frontend calls endpoints that don't exist (will 404)

| Frontend call | Where used | Backend status |
| :--- | :--- | :--- |
| `GET /api/v1/booking/tutor/slots` | `slots-tab.tsx`, `/tutor/dashboard` | **Missing** |
| `POST /api/v1/booking/tutor/slots/generate` | `slots-tab.tsx` | **Missing** |
| `POST /api/v1/booking/tutor/slots/manual` | `slots-tab.tsx` | **Missing** |
| `DELETE /api/v1/booking/tutor/slots/{id}` | `slots-tab.tsx` | **Missing** |
| `GET /api/v1/booking/tutor/packages` | `packages-tab.tsx` | **Missing** |
| `POST /api/v1/booking/tutor/packages` | `packages-tab.tsx` | **Missing** |
| `PUT /api/v1/booking/tutor/packages/{id}` | `packages-tab.tsx` | **Missing** |
| `DELETE /api/v1/booking/tutor/packages/{id}` | `packages-tab.tsx` | **Missing** |
| `GET /api/v1/booking/student/bookings` | `/student/profile` | **Missing** |

**Effect:** the entire **Schedule → Slots tab** and **Schedule → Packages tab** are non-functional, the tutor dashboard's slot statistics never load, and the student profile's bookings section is dead.

### Review submission contract mismatch
`marketplaceApi.submitReview` posts to `POST /api/v1/reviews/{tutorId}?rating=…&comment=…`, but `ReviewController` exposes `POST /api/v1/reviews` taking a JSON `ReviewRequest` body. The path doesn't match, and **no UI component calls `submitReview` at all** — so students currently have no way to leave a review. Only reading reviews works.

---

## 🎭 Prototype / UI-only (no backend wiring)

### Public site
- `app/(public)/tutors/page.tsx` — renders a hardcoded `MOCK_TUTORS` array of 6 fictional tutors (Dr. Sarah Mitchell, James Wilson, …). The search bar, "Filters" button, category chips, and pagination controls are all decorative. The real marketplace API exists and is unused here.
- `app/(public)/page.tsx` — static marketing landing page.
- `/about`, `/contact`, `/privacy`, `/terms` — 7-line stubs containing only a heading.

### Portal
- `/home` — greeting is real (session), but all four stat cards are hardcoded `"0"` / `"—"`, and the quick-action cards are non-clickable decoration.
- `/tutor/earnings` — **"Withdraw Funds"** button has no handler; payout card shows hardcoded *"Bank of America **** **** 1234"*; **"Update Payout Method"** has no handler.
- `/student/my-bookings` — **"Complete Payment"** button on `PENDING_PAYMENT` contracts has no `onClick`.
- `/student/settings` and `/tutor/settings` — only the Account tab (first/last name) saves. **Payment Methods**, **Notifications**, **Change Password**, **Payouts & Financials**, **Subscription & Billing**, **Security & Privacy** tabs render inputs with no submit logic.
- `/student/search-tutors` — a filter icon/UI is present, but only free-text search is wired.
- `/tutor/reviews` — sort dropdown (Most Recent / Highest / Lowest) is not wired to any sorting logic.
- `TutorResource.sharedWith` is always stored as `0`; there is no resource-sharing feature.

### Backend features with no UI
- `PUT /booking/student/contracts/{id}/cancel`
- `PUT /booking/student/contracts/{id}/refund`
- `PUT /booking/student/contracts/{id}/replace`

### Settings stored but never enforced
- `MAINTENANCE_MODE` — persisted and displayed on the admin dashboard, but no filter/interceptor ever blocks traffic.
- `COMMISSION_RATE` — persisted and editable, but never applied to earnings, payouts, or revenue calculations.

### Missing capability: class delivery
There is **no lesson delivery mechanism**. `meetingLink` / `meetingPassword` exist only on `VerificationSlot` (the admin manually types a link for the tutor interview call). Booked student contracts have no video link, no session join, and no attendance/session tracking.

---

## Priority fix list

1. Wire real Razorpay checkout on the frontend and set `PAYMENT_PROVIDER=razorpay` with real keys — until then every contract is free.
2. Implement (or remove) the missing `/booking/tutor/slots*` and `/booking/tutor/packages*` endpoints; the Schedule page is half-dead.
3. Fix `submitReview` to `POST /api/v1/reviews` with a JSON body and add a review form to the student UI.
4. Replace `MOCK_TUTORS` on the public `/tutors` page with the live marketplace API.
5. Add `/booking/student/bookings` or repoint `/student/profile` at the existing contracts endpoint.
6. Add a session/meeting link to booked contracts — there is currently no way to actually hold a class.
7. Enforce `MAINTENANCE_MODE` and apply `COMMISSION_RATE`, or drop them from the admin settings UI.
8. Remove or implement the dead buttons (Withdraw Funds, Update Payout Method, Complete Payment, Change Password, Notifications).
