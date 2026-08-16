# Feature Audit Report — Round 2

Audit date: 2026-08-16
Scope: `tutor-backend` (Spring Boot 3 / Java) + `tutor-frontend` (Next.js 16, React 19)
Supersedes: Round 1 (2026-08-15), whose findings are now closed — see §1.

Round 1 asked "what is fake?". That question is answered. This round asks
**"what will break, leak, or slow down as this grows?"**

Every finding below was verified against the code at the commit noted, with the
file and line given. Where something is inferred rather than observed it is
marked **[unverified]**.

---

## 1. Round 1 findings — all closed

Merged as `feat/feature-audit-remediation` (backend `c1e4f9f`, frontend `b545f72`).

| # | Round 1 item | Resolution |
| :-- | :--- | :--- |
| 1 | Payments simulated; contracts free | `DummyPaymentServiceImpl` deleted. Gateway now required; `UnconfiguredPaymentServiceImpl` returns 503 rather than faking success. Razorpay checkout wired, webhook added |
| 2 | `/booking/tutor/slots*`, `/packages*` 404 | Tabs removed. V10 had dropped those tables when the platform moved to monthly contracts — the UI was a leftover. Replaced by a Classes tab |
| 3 | `submitReview` unreachable | Path/body fixed, review form added, duplicate reviews prevented, eligibility endpoint added |
| 4 | `MOCK_TUTORS` on public page | Replaced with the live marketplace API |
| 5 | `/booking/student/bookings` missing | Implemented as dated session expansion |
| 6 | No class delivery | `meeting_link`/`meeting_password` on contracts + Join Class actions |
| 7 | `MAINTENANCE_MODE`/`COMMISSION_RATE` unenforced | Interceptor enforces maintenance; commission applied to all earnings figures |
| 8 | Dead buttons | Implemented or removed; no fake payment UI remains |

**Caveat carried forward:** none of this has been run against a database or a
live gateway. Migration `V16` is unapplied, and its review-deduplication step
deletes rows.

---

## 2. New findings

### P0 — Security

**2.1 — 500 responses leak internal detail**
`GlobalExceptionHandler.java:77-84` returns `ex.getLocalizedMessage()` to the
client on any unhandled exception, with the comment *"Temporarily exposing
message for debugging"*. Any `NullPointerException`, constraint violation or SQL
error sends class names, column names and query fragments to the browser.
→ Log server-side with a correlation id; return a generic message.

**2.2 — Uploads are unvalidated**
`S3Service` accepts any file. There is no content-type allowlist and no size
cap: `TutorResourceService:31` reads `file.getSize()` **only to format a display
string**, never to reject. No `spring.servlet.multipart.*` limits are configured,
so Spring's defaults are the only bound. The client-supplied
`getOriginalFilename()` is concatenated straight into the S3 key.
→ Allowlist MIME types, cap size, generate the key server-side, never trust the
supplied filename.

**2.3 — Uploaded files are world-readable**
`S3Service` returns `https://{bucket}.s3.{region}.amazonaws.com/{key}`, a public
object URL. Teaching resources and profile photos are readable by anyone with
the link, forever, with no revocation.
→ Private bucket + short-lived presigned URLs.

**2.4 — Bank details stored in plaintext, unused**
`TutorProfile.java:50-54` has `bankAccountNumber` and `bankIfscCode` as plain
columns. Nothing reads or writes them today, so this is stored financial PII
with no purpose and no encryption.
→ Drop the columns, or encrypt at rest before the payout work lands.

**2.5 — Rate limiter leaks memory and does not survive scaling**
`RateLimitingService.java:15` keeps buckets in a `ConcurrentHashMap` that is
**never evicted** — one entry per key, forever. It is also per-instance, so two
replicas mean double the effective limit.
→ Caffeine with expiry for one instance; Redis-backed bucket4j for more.

**2.6 — SQL logging enabled**
`application.properties:19` sets `spring.jpa.show-sql=true`, logging every
statement and its parameters. Noise, cost, and user data in logs.
→ Disable outside local profiles.

---

### P1 — Correctness & robustness

**2.7 — Contracts never complete** *(highest-value gap)*
`ContractStatus.COMPLETED` is **read in four places and written in none**.
Nothing transitions a contract when `endDate` passes, so contracts stay `ACTIVE`
indefinitely. Consequences: tutor availability is never released, "active
students" counts drift upward forever, and projected earnings count expired
contracts.

Notably, **`spring-boot-starter-quartz` is already a dependency and entirely
unused** — no scheduler exists anywhere. The tool for this is already installed.
→ Nightly job: `ACTIVE` + `endDate < today` → `COMPLETED`.

