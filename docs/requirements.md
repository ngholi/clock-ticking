# Clock Ticking — Product Requirements

## 1. Overview

**Clock Ticking** is a countdown website where anyone can create a personalised countdown page — choosing a theme, adding a description, links, and social profiles — then share it with a public URL. Visitors see a clean, branded countdown page. Organizers configure and preview it in a live editor.

---

## 2. User Roles

| Role | Description |
|---|---|
| **Organizer** | The person who creates the countdown. Configures theme, text, links, and social. Gets a private edit-link. Can be anonymous or authenticated. |
| **Authenticated organizer** | Logged-in organizer. Owns countdowns via account — accessible from a personal dashboard across devices. |
| **Viewer** | Anyone with the public link. Sees the configured countdown page; cannot edit. |

---

## 3. Functional Requirements

### 3.1 Countdown Creation

Any visitor (anonymous or logged-in) can create a countdown from the homepage.

**Core fields (required):**
- **Title** — free text, max 100 characters. Shown as the headline on the visitor page.
- **Target date & time** — must be in the future at creation time.
- **Timezone** — defaults to the browser's local timezone; organizer can override.

**Page config fields (optional, configurable at creation and in the editor):**
- **Description** — short text shown below the title, max 300 characters.
- **Theme** — organizer picks one pre-built theme (see §3.3).
- **Custom links** — up to 5 links, each with a label and URL (e.g. "Buy tickets → https://...").
- **Social profiles** — optional handles/URLs for: Twitter/X, Instagram, Facebook, YouTube, TikTok.

**On creation the system generates:**
- A **public slug** (short, URL-safe, 8–12 chars) for the shareable view URL.
- An **edit token** (cryptographically random, ≥128-bit entropy) for anonymous organizers.

For authenticated organizers, the countdown is owned by their account; no edit token is issued.

### 3.2 Countdown Viewing (Visitor Page)

