# Clock Ticking — Phased Build Plan

Each phase has a clear goal, deliverable, and scope boundary. Complete one phase fully before starting the next.

---

## Phase 1 — Project Foundation

**Goal:** Both apps run locally, talk to each other, and persist data to PostgreSQL.

### Tasks
- [ ] Migrate frontend from plain Svelte to SvelteKit (file-based routing, Node adapter)
- [ ] Configure SvelteKit to proxy `/api` calls to Spring Boot in dev
- [ ] Verify Spring Boot connects to PostgreSQL and JPA schema auto-creates
- [ ] Write the full DB migration (Flyway or Liquibase) for `countdown` and `users` tables including all v1 columns
- [ ] Define all Spring Boot DTOs and the `Countdown` / `User` JPA entities with new fields
- [ ] Confirm end-to-end: SvelteKit page → Spring Boot API → PostgreSQL → response

**Done when:** `curl POST /api/v1/countdowns` creates a row in the DB and returns it. SvelteKit homepage loads without errors.

---

## Phase 2 — Core Countdown Flow (No Auth, No Themes)

**Goal:** Anyone can create a countdown, get a share link, and view the live countdown page.

### Tasks
- [ ] Homepage (`/`) — create form: title, target date/time, timezone picker
- [ ] `POST /api/v1/countdowns` — create countdown, generate `public_slug` + `edit_token`
- [ ] Post-creation screen — show public share link + edit link (with save-it warning for anonymous)
- [ ] `GET /api/v1/countdowns/{slug}` — fetch public countdown data
- [ ] Visitor page (`/c/[slug]`) — SvelteKit SSR load function fetches API, renders title + target date
- [ ] `CountdownDisplay.svelte` — core shared component: renders title, live ticking `DD:HH:MM:SS`, "Time's up!" state
- [ ] Client-side hydration: countdown tick starts after SSR HTML is served
- [ ] 404 page for unknown slugs

**Done when:** Create a countdown on the homepage → copy share link → open in incognito → see live ticking countdown.

---

## Phase 3 — Organizer Editor with Live Preview

**Goal:** Organizer can edit all config fields and see changes reflected instantly in a preview.

### Tasks
- [ ] Editor route (`/c/[slug]/edit`) — server load validates `editToken` query param (anonymous) or session (authenticated placeholder)
- [ ] Split-panel layout: config panel left, live preview right (responsive: stacked on mobile)
- [ ] Config panel fields: title, target date/time, timezone, description
- [ ] Wire config panel state → `CountdownDisplay` preview (same component as Phase 2, now driven by local Svelte store)
- [ ] `PUT /api/v1/countdowns/{slug}` — update endpoint (token-gated for anonymous)
- [ ] Save button + unsaved changes indicator
- [ ] Delete button with confirmation dialog
- [ ] Invalid/expired token → redirect to 403 page

**Done when:** Open the edit link → change the title → preview updates instantly → save → refresh visitor page → see new title.

---

## Phase 4 — Themes

**Goal:** Organizer picks a theme; visitor page and editor preview both reflect it.

### Tasks
- [ ] Write 5 CSS theme files in `src/lib/themes/` (minimal-light, minimal-dark, gradient-sunset, gradient-ocean, bold-color)
- [ ] `CountdownDisplay.svelte` accepts a `theme` prop and applies the corresponding CSS class
- [ ] `ThemePicker.svelte` — grid of theme cards with mini-previews; clicking one updates local state instantly
- [ ] Add ThemePicker to the editor config panel
- [ ] Visitor page: theme class applied on server-render (no flash of unstyled content)
- [ ] Verify all 5 themes meet WCAG AA contrast

**Done when:** Switch themes in the editor → preview updates live → save → visitor page loads with the correct theme, no FOUC.

---

## Phase 5 — Custom Links & Social Profiles

**Goal:** Organizer can add links and social handles that appear on the visitor page.

### Tasks
- [ ] `LinkEditor.svelte` — add/remove/reorder up to 5 links (label + URL); URL validated to `https://` on save
- [ ] `SocialEditor.svelte` — input fields for Twitter/X, Instagram, Facebook, YouTube, TikTok
- [ ] Add both editors to the config panel; wire to preview state
- [ ] `CountdownDisplay.svelte` renders custom links as styled buttons and social icons
- [ ] `PUT` endpoint accepts and validates `customLinks` (max 5, https-only) and `socialLinks`
- [ ] Visitor page displays links and social icons from SSR data

**Done when:** Add 2 links + an Instagram handle in the editor → preview shows them → save → visitor page shows them with correct styling.

---

## Phase 6 — Authentication

**Goal:** Organizers can register, log in, and own countdowns tied to their account.

### Tasks
- [ ] `POST /auth/register` — create user, send verification email (Spring Mail + template)
- [ ] `POST /auth/verify-email` — mark email as verified
- [ ] `POST /auth/login` — return JWT access token + refresh token in `HttpOnly` cookie
- [ ] `POST /auth/refresh` — rotate tokens
- [ ] `POST /auth/logout` — revoke refresh token
- [ ] `POST /auth/forgot-password` + `POST /auth/reset-password`
- [ ] Spring Security config: public routes vs. JWT-protected routes
- [ ] SvelteKit auth context: load user from session on every request, expose via `$page.data`
- [ ] Login page (`/login`) + Register page (`/register`)
- [ ] Authenticated countdown creation: `owner_id` set, no `edit_token` issued
- [ ] Editor auth: session check instead of token for user-owned countdowns

**Done when:** Register → verify email → log in → create a countdown → it appears on a future dashboard → log out → log back in → countdown still there.

---

## Phase 7 — Dashboard

**Goal:** Authenticated organizers can manage all their countdowns in one place.

### Tasks
- [ ] `GET /api/v1/countdowns` — paginated list for authenticated user, sorted by target date asc
- [ ] Dashboard route (`/dashboard`) — SvelteKit SSR load (JWT from cookie) fetches list
- [ ] Table/card list: title, theme badge, target date, status (active/expired), share link copy button
- [ ] Inline delete with confirmation
- [ ] "Open editor" action per row
- [ ] Pagination controls (20 per page)
- [ ] Empty state: prompt to create first countdown
- [ ] Redirect to `/login` if not authenticated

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

| Phase | Focus | Dependency |
|---|---|---|
| 1 | Project foundation + DB schema | — |
| 2 | Create → share → view flow | Phase 1 |
| 3 | Organizer editor + live preview | Phase 2 |
| 4 | Themes | Phase 3 |
| 5 | Custom links + social | Phase 3 |
| 6 | Authentication | Phase 2 |
| 7 | Dashboard | Phase 6 |
| 8 | SEO + polish | Phases 2–7 |

Phases 4 and 5 can run in parallel after Phase 3. Phase 6 can start in parallel with Phases 4–5.
