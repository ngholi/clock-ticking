# Clock Ticking — Phased Build Plan

Each phase has a clear goal, deliverable, and scope boundary. Complete one phase fully before starting the next.

---

## Phase 1 — Project Foundation

**Goal:** Both apps run locally, talk to each other, and persist data to PostgreSQL.

### Tasks
- [x] Migrate frontend from plain Svelte to SvelteKit (file-based routing, Node adapter)
- [x] Configure SvelteKit to proxy `/api` calls to Spring Boot in dev
- [x] Verify Spring Boot connects to PostgreSQL and JPA schema auto-creates
- [x] Write the full DB migration (Flyway) for `countdown` and `users` tables including all v1 columns
- [x] Define all Spring Boot DTOs and the `Countdown` / `User` JPA entities with new fields
- [x] Confirm end-to-end: SvelteKit page → Spring Boot API → PostgreSQL → response

**Done when:** `curl POST /api/v1/countdowns` creates a row in the DB and returns it. SvelteKit homepage loads without errors.

---

## Phase 2 — Core Countdown Flow (No Auth, No Themes)

**Goal:** Anyone can create a countdown, get a share link, and view the live countdown page.

### Tasks
- [x] Homepage (`/`) — create form: title, target date/time, timezone picker
- [x] `POST /api/v1/countdowns` — create countdown, generate `public_slug` + `edit_token`
- [x] Post-creation screen — show public share link + edit link (with save-it warning for anonymous)
- [x] `GET /api/v1/countdowns/{slug}` — fetch public countdown data
- [x] Visitor page (`/c/[slug]`) — SvelteKit SSR load function fetches API, renders title + target date
- [x] `CountdownDisplay.svelte` — core shared component: renders title, live ticking `DD:HH:MM:SS`, "Time's up!" state
- [x] Client-side hydration: countdown tick starts after SSR HTML is served
- [x] 404 page for unknown slugs

**Done when:** Create a countdown on the homepage → copy share link → open in incognito → see live ticking countdown.

---

## Phase 3 — Organizer Editor with Live Preview

**Goal:** Organizer can edit all config fields and see changes reflected instantly in a preview.

### Tasks
- [x] Editor route (`/c/[slug]/edit`) — server load validates `editToken` query param (anonymous) or session (authenticated placeholder)
- [x] Split-panel layout: config panel left, live preview right (responsive: stacked on mobile)
- [x] Config panel fields: title, target date/time, timezone, description
- [x] Wire config panel state → `CountdownDisplay` preview (same component as Phase 2, now driven by local Svelte store)
- [x] `PUT /api/v1/countdowns/{slug}` — update endpoint (token-gated for anonymous)
- [x] Save button + unsaved changes indicator
- [x] Delete button with confirmation dialog
- [x] Invalid/expired token → redirect to 403 page

**Done when:** Open the edit link → change the title → preview updates instantly → save → refresh visitor page → see new title.

---

## Phase 4 — Themes

**Goal:** Organizer picks a theme; visitor page and editor preview both reflect it.

### Tasks
- [x] Write 5 CSS theme files in `src/lib/themes/` (minimal-light, minimal-dark, gradient-sunset, gradient-ocean, bold-color)
- [x] `CountdownDisplay.svelte` accepts a `theme` prop and applies the corresponding CSS class
- [x] Theme picker — 3×2 grid of colored swatches; clicking one updates local state instantly (inlined as `THEMES` constant in create + edit pages)
- [x] Add theme picker to the editor config panel
- [x] Visitor page: theme class applied on server-render (no flash of unstyled content)

**Done when:** Switch themes in the editor → preview updates live → save → visitor page loads with the correct theme, no FOUC.

---

## Phase 5 — Custom Links & Social Profiles

**Goal:** Organizer can add links and social handles that appear on the visitor page.

### Tasks
- [x] `LinkEditor.svelte` — add/remove up to 5 links (label + URL); `$bindable` links array
- [x] `SocialEditor.svelte` — input fields for Twitter/X, Instagram, Facebook, YouTube, TikTok; `$bindable` social object
- [x] Add both editors to the config panel (create + edit); wire to preview state
- [x] `CountdownDisplay.svelte` renders custom links as pill anchors (`.links-row`) and social icons (`.social-row`: 𝕏, IG, fb, ▶, ♪)
- [x] `custom_links` + `social_links` columns migrated to JSONB (V2 + V3 Flyway migrations)
- [x] Backend uses typed DTOs: `List<LinkDto>` + `SocialLinksDto` — no manual JSON serialization
- [x] Entity uses `@JdbcTypeCode(SqlTypes.JSON)` for Hibernate → JSONB binding
- [x] Visitor page displays links and social icons from SSR data

**Done when:** Add 2 links + an Instagram handle in the editor → preview shows them → save → visitor page shows them with correct styling.

---

## Phase 6 — Authentication

**Goal:** Organizers can register, log in, and own countdowns tied to their account.