- Public URL format: `/c/{publicSlug}`
- Server-rendered by SvelteKit for SEO and social preview cards.
- Page displays (per the organizer's config):
  - Countdown title as `<h1>`.
  - Live ticking countdown `DD days HH:MM:SS`, updating every second client-side.
  - "Time's up!" state when the target is reached.
  - Description (if set).
  - Custom links as buttons/list (if set).
  - Social profile icons linking to the organizer's profiles (if set).
- The active theme is applied as a CSS class on the page root.
- `<title>`, `<meta description>`, and Open Graph tags are injected server-side.
- No login required to view.
- Unknown slug → friendly 404 page.

### 3.3 Themes

Pre-built themes are pure CSS — each defines colours, typography, and layout style for the visitor page. The organizer picks one; it is stored as a theme key string.

**v1 theme set (5 themes):**

| Key | Description |
|---|---|
| `minimal-light` | Clean white background, dark text, sans-serif. Default. |
| `minimal-dark` | Dark background, light text. |
| `gradient-sunset` | Warm orange-pink gradient background. |
| `gradient-ocean` | Deep blue-teal gradient. |
| `bold-color` | Solid vivid background, oversized countdown digits. |

Themes are CSS files loaded by both the visitor page and the editor preview — no duplication of layout logic.

### 3.4 Organizer Editor (Live Preview)

Accessible at:
- **Anonymous**: `/c/{publicSlug}/edit?token={editToken}`
- **Authenticated**: `/c/{publicSlug}/edit` (session auth)

The editor is a split-panel layout:

```
┌─────────────────────┬──────────────────────────┐
│   Config Panel      │     Live Preview         │
│                     │                          │
│  Title              │  [Visitor page renders   │
│  Target date/time   │   here in real-time as   │
│  Timezone           │   organizer types]        │
│  Description        │                          │
│  Theme picker       │                          │
│  Custom links       │                          │
│  Social profiles    │                          │
│                     │                          │
│  [Save]  [Delete]   │  [Copy share link]       │
└─────────────────────┴──────────────────────────┘
```

- The preview panel renders the **same `CountdownDisplay` Svelte component** used on the visitor page, driven by local editor state — no server round-trip for preview updates.
- Changes are reflected in the preview instantly as the organizer types or clicks.
- Saving persists the config to the backend via a `PUT` API call.
- Unsaved changes are indicated (e.g. "Unsaved changes" badge).

### 3.5 Post-Creation Share Screen

After creating a countdown the organizer is shown:
- **Public share link** — one-click copy.
- **Editor link** (anonymous only) — shown once with a clear warning: *"Save this link — it's the only way to edit your countdown later."*

### 3.6 Countdown Deletion

- Organizer can delete from the editor or dashboard.
- Deletion is permanent, no soft-delete in v1.

### 3.7 Dashboard (Authenticated Organizers Only)

- Accessible at `/dashboard` after login.
- Lists all countdowns owned by the user, sorted by target date ascending.
- Each row shows: title, theme badge, target date/time, status (active / expired), share link.
- Inline actions: open editor, delete.
- Pagination at 20 items per page.

### 3.8 Authentication

- Login is optional — the site is fully usable without an account.
- **v1 supported method**: email + password.
  - Email verification required before first login.
  - Password reset via email link.
- Session managed via **JWT**: short-lived access token + refresh token in `HttpOnly` cookie.
- Anonymous countdowns are **not** merged into an account on login (v1).
- Future (out of scope): OAuth2 social login (Google, GitHub).

---

## 4. Non-Functional Requirements

| Category | Requirement |
|---|---|
| **Performance** | Visitor page first-contentful-paint < 1.5 s. Live tick is purely client-side — no polling. Editor preview updates are synchronous with input (no debounce lag on theme switch). |
| **SEO** | Visitor pages server-rendered with correct `<title>`, `<meta description>`, and `og:*` tags. Crawlers receive full HTML. |
| **Security** | Edit tokens ≥128-bit entropy, never logged. JWT validation on all authenticated endpoints. CORS restricted to frontend origin in production. Custom link URLs validated to `https://` only on save. |
| **Accessibility** | Visitor page readable without JS (SSR provides the target date as text fallback). Colour contrast meets WCAG AA for all themes. |
| **Availability** | No hard SLA for v1; single-region deployment acceptable. |

---

## 5. Data Model

### `countdown` table

| Column | Type | Notes |
|---|---|---|
| `id` | `BIGSERIAL` PK | Internal ID, never in URLs. |
| `public_slug` | `VARCHAR(12)` UNIQUE NOT NULL | Short URL identifier. |
| `edit_token` | `VARCHAR(64)` | Anonymous countdowns only; null for user-owned. |
| `owner_id` | `BIGINT` FK → `users.id` | Authenticated countdowns only; null for anonymous. |
| `title` | `VARCHAR(100)` NOT NULL | |
| `target_datetime` | `TIMESTAMPTZ` NOT NULL | Stored as UTC. |
| `timezone` | `VARCHAR(64)` NOT NULL | IANA timezone string. |
| `description` | `VARCHAR(300)` | Optional subtitle. |
| `theme` | `VARCHAR(50)` NOT NULL DEFAULT `'minimal-light'` | Theme key. |
| `custom_links` | `JSONB` | Array of `{label: string, url: string}`, max 5. |
| `social_links` | `JSONB` | Object: `{twitter?, instagram?, facebook?, youtube?, tiktok?}`. |
| `created_at` | `TIMESTAMPTZ` NOT NULL | Auto-set on insert. |
| `updated_at` | `TIMESTAMPTZ` NOT NULL | Auto-updated on save. |

> A countdown is either anonymous (`edit_token` set, `owner_id` null) or user-owned (`owner_id` set, `edit_token` null) — never both.

### `users` table

| Column | Type | Notes |
|---|---|---|
| `id` | `BIGSERIAL` PK | |
| `email` | `VARCHAR(255)` UNIQUE NOT NULL | |
| `password_hash` | `VARCHAR(255)` NOT NULL | bcrypt hash. |
| `email_verified` | `BOOLEAN` DEFAULT false | |
| `created_at` | `TIMESTAMPTZ` NOT NULL | |

---

## 6. API Design

All endpoints under `/api/v1`. SvelteKit calls these from both server load functions (SSR) and client-side fetch (editor).

### Countdown endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/countdowns` | None | Create countdown. Returns full countdown object + `editToken` if anonymous. |
| `GET` | `/countdowns/{slug}` | None | Fetch countdown for visitor page (public data only). |
| `PUT` | `/countdowns/{slug}` | Token or JWT | Save all config fields. Body includes `editToken` for anonymous requests. |
| `DELETE` | `/countdowns/{slug}` | Token or JWT | Permanently delete. |
| `GET` | `/countdowns` | JWT | List authenticated user's countdowns (paginated, `?page=&size=`). |

**`POST /countdowns` request body:**
```json
{
  "title": "My Wedding",
  "targetDatetime": "2026-09-15T14:00:00",
  "timezone": "Asia/Ho_Chi_Minh",
  "description": "Join us for the big day!",
  "theme": "gradient-sunset",
  "customLinks": [{ "label": "RSVP", "url": "https://example.com/rsvp" }],
  "socialLinks": { "instagram": "https://instagram.com/us" }
}
```

**`PUT /countdowns/{slug}` request body:** same shape as POST, plus optional `"editToken": "..."` for anonymous requests.

### Auth endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/auth/register` | Create account; sends verification email. |
| `POST` | `/auth/verify-email` | Confirm email with token. |
| `POST` | `/auth/login` | Returns JWT access + refresh tokens. |
| `POST` | `/auth/refresh` | Exchange refresh token for new access token. |
| `POST` | `/auth/logout` | Revoke refresh token. |
| `POST` | `/auth/forgot-password` | Send password-reset email. |
| `POST` | `/auth/reset-password` | Set new password with reset token. |

---

## 7. Tech Stack

| Layer | Technology |
|---|---|
| **Frontend** | [SvelteKit](https://kit.svelte.dev/) (Node adapter) |
| **Backend** | [Spring Boot 3](https://spring.io/projects/spring-boot) (Java 21) — REST API only |
| **Database** | PostgreSQL 16 |
| **Auth** | Spring Security + JWT (`jjwt`) |
| **ORM** | Spring Data JPA / Hibernate |
| **Email** | Spring Mail (SMTP — SendGrid / Mailgun in production) |
| **Build** | Maven (backend), npm (frontend) |

---

## 8. Architecture

```
Browser
│
├── SvelteKit Node server
│   ├── /c/[slug]            SSR via +page.server.ts
│   │                        → fetch Spring Boot API
│   │                        → render full HTML + OG tags
│   │                        → hydrate CountdownDisplay for live tick
│   │
│   ├── /c/[slug]/edit       Client-side (auth/token gated)
│   │                        → Config panel + Live preview
│   │                        → Preview = CountdownDisplay driven by local state
│   │                        → Save = PUT /api/v1/countdowns/{slug}
│   │
│   └── /dashboard           Client-side (JWT gated)
│                            → GET /api/v1/countdowns
│
└── Spring Boot API (REST only, no HTML)
    └── /api/v1/**
```

**Key pattern — single shared component:**
`CountdownDisplay.svelte` is used in two contexts:
1. **Visitor page** — rendered server-side with data from the API, hydrated for the live tick.
2. **Editor preview** — rendered client-side, fed by the organizer's local reactive state.

Themes are plain CSS files imported by `CountdownDisplay`. No theme logic lives in JS.

---

## 9. Project Structure

```
clock-ticking/
├── docs/
├── frontend/                          # SvelteKit app
│   └── src/
│       ├── routes/
│       │   ├── +layout.svelte         # Root layout (nav, auth context)
│       │   ├── +page.svelte           # Home — create countdown form
│       │   ├── c/
│       │   │   └── [slug]/
│       │   │       ├── +page.svelte        # Visitor countdown page
│       │   │       ├── +page.server.ts     # SSR load — fetches API
│       │   │       └── edit/
│       │   │           ├── +page.svelte    # Organizer editor
│       │   │           └── +page.server.ts # Load + auth/token check
│       │   ├── dashboard/
│       │   │   ├── +page.svelte
│       │   │   └── +page.server.ts
│       │   ├── login/+page.svelte
│       │   └── register/+page.svelte
│       └── lib/
│           ├── components/
│           │   ├── CountdownDisplay.svelte  # Shared visitor + preview
│           │   ├── ThemePicker.svelte
│           │   ├── LinkEditor.svelte
│           │   └── SocialEditor.svelte
│           ├── themes/                      # One CSS file per theme
│           │   ├── minimal-light.css
│           │   ├── minimal-dark.css
│           │   ├── gradient-sunset.css
│           │   ├── gradient-ocean.css
│           │   └── bold-color.css
│           └── api.ts                       # Typed fetch wrappers
│
├── src/main/java/com/linhnh35/clockticking/
│   ├── controller/
│   ├── service/
│   ├── model/                    # Countdown, User entities
│   ├── repository/
│   ├── security/                 # JWT filter, Spring Security config
│   └── dto/                      # Request/response DTOs
└── src/main/resources/
    └── application.yaml
```

---

## 10. Out of Scope (v1)

- Embed code / iframe for external sites.
- Push or email notifications on countdown expiry.
- OAuth2 social login (Google, GitHub).
- Public discovery feed.
- Custom domain per countdown page.
- Animated or video backgrounds.
- Mobile app.
