# DuelCode Backend

Complete, modular, scalable backend for **DuelCode**, a competitive online coding assessment / programming challenge platform.

- **Java 21** (project targets Java 21; runs on a newer JDK too — this repo was built with JDK 23)
- **Spring Boot 3.4.x**
- **Spring Security** + **Spring Security OAuth2 Client** (Google login) + **JWT** (JJWT 0.12.3, HS256)
- **Spring Data JPA (Hibernate)** + **MySQL 8.x** (database name `duelcode`)
- **Maven** (wrapper `./mvnw` / `mvnw.cmd` included; `mvn` optional)
- **RESTful APIs** + **Bean Validation**
- **Lombok**
- **Judge0** for sandboxed code execution (submitted code is **never** executed inside Spring Boot)
- **JUnit 5 + Mockito + Spring Boot Test** (H2 for slice/integration tests; app runtime is MySQL)

> **Priority order honored:** Google OAuth2 authentication → JWT security → MySQL persistence are implemented first, then user management, roles, problem management, test cases, Judge0 + code submission, contests, leaderboard. See *Implementation order* at the end.

---

## Project layout

Backend lives in the existing project root. No separate `duelcode/` folder is created; no existing frontend files are touched.

```
DuelCode_Backend/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── README.md
└── src/
    ├── main/
    │   ├── java/DuelCode_Backend/
    │   │   ├── BackendApplication.java
    │   │   ├── controller/      # REST controllers (Auth, User, Problem, TestCase, Submission, Contest, Leaderboard)
    │   │   ├── service/         # business logic
    │   │   ├── repository/      # Spring Data JPA repositories
    │   │   ├── model/           # JPA entities + enums
    │   │   ├── dto/             # request/response DTOs (no sensitive data)
    │   │   ├── config/          # SecurityConfig, OAuth2Config, CorsConfig, WebConfig, AsyncConfig, Judge0Config
    │   │   ├── security/        # JwtService, JwtAuthenticationFilter, entry point, access-denied, OAuth2 handlers
    │   │   ├── exception/       # @RestControllerAdvice + domain exceptions
    │   │   ├── judge0/          # client/ service/ dto/ config  (Judge0 integration)
    │   │   ├── common/          # ApiResponse
    │   │   └── util/            # DataInitializer (role seeding)
    │   └── resources/
    │       ├── application.properties
    │       └── application-example.properties
    └── test/                    # unit + integration tests
```

Package root is `DuelCode_Backend`. Layers: `controller` / `service` / `repository` / `model` / `dto` / `config` / `security` / `exception` / `judge0` / `common` / `util`.

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java (JDK) | **21** or newer (project compiled with `maven.compiler.release=21`; tested on JDK 23) |
| Maven | **3.9+** (or use the bundled `./mvnw` / `mvnw.cmd`, wrapper `maven-wrapper` 3.3.4 → Maven 3.10.0) |
| MySQL | **8.x** running on `localhost:3306` |
| Judge0 | Judge0 CE reachable (RapidAPI-hosted or self-hosted); needed only for code evaluation, not for booting/tests |
| Google OAuth2 app | Google Cloud Console OAuth 2.0 Client ID; needed for real Google login |

No global `mvn` is required; use `./mvnw` (Linux/macOS) or `.\mvnw.cmd` (Windows).

---

## MySQL setup

1. Install and start **MySQL 8.x**.
2. Create the database (the app can also `createDatabaseIfNotExist=true`, but explicit is cleaner):

```sql
CREATE DATABASE duelcode CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

3. Set your **MySQL root password** yourself. The app does **not** invent or hardcode it; it reads `DB_PASSWORD`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/duelcode?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
spring.application.name=duelcode
```

```bash
export DB_PASSWORD='your_actual_mysql_root_password'   # you provide this; never committed
```

On **Windows PowerShell**: `$env:DB_PASSWORD='your_actual_mysql_root_password'`.