**2.8 — Notification preferences are stored but not honoured**
The Round 1 work added `notify_sessions` / `notify_messages` /
`notify_marketing` columns, endpoints and UI — but **`EmailService` never
consults them**. This is the same class of defect Round 1 flagged for
`COMMISSION_RATE`, reintroduced. Toggling a preference currently changes
nothing.
→ Check the flag before each send, or remove the UI until it is wired.

**2.9 — No error or loading boundaries**
There is no `error.tsx`, `loading.tsx` or `not-found.tsx` anywhere under `app/`.
A throw during render produces a blank screen with no recovery path, and every
route waits on its full data before painting.
→ Add route-level `error.tsx` + `loading.tsx`, at minimum per segment group.

**2.10 — Entities returned directly as API responses**
`TutorResourceController:26` returns `List<TutorResource>` and
`TutorVerificationController:48` returns `List<VerificationSlot>` — JPA entities
serialized straight to the client. This couples the wire format to the schema
and risks lazy-initialisation errors.
→ Map to DTOs, as every other controller does.

**2.11 — Every list endpoint is unbounded**
Fourteen endpoints return bare `List<…>`: contracts, sessions, chat history,
conversations, reviews, admin users, activity. Session expansion is additionally
O(contracts × schedules × weeks) computed per request.
→ Paginate; the frontend already has `Page<T>` types and a working table.

**2.12 — `middleware.ts` uses a deprecated convention**
Next 16 renamed the convention to `proxy.ts` with a `proxy` export. It still
works — the build reports `ƒ Proxy (Middleware)` — but it is deprecated.
→ Rename; the official codemod handles it.

**2.13 — A permitted endpoint does not exist**
`SecurityConfig:42` permits `/actuator/health`, but **actuator is not a
dependency**. The rule is dead and there is no health check for a load balancer
to call.
→ Add `spring-boot-starter-actuator`.

**2.14 — Effectively no tests**
Only the default context-load test exists, and it needs a live database and env
vars to pass. Nothing covers payment verification, commission maths, session
expansion or role enforcement — all logic where a silent regression is expensive.

---

### P2 — Performance

**2.15 — A session lookup blocks every API call**
`lib/axios.ts:29` awaits `getSession()` inside the request interceptor, so each
call pays a session round-trip before its own request starts. On a page issuing
four queries that is four redundant lookups.
→ Read the token once and cache it, refreshing on change.

**2.16 — Chat polls instead of subscribing**
`student/messages/page.tsx:25` and `tutor/messages/page.tsx:34` set
`refetchInterval: 5000` — roughly 720 requests per hour per open tab, almost all
returning nothing, and still up to 5s of latency.
→ SSE is the smaller change; `spring-boot-starter-websocket` + STOMP the fuller one.

**2.17 — Likely N+1 on the marketplace listing [unverified]**
`TutorProfile.subjects` is an `@ElementCollection` with no `@BatchSize` on the
field. The class-level `@BatchSize(20)` applies to the entity, not the
collection, so a page of 10 tutors plausibly issues 10 extra subject queries.
→ Confirm with `show-sql`, then add `@BatchSize` on the field or fetch-join.

**2.18 — S3 images bypass image optimisation**
`next.config.ts` defines no `images.remotePatterns`, so `next/image` cannot load
S3 URLs at all; avatars render through plain `<img>`. `next/image` appears in
exactly one file.
→ Add `remotePatterns` for the bucket and use `next/image` for avatars.

**2.19 — Dead dependency shipped**
`framer-motion` is in `dependencies` **and** in `optimizePackageImports`, but is
imported by **zero** files. `shadcn` is a CLI and is also in `dependencies`.
→ Remove `framer-motion`; move `shadcn` to `devDependencies`.

**2.20 — Console logging in hot paths**
`lib/axios.ts:36` logs every request unconditionally; `middleware.ts:94` logs on
every role-checked navigation. Both ship to production.
→ Guard behind `NODE_ENV !== "production"`.

**2.21 — Rating aggregate recomputed by full reload**
`ReviewService.updateTutorAggregates` loads every review for a tutor to
recompute an average. Fine now, linear later.
→ A single `AVG`/`COUNT` projection query.

---

## 3. System design recommendations

**3.1 — Add a payment event ledger.** Idempotency currently rides on contract
status. A `payment_events` table (gateway event id, type, payload hash, received
at) gives durable idempotency, an audit trail for disputes, and a way to replay
missed webhooks. Worth having before real money flows.

**3.2 — Decide the payout model.** Nothing moves money to tutors; the commission
split is presentational arithmetic. **Razorpay Route** fits this marketplace —
linked accounts per tutor, split attached at capture, settled automatically —
and maps onto the existing `COMMISSION_RATE`. RazorpayX Payouts is the
alternative if you want to hold funds. Both need tutor KYC, and 2.4 should be
resolved first.