### Backend (✅ Complete — 130 tests passing)
- [x] Flyway V4: `email_verification_tokens` table
- [x] Flyway V5: `refresh_tokens` table
- [x] Flyway V6: `password_reset_tokens` table
- [x] `spring-boot-starter-security` + `spring-boot-starter-mail` + `jjwt` 0.12.6 (`jjwt-gson` to avoid Jackson 2/3 conflict)
- [x] `JwtProperties` `@ConfigurationProperties` record (`secret`, `accessTokenExpiry`, `refreshTokenExpiry`)
- [x] `SecurityConfig` — stateless, CSRF off, all routes permit-all (JWT filter does enforcement)
- [x] `JwtService` — generate access token (JWT, 15 min), validate, extract email, type-check (`access` claim)
- [x] `UserDetailsServiceImpl` — loads user by email for Spring Security
- [x] `JwtAuthenticationFilter` — `OncePerRequestFilter`; reads `Authorization: Bearer`, sets `SecurityContext`
- [x] `POST /api/v1/auth/register` — 201, creates user + 24h verification token, sends email
- [x] `POST /api/v1/auth/verify-email?token=` — 200, marks `email_verified = true`, deletes token
- [x] `POST /api/v1/auth/login` — 200, returns `{accessToken}` body + `HttpOnly` refresh cookie
- [x] `POST /api/v1/auth/refresh` — 200, rotates both tokens; 401 if no cookie or expired
- [x] `POST /api/v1/auth/logout` — 200, revokes refresh token, clears cookie
- [x] `POST /api/v1/auth/forgot-password` — always 200, sends reset email only if email exists (enumeration-safe)
- [x] `POST /api/v1/auth/reset-password` — 200, updates password hash, invalidates all refresh sessions; 400 on bad/expired token
- [x] `MailService` — `SimpleMailMessage` for verification + password reset emails
- [x] Refresh token: opaque 32-byte hex stored in DB (not JWT) for easy revocation; rotated on every use
- [x] `@Transactional` on all `AuthService` methods for atomicity

### Frontend (✅ Complete)
- [x] Protect `PUT`/`DELETE /api/v1/countdowns/{slug}` — accept JWT Bearer as alternative to edit token; add `GET /api/v1/countdowns` (JWT-only, returns user's countdowns ordered by target date)
- [x] SvelteKit server hooks (`hooks.server.ts`) — calls `GET /api/v1/auth/me` with access_token cookie (no JWT_SECRET on frontend); sets `event.locals.user`; `app.d.ts` type declarations + `+layout.server.ts` added
- [x] Login page (`/login`) — SvelteKit form action, sets HttpOnly `access_token` cookie server-side via `cookies.set()`, `use:enhance`, handles 401/403
- [x] Register page (`/register`) — SvelteKit form action, shows "check your inbox" success state on `form.success`
- [x] Auth state: `$page.data.user` available globally via `+layout.server.ts` load
- [x] Dashboard (`/dashboard`) — SSR load fetches countdown list with JWT cookie; card grid with theme badge, status, days-left chip, copy/view/edit/delete; logout form action; empty state; redirect to `/login` if unauthenticated
- [x] Authenticated countdown creation — `/internal/create` SvelteKit proxy forwards HttpOnly cookie as Bearer to Spring Boot; backend sets `owner_id`, skips `edit_token`; homepage shows "Go to dashboard" on share screen
- [x] Editor auth — `getForEdit` accepts JWT on backend (token param optional); `edit/+page.server.ts` uses Bearer when authenticated; `/internal/countdowns/[slug]` proxy for PUT/DELETE; `updateCountdownAuth`/`deleteCountdownAuth` in `api.ts`

**Done when:** Register → verify email → log in → create a countdown → it appears on a future dashboard → log out → log back in → countdown still there.

---

## Phase 7 — Dashboard

**Goal:** Authenticated organizers can manage all their countdowns in one place.

### Tasks
- [x] `GET /api/v1/countdowns` — list for authenticated user, sorted by target date asc (implemented in Phase 6)
- [x] Dashboard route (`/dashboard`) — SvelteKit SSR load (JWT from cookie) fetches list (implemented in Phase 6)
- [x] Card list: title, theme badge, target date, status (active/ended), share link copy button (implemented in Phase 6)
- [x] Inline delete with confirmation modal (implemented in Phase 6)
- [x] "Open editor" action per card (implemented in Phase 6)
- [ ] Pagination controls (20 per page)
- [x] Empty state: prompt to create first countdown (implemented in Phase 6)
- [x] Redirect to `/login` if not authenticated (implemented in Phase 6)

**Done when:** Log in → dashboard shows all countdowns → can open editor or delete from the list → pagination works at 21+ items.

---

## Phase 8 — SEO, OG Tags & Polish

**Goal:** Visitor pages are fully indexable and shareable; UX rough edges cleaned up.

### Tasks
- [ ] SvelteKit `<svelte:head>` on visitor page: `<title>`, `<meta description>`, `og:title`, `og:description`, `og:url`
- [ ] `og:image` — either a static themed card or skip for v1
- [ ] Canonical URL tag
- [ ] Confirm Googlebot receives full HTML (not a blank SPA shell)
- [ ] "Time's up!" — final state design: message, stop tick, keep links/social visible
- [ ] Copy-link button feedback (tooltip "Copied!" on click)
- [ ] Form validation UX: inline errors, disabled submit until valid
- [ ] Loading states on save / create
- [ ] Keyboard accessibility pass on editor and visitor page
- [ ] Test on mobile viewports (editor stacks panels, visitor page readable)

**Done when:** Share a countdown link on a messaging app → link preview card shows title and description. Lighthouse SEO score ≥ 90.

---

## Summary Table

| Phase | Focus | Status | Dependency |
|---|---|---|---|
| 1 | Project foundation + DB schema | ✅ Done | — |
| 2 | Create → share → view flow | ✅ Done | Phase 1 |
| 3 | Organizer editor + live preview | ✅ Done | Phase 2 |
| 4 | Themes | ✅ Done | Phase 3 |
| 5 | Custom links + social | ✅ Done | Phase 3 |
| 6 | Authentication | ✅ Done (130 tests) | Phase 2 |
| 7 | Dashboard | 🔄 Mostly done (pagination pending) | Phase 6 |
| 8 | SEO + polish | ☐ Not started | Phases 2–7 |

Phases 4 and 5 can run in parallel after Phase 3. Phase 6 can start in parallel with Phases 4–5.
