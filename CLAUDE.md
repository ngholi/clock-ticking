# Clock Ticking — Project Context

## Stack

| Layer | Tech | Notes |
|---|---|---|
| Backend | Spring Boot **4.0.6** (Java 21) | NOT 3.x — affects Jackson behavior |
| ORM | Spring Data JPA / Hibernate | `ddl-auto=validate`; Flyway owns schema |
| Frontend | SvelteKit 2.63 / Svelte 5, Node adapter | Runes: `$state`, `$derived`, `$props`, `$effect` |
| DB | PostgreSQL 18, DB `countdown_db` | user: postgres, pass: mysecretpassword |
| Auth | `jjwt` 0.12.6 with **`jjwt-gson`** | NOT `jjwt-jackson` — avoids Jackson 2/3 conflict |

## How to run

```bash
# Backend (port 8080)
./mvnw spring-boot:run

# Frontend (port 5173, proxies /api → 8080)
cd frontend && npm run dev
```

Integration tests (`CountdownControllerIT`) use Testcontainers and are skipped if Docker is not running.

## Current phase status (as of 2026-06-07)

| Phase | Status |
|---|---|
| 1–5 | ✅ Done |
| 6 — Auth | 🔄 Backend complete (126 tests), login/register pages done; dashboard + authenticated creation pending |
| 7 — Dashboard | ☐ Not started |
| 8 — SEO + polish | ☐ Not started |

**Next step: Step 13 — `/dashboard` route** (SSR load → `GET /api/v1/countdowns` with JWT cookie, card list, logout button, redirect to /login if unauthenticated).

## Critical quirks

### Jackson 3.x (Spring Boot 4.x)
- `Instant` serializes as ISO-8601 strings by default — no config needed
- `spring.jackson.serialization.write-dates-as-timestamps=false` does NOT work in Boot 4.x
- `LocalDateTime` in request DTOs: Jackson 3.x deserializes ISO strings directly
- Annotation package: `tools.jackson.annotation` (not `com.fasterxml`)

### Unit test setup (standalone MockMvc)
```java
MockMvcBuilders.standaloneSetup(controller)
    .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
    .build();
```
`JsonMapper` is from `tools.jackson.databind.json` — required for Jackson 3.x in Spring Boot 4.x.

### MockMvc + Authentication
- For controllers that read `Authentication` as a **method param** (e.g. `AuthController.me`): use `.principal(auth)` on the request builder — `SecurityContextHolder.setContext()` does NOT affect method param resolution.
- For controllers that read from `SecurityContextHolder` directly (e.g. `CountdownController.resolveOwnerEmail()`): use `SecurityContextHolder.setContext(new SecurityContextImpl(...))` + `@AfterEach clearSecurityContext()`.

### SvelteKit SSR vs Vite proxy
- Vite proxy (`/api → http://localhost:8080`) only applies to **browser** requests.
- `+page.server.ts` / `hooks.server.ts` run in Node.js — must use `http://localhost:8080/api/v1` directly.

## Auth design decisions

- **Access token**: JWT 15 min, sent as `access_token` HttpOnly cookie (set by SvelteKit `/login` form action, read by `hooks.server.ts`)
- **Refresh token**: opaque 32-byte hex, stored in DB, HttpOnly `refresh_token` cookie (set by Spring Boot `/login` directly)
- **`hooks.server.ts` calls `GET /api/v1/auth/me`** with the access token — no `JWT_SECRET` in the frontend, no `jose` library
- **`App.Locals.user`** + **`+layout.server.ts`** propagate user to `$page.data.user` for all routes
- **Dual auth path** for PUT/DELETE countdowns: edit token (anonymous) OR JWT owner check (authenticated) — `CountdownService.validateAccess()`

## Key file locations

```
src/main/java/com/linhnh35/clockticking/
├── config/          JwtProperties, SecurityConfig
├── controller/      CountdownController, AuthController
├── service/         CountdownService, AuthService, JwtService, MailService, JwtAuthenticationFilter
├── repository/      CountdownRepository, UserRepository, RefreshTokenRepository, ...
├── dto/             CreateCountdownRequest, UpdateCountdownRequest, CountdownResponse, LoginResponse, ...
├── model/           Countdown, User, CustomLink (record), SocialLinks (record)
└── mapper/          CountdownMapper (MapStruct)

frontend/src/
├── app.d.ts                      App.Locals.user + App.PageData.user declarations
├── hooks.server.ts               Token verification via /auth/me
├── lib/
│   ├── api.ts                    createCountdown, updateCountdown, deleteCountdown
│   └── components/
│       └── CountdownDisplay.svelte  Shared visitor + editor preview component
└── routes/
    ├── +layout.server.ts         Exposes user to all pages
    ├── +page.svelte              Homepage (create form)
    ├── login/                    Login form action
    ├── register/                 Register form action
    └── c/[slug]/                 Visitor page + edit route
```

## DB schema highlights

- `countdown.owner_id BIGINT REFERENCES users(id)` — null for anonymous
- `countdown.edit_token VARCHAR(64)` — null for authenticated owners
- `countdown.custom_links JSONB` — `List<CustomLink>` via `@JdbcTypeCode(SqlTypes.JSON)`
- `countdown.social_links JSONB` — `SocialLinks` record via `@JdbcTypeCode(SqlTypes.JSON)`
- Flyway: V1 (init), V2 (social_links JSONB), V3 (custom_links JSONB), V4 (email_verification_tokens), V5 (refresh_tokens), V6 (password_reset_tokens)