**3.3 — Introduce scheduled jobs.** Quartz is already a dependency. It unlocks
2.7 (contract completion), session reminder emails, and expiry warnings.

**3.4 — Add a cache layer.** Redis would serve rate limiting (2.5), marketplace
query caching, and distributed session state in one dependency — the prerequisite
for running more than one instance.

**3.5 — Introduce contract renewal.** Contracts expire with no renewal path, so
every returning student must rebook from scratch and their slots may be gone.
This is the single largest retention gap in the model.

**3.6 — Document the API.** `springdoc-openapi` would generate a live spec from
the existing annotations and remove the frontend's guesswork about response
shapes — the exact mismatch class that caused the Round 1 review crash.

---

## 4. User flow gaps

**4.1 — Nothing nudges a tutor to set a class link.** Students see "hasn't added
a class link yet" with no recourse. Prompt the tutor on contract activation.

**4.2 — No session reminders.** Neither party is reminded before a class, and
the preference toggle for it (2.8) does nothing.

**4.3 — No review prompt.** Students may review but are never asked. Prompt on
contract completion, once 2.7 exists.

**4.4 — Contract expiry is invisible.** No countdown, no warning, no renewal CTA.

**4.5 — Filters are lost on refresh.** Search, subject and page are local
component state, so results cannot be shared or restored via URL. `nuqs` fixes
this in a few lines.

**4.6 — Refunds and replacements are opaque.** Endpoints set a status but there
is no admin queue to action them and no status feedback to the student.

**4.7 — Empty marketplace on day one.** A brand-new deployment shows an empty
grid until a tutor completes verification. Consider seed content or explanatory
copy.

---

## 5. Package recommendations

### Backend

| Package | Why |
| :--- | :--- |
| `spring-boot-starter-actuator` | Health/readiness probes; fixes the dead rule at 2.13 |
| `micrometer-registry-prometheus` | Metrics — currently zero runtime visibility |
| `spring-boot-starter-data-redis` | Distributed cache + rate limiting (2.5), enables scaling |
| `bucket4j-redis` | Replaces the leaking in-memory limiter |
| `com.github.ben-manes.caffeine` | Simpler single-instance alternative for 2.5 |
| `springdoc-openapi-starter-webmvc-ui` | API docs from existing annotations (3.6) |
| `spring-boot-starter-websocket` | Real-time chat (2.16) |
| `testcontainers` + `spring-boot-testcontainers` | Real Postgres in tests — the only way to cover Flyway and JPA honestly |

*Already present and unused:* `spring-boot-starter-quartz` (3.3),
`spring-boot-starter-oauth2-resource-server`.

### Frontend

| Package | Why |
| :--- | :--- |
| `nuqs` | URL-synced filter state (4.5) |
| `@tanstack/react-query-devtools` *(dev)* | Cache inspection |
| `@next/bundle-analyzer` *(dev)* | Would have caught 2.19 |
| `vitest` + `@testing-library/react` | Unit tests — none exist |
| `@playwright/test` *(dev)* | E2E for booking and payment, the flows with real money at stake |
| `next-themes`, `sonner`, `zod` | Already present and well used |

*Remove:* `framer-motion` (unused). *Move to `devDependencies`:* `shadcn`.

Deliberately **not** recommended: a component library (shadcn/Radix is already
consistent), a state manager (react-query covers server state; there is little
client state), or an ORM change.

---

## 6. Suggested sequencing

**Before real money moves**
1. 2.1 error leakage · 2.2 upload validation · 2.4 bank PII
2. 3.1 payment event ledger
3. Razorpay test-mode run: one success, one deliberate mid-payment browser kill
4. Apply and verify `V16` on a database

**Before launch**
5. 2.7 contract completion via Quartz · 2.8 honour notification preferences
6. 2.9 error/loading boundaries · 2.13 actuator
7. 2.11 pagination on contracts, sessions, messages

**Before scaling past one instance**
8. 2.5 + 3.4 Redis-backed rate limiting and cache
9. 2.15 session lookup · 2.16 chat transport
10. 2.14 test coverage on payments, commission and session expansion

**Product**
11. 3.5 renewals · 4.1–4.4 nudges and reminders · 3.2 tutor payouts

---

## Appendix — verification status

Compiles and builds clean: `mvnw clean compile`, `tsc --noEmit`,
`eslint` (0 errors), `next build`.

**Not verified by execution:** neither service has been run. No database has
seen `V16`. No Razorpay account exists, so the checkout, signature verification
and webhook paths are reviewed but unexecuted. Findings above are from static
reading of the code; runtime behaviour may differ, and 2.17 is explicitly marked
as inference.