Schema (`users`, `roles`, `user_roles`, `problems`, `test_cases`, `submissions`, `contests`, `contest_problems`, `contest_participants`, ...) is created/updated automatically via `ddl-auto=update`. Default roles `ROLE_USER` / `ROLE_ADMIN` are seeded on startup (`DataInitializer`); roles are assigned server-side only.

---

## Google OAuth2 setup (Priority 1)

1. Go to **Google Cloud Console** → *APIs & Services* → *Credentials*.
2. **Create Credentials → OAuth 2.0 Client ID**, application type **Web application**.
3. **Authorized JavaScript origins**: your app origin, e.g. `http://localhost:8080`.
4. **Authorized redirect URIs** must include exactly:

```
http://localhost:8080/login/oauth2/code/google
```

(or `${OAUTH2_REDIRECT_URI}` if you override it; production: `https://your-api.example.com/login/oauth2/code/google`)

5. Copy the generated **Client ID** and **Client secret**. Provide them via environment variables — **never hardcode, never commit**:

```bash
export GOOGLE_CLIENT_ID='....apps.googleusercontent.com'
export GOOGLE_CLIENT_SECRET='...'
```

Google provider endpoints are built in (`CommonOAuth2Provider.GOOGLE`); no OIDC discovery call is needed at startup. Scopes: `openid,profile,email`. OAuth2 **`state` is validated** by Spring Security; the authorization request is stored in a secure server-side session (`HttpOnly`, `SameSite=Lax`, `secure` configurable; use HTTPS + `SESSION_COOKIE_SECURE=true` in production).

### Login flow

```
GET /oauth2/authorization/google            -> 302 redirect to Google
   (user signs in with Google)
GET /login/oauth2/code/google?code=...&state=...   (Google redirects back; state verified)
   - Spring Security exchanges the code, calls Google userinfo
   - reads Google ID (sub), name, email, picture
   - CustomOAuth2UserService normalizes attributes
   - OAuth2AuthenticationSuccessHandler:
       * registerOrGetUser -> create user on first login (ROLE_USER, server-assigned)
         or authenticate existing account; persisted in MySQL
       * rejects deactivated/suspended accounts
       * generates a signed JWT
   -> 302 redirect to FRONTEND_URL/auth/callback?token=<JWT>
```

On failure (`OAuth2AuthenticationFailureHandler`, incl. invalid/missing `state`, provider errors): `-> 302 redirect to FRONTEND_URL/auth/error?error=oauth2_authentication_failed`. No secrets or OAuth tokens are exposed.

The frontend reads `token` from the `/auth/callback` query string and sends it on subsequent API calls:

```
Authorization: Bearer <JWT>
```

### JWT

- **HS256** signed; `sub`=email; `userId`; `roles`; `iat`; `exp`; unique `jti`.
- Secret: `JWT_SECRET` (**≥32 bytes random**, never hardcoded/exposed; `openssl rand -base64 48`). 
- Expiration: `JWT_EXPIRATION_MS` (default `86400000` = 24h); refresh window `JWT_REFRESH_EXPIRATION_MS`.
- `JwtAuthenticationFilter` validates signature + expiry + revocation on every `/api/**` request; role-based authorization via Spring Security (`hasRole('ADMIN')`, `@PreAuthorize`).
- 401 via `JwtAuthenticationEntryPoint`, 403 via `JwtAccessDeniedHandler`.
- **Logout / token invalidation:** `POST /api/auth/logout` revokes the token's `jti` in `TokenBlacklistService` (in-memory; **swap for Redis in multi-node production**); clients should also discard the token.

### Roles

`ROLE_USER`, `ROLE_ADMIN`. `GET /api/users`, `DELETE /api/users/{id}`, problem/testcase/contest admin endpoints require `ROLE_ADMIN`. Roles are **never** trusted from user input.

---

## Environment variables

| Variable | Required | Default | Purpose |
|----------|----------|---------|---------|
| `DB_PASSWORD` | **yes** | – | MySQL password for `root@localhost` (**set by you; not invented**) |
| `JWT_SECRET` | **yes** | – | JWT HS256 signing secret, ≥32 bytes random |
| `GOOGLE_CLIENT_ID` | **yes** | – | Google OAuth2 client id |
| `GOOGLE_CLIENT_SECRET` | **yes** | – | Google OAuth2 client secret |
| `SERVER_PORT` | no | `8080` | HTTP port |
| `JWT_EXPIRATION_MS` | no | `86400000` | access token TTL |
| `JWT_REFRESH_EXPIRATION_MS` | no | `604800000` | refresh window |
| `OAUTH2_REDIRECT_URI` | no | `{baseUrl}/login/oauth2/code/google` | Google callback |
| `FRONTEND_URL` | no | `http://localhost:5173` | frontend base; OAuth2 redirects + CORS |
| `OAUTH2_SUCCESS_REDIRECT` | no | `${FRONTEND_URL}/auth/callback` | post-login redirect |
| `OAUTH2_FAILURE_REDIRECT` | no | `${FRONTEND_URL}/auth/error` | post-login failure |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:5173` | comma-separated allowed origins; **no `*` in production** |
| `SESSION_COOKIE_SECURE` | no | `false` | `true` in production (HTTPS) |
| `JUDGE0_API_URL` | no | `https://judge0-ce.p.rapidapi.com` | Judge0 base URL (or self-hosted `http://localhost:2358`) |
| `JUDGE0_API_KEY` | no | – | Judge0 RapidAPI key (`X-RapidAPI-Key`); **backend-only, never sent to frontend** |
| `JUDGE0_API_HOST` | no | `judge0-ce.p.rapidapi.com` | `X-RapidAPI-Host` |
| `JUDGE0_AUTH_TOKEN` | no | – | self-hosted Judge0 `X-Auth-Token` |
| `JUDGE0_AUTH_USER` | no | – | self-hosted Judge0 `X-Auth-User` |
| `JUDGE0_POLL_INTERVAL_MS` | no | `1000` | result polling interval |
| `JUDGE0_MAX_POLL_ATTEMPTS` | no | `60` | max poll attempts |
| `JUDGE0_REQUEST_TIMEOUT_MS` | no | `15000` | Judge0 HTTP timeout |

See `src/main/resources/application-example.properties`. **Never commit real secrets.**

---

## Judge0 configuration (code execution)

- All Judge0 communication is **backend-only**; the API key is never exposed to the frontend; **submitted code is never executed inside Spring Boot**; results are never trusted from the frontend.
- **Judge0 CE via RapidAPI**: `JUDGE0_API_URL=https://judge0-ce.p.rapidapi.com`, `JUDGE0_API_KEY=...`, `JUDGE0_API_HOST=judge0-ce.p.rapidapi.com`.
- **Self-hosted Judge0**: `JUDGE0_API_URL=http://localhost:2358`, optional `JUDGE0_AUTH_TOKEN` / `JUDGE0_AUTH_USER`, no RapidAPI key.
- Language → Judge0 `language_id` mapping in `ProgrammingLanguage` (e.g. `JAVA`=62, `PYTHON`=71, `CPP`=54, `C`=50, `JAVASCRIPT`=63, `CSHARP`=51, `GO`=60, `RUST`=73, `KOTLIN`=78, `SWIFT`=83, `RUBY`=72, `PHP`=68, `TYPESCRIPT`=74). Language is validated; problem `supportedLanguages` restricts allowed languages.
- **Execution limits enforced**: per-problem `timeLimit` (s) → `cpu_time_limit`/`wall_time_limit`; `memoryLimit` (MB→KB) → `memory_limit`; `max_processes_and_or_threads=1`; `enable_network=false`.
- **Async**: `POST /api/submissions` returns `PENDING`; `SubmissionProcessor` (`@Async`, `submissionExecutor`) creates one Judge0 submission per test case (`wait=false`), **polls** `GET /submissions/{token}` until terminal (`IN_QUEUE`/`PROCESSING`→retry), maps status, compares output, persists verdict. 
- **Judge0 status mapping**: `3 Accepted`→ran-ok(output then compared), `4`→`WRONG_ANSWER`, `5`→`TIME_LIMIT_EXCEEDED`, `6`→`COMPILATION_ERROR`, `7-12`→`RUNTIME_ERROR`, `13`→`INTERNAL_ERROR`, `14`→`INTERNAL_ERROR`, queued/processing→keep polling. Output matching ignores trailing whitespace/blank lines/CRLF. Hidden test cases are used **only** for evaluation and **never** returned.
- **Verdicts**: `ACCEPTED, WRONG_ANSWER, TIME_LIMIT_EXCEEDED, RUNTIME_ERROR, COMPILATION_ERROR, PENDING, INTERNAL_ERROR`. Judge0 HTTP/transport errors → `Judge0Exception` (`INTERNAL_ERROR` verdict + `FAILED` status; API returns 502 `Judge0Exception`).

---

## Running the backend

```bash
# Windows PowerShell
$env:DB_PASSWORD='your_mysql_root_password'
$env:JWT_SECRET='<openssl rand -base64 48 output>'
$env:GOOGLE_CLIENT_ID='....apps.googleusercontent.com'
$env:GOOGLE_CLIENT_SECRET='...'
# optional:
$env:FRONTEND_URL='http://localhost:5173'
$env:JUDGE0_API_URL='https://judge0-ce.p.rapidapi.com'
$env:JUDGE0_API_KEY='...'

.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
export DB_PASSWORD=... JWT_SECRET=... GOOGLE_CLIENT_ID=... GOOGLE_CLIENT_SECRET=...
./mvnw spring-boot:run
```

Or package + run:

```bash
.\mvnw.cmd clean package            # runs tests
java -jar target/duelcode-backend-0.0.1-SNAPSHOT.jar
```

**Tests** (no real MySQL / Google / Judge0 needed; H2 + dummy secrets + mocks):

```bash
.\mvnw.cmd test                     # 100+ unit + integration tests
.\mvnw.cmd clean verify
```

App available at `http://localhost:8080`. Health: `GET /api/problems` requires a JWT (protected); `GET /oauth2/authorization/google` starts login.

---

## API endpoints

Base `http://localhost:8080`. `Authorization: Bearer <JWT>`. Success envelope `{success,status,message,data,timestamp}`; errors `{success:false,status,message,data,timestamp}` (`GlobalExceptionHandler`).

### Authentication
| Method | Path | Auth | Notes |
|--------|------|------|-------|
| `GET` | `/oauth2/authorization/google` | public | start Google OAuth2 (state generated + verified) |
| `GET` | `/login/oauth2/code/google` | public | OAuth2 callback (provider) |
| `POST` | `/api/auth/logout` | any | revoke JWT `jti` |
| `GET` | `/api/auth/me` | JWT | current user (non-sensitive) |

### Users
| Method | Path | Auth |
|--------|------|------|
| `GET` | `/api/users/me` | JWT |
| `PUT` | `/api/users/me` | JWT (self; no role change) |
| `GET` | `/api/users` | `ROLE_ADMIN` |
| `GET` | `/api/users/{id}` | JWT |
| `GET` | `/api/users/exists?email=` | JWT |
| `DELETE` | `/api/users/{id}` | `ROLE_ADMIN` (deactivate) |

### Problems
| Method | Path | Auth |
|--------|------|------|
| `GET` | `/api/problems?page=&size=&sort=field,asc|desc&difficulty=EASY|MEDIUM|HARD&title=` | JWT |
| `GET` | `/api/problems/{id}` | JWT (no hidden test cases) |
| `POST` | `/api/problems` | `ROLE_ADMIN` |
| `PUT` | `/api/problems/{id}` | `ROLE_ADMIN` |
| `DELETE` | `/api/problems/{id}` | `ROLE_ADMIN` |

### Test cases (hidden never returned publicly)
| Method | Path | Auth |
|--------|------|------|
| `GET` | `/api/testcases/problem/{problemId}` | JWT (samples only) |
| `GET` | `/api/testcases/problem/{problemId}/all` | `ROLE_ADMIN` |
| `GET` | `/api/testcases/{id}` | JWT sample / admin hidden |
| `POST` | `/api/testcases` | `ROLE_ADMIN` |
| `PUT` | `/api/testcases/{id}` | `ROLE_ADMIN` |
| `DELETE` | `/api/testcases/{id}` | `ROLE_ADMIN` |

### Submissions
| Method | Path | Auth |
|--------|------|------|
| `POST` | `/api/submissions` `{problemId,sourceCode,programmingLanguage,contestId?}` | JWT (async Judge0) |
| `GET` | `/api/submissions` | JWT (own history) |
| `GET` | `/api/submissions/{id}` | owner / `ROLE_ADMIN` |
| `GET` | `/api/submissions/user/{userId}` | self / `ROLE_ADMIN` |
| `GET` | `/api/submissions/problem/{problemId}` | `ROLE_ADMIN` |

### Contests
| Method | Path | Auth |
|--------|------|------|
| `GET` | `/api/contests?status=&page=&size=` | JWT |
| `GET` | `/api/contests/{id}` | JWT |
| `POST` | `/api/contests` `{title,description,startTime,endTime,problemIds}` | `ROLE_ADMIN` |
| `PUT` | `/api/contests/{id}` | `ROLE_ADMIN` |
| `PATCH` | `/api/contests/{id}/status?status=` | `ROLE_ADMIN` |
| `DELETE` | `/api/contests/{id}` | `ROLE_ADMIN` |
| `POST` | `/api/contests/{id}/register` | JWT |
| `POST` | `/api/contests/{id}/unregister` | JWT |

### Leaderboard
| Method | Path | Auth |
|--------|------|------|
| `GET` | `/api/leaderboard` | JWT |
| `GET` | `/api/leaderboard/contest/{contestId}` | JWT |

**Leaderboard scoring:** score = number of distinct `ACCEPTED` problems. Consistent tie-break: score DESC → total ACCEPTED count ASC → earliest `lastAcceptedAt` ASC → `userId` ASC. Contest board restricted to contest submissions within `[startTime,endTime]`. Efficient `GROUP BY` queries.

### Errors
`404 ResourceNotFoundException`, `400 InvalidRequest/validation`, `401 unauthorized/JWT/OAuth2`, `403 forbidden`, `409 DataIntegrityViolation`, `500 DataAccess/internal`, `502 Judge0`, code-execution errors. `@RestControllerAdvice`.

---

## Frontend connection

Frontend framework in this repo is external; nothing under frontend paths is modified.

- Base URL `http://localhost:8080`. CORS allows `FRONTEND_URL` / `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173`, e.g. Vite React) with credentials; `GET/POST/PUT/PATCH/DELETE/OPTIONS`; any headers; `Authorization` exposed. **No wildcard origin in production.**
- **Login**: `window.location.href = 'http://localhost:8080/oauth2/authorization/google'`.
- **Callback** route `/auth/callback`: read `?token`, store JWT (memory / secure storage; not localStorage if XSS-concerned), send `Authorization: Bearer <token>`.
- **Failure** route `/auth/error`.
- **Logout**: `POST /api/auth/logout` with Bearer, then drop token.
- API JSON uses `snake`-free camelCase; problems have no hidden test cases; submissions expose verdict not hidden data.
- Send `credentials: 'include'` only if relying on session cookies for the OAuth2 handshake; API itself is stateless JWT.

---

## Implementation order (as required)

1. **Phase 1:** inspect project → Spring Boot 3.4.1 Maven project → dependencies → MySQL → **Google OAuth2** → **JWT** → Spring Security → user registration/login. *(implemented + tested first)*
2. **Phase 2:** user management → roles (`ROLE_USER`/`ROLE_ADMIN`) → problem management → test case management (hidden tests protected).
3. **Phase 3:** **Judge0** integration → code submission → async execution result processing.
4. **Phase 4:** contest management → leaderboard → efficient queries.
5. **Phase 5:** unit + integration tests → documentation.

---

## Security notes

- No hardcoded Google client secret, JWT secret, DB password, or Judge0 API key; all via env vars.
- No passwords / OAuth tokens / JWT secrets / Judge0 keys in any API response or DTO.
- Roles never trusted from user input; server-side assignment; `ROLE_USER` default.
- Hidden test cases never exposed; evaluation uses them backend-only.
- Judge0 execution sandboxed; `enable_network=false`; time + memory limits; never run user code in-app.
- CORS not wildcard; secure session cookies; OAuth2 `state`; account-status enforcement; logout revocation.
- DB via Spring Data JPA/Hibernate; transactions; FK constraints; indexes; unique constraints.

---

## Remaining / production notes

- `TokenBlacklistService` is in-memory; replace with **Redis** (shared) for multi-node; add refresh-token rotation if needed.
- `spring.jpa.hibernate.ddl-auto=update`; use `validate` + managed migrations (**Flyway/Liquibase**) in production.
- `logging.level.org.hibernate.SQL=INFO`; lower in production. `spring.jpa.show-sql=true` per requirement; disable in prod.
- Judge0 availability + a reachable MySQL are runtime prerequisites; tests mock Judge0 and use H2.
- Admin promotion (grant `ROLE_ADMIN`) is DB-seeded; no public endpoint elevates roles.


## Question Bank + Judge0 (DuelCode large question bank)

### Question bank seeding
- 300+ original questions across 15 modules, structured JSON at `src/main/resources/question-bank/questions.json`.
- Regenerate with Python 3: `python scripts/bank/generate_question_bank.py` (computes test outputs with reference solutions).
- Auto-imported on startup (idempotent, `duelcode.question-bank.import-on-startup=true`, batch `duelcode.question-bank.batch-size=50`).
- Manual batched admin import: `POST /api/admin/questions/import?batchSize=50` (ROLE_ADMIN) -> `{inserted, skipped, rejected, totalProcessed, errors}`.
- Question APIs: `GET /api/questions`, `GET /api/questions/{id}`, `GET /api/questions/slug/{slug}`, `GET /api/questions/module/{moduleId}`, `GET /api/questions/{id}/testcases` (public samples only; hidden never exposed). Existing `/api/problems` unchanged.

### Judge0 code execution (backend-only)
- `GET /api/languages` -> supported languages with REAL Judge0 ids fetched from Judge0 `GET /languages` (cached in-memory + `supported_languages` table). Nothing hardcoded; no credentials exposed.
- `POST /api/code/run` `{sourceCode, languageId, input}` -> `{stdout, stderr, compileOutput, status, statusId, time, memory, token}`. Custom input only; hidden tests NOT run.
- `POST /api/code/submit` `{questionId, sourceCode, languageId}` -> final verdict `{verdict, passedTestCases, totalTestCases, executionTime, memoryUsed, ...}`. Runs visible + hidden tests from MySQL; stores submission history + per-test results; never returns hidden test data. Existing async `POST /api/submissions` unchanged. `GET /api/submissions/{id}`, `GET /api/submissions/history`.
- Supported languages: **C, C++, Java, Python 3, JavaScript (Node.js)** where available on the Judge0 instance.
- Code always runs in Judge0's sandbox (never on this server); CPU/memory limits; request-size limits; per-user rate limit; auth required. Bounded polling with backoff; `wait=true` not used. Batch submissions where appropriate. Evaluation policy `judge0.evaluation-policy=RUN_ALL_TESTS|STOP_ON_FIRST_FAILURE`.
- Env: `JUDGE0_BASE_URL`, `JUDGE0_API_KEY`, `JUDGE0_API_HOST` (+ optional `JUDGE0_AUTH_TOKEN`, `JUDGE0_AUTH_USER`, `JUDGE0_REQUEST_TIMEOUT_MS`, `JUDGE0_POLL_INTERVAL_MS`, `JUDGE0_MAX_POLL_ATTEMPTS`). See `.env.example`.

### OAuth2 (Google) - optional
Google OAuth2 is OPTIONAL; app starts without `GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET`. To enable: set both env vars + `OAUTH2_REDIRECT_URI` (default `http://localhost:8080/login/oauth2/code/google`); frontend callback `${FRONTEND_URL}/auth/callback`. Frontend Google button -> `/oauth2/authorization/google`.
