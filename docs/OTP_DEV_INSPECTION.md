# Local development OTP inspection

Production stores only BCrypt OTP hashes. The plaintext code is never logged
and never returned by registration, login, or password-reset responses.

## Enable local inspection

Local inspection needs **both** conditions:

1. Active Spring profile is `dev` or `local`.
2. `otp.dev-exposure.enabled=true` is set for that profile.

`application-dev.properties` already sets `otp.dev-exposure.enabled=true`.
The default in `application.properties` is `false`, so production stays safe.
Never set `OTP_DEV_EXPOSURE=true` in production.

Run the backend with the dev profile (PowerShell):

```powershell
cd C:\Users\Dell\OneDrive\Desktop\DuelCode\DuelCode_Backend
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
```

When this mode is active, the `dev_otp_code` column in the
`email_verification` table holds the current 6-digit code. It is cleared when
the code is consumed. In every other mode it stays `NULL`.

## Inspect the local database

```powershell
mysql -u root -p duelcode -e "SELECT id, email, purpose, created_at, expires_at, consumed_at, attempts, dev_otp_code FROM email_verification ORDER BY created_at DESC LIMIT 10;"
```

Audit history is stored separately in `otp_verification`:

```powershell
mysql -u root -p duelcode -e "SELECT id, otp_id, email, purpose, status, attempted_at, failure_reason FROM otp_verification ORDER BY attempted_at DESC LIMIT 20;"
```

## Admin-only dev API

Available only with the `dev` or `local` profile, and only for `ROLE_ADMIN`:

```powershell
# Use an admin JWT. Plain devOtpCode appears only when dev exposure is active.
curl.exe -H "Authorization: Bearer <ADMIN_JWT>" "http://localhost:8080/api/dev/otp?email=you@example.com"

# Verification audit (safe metadata only)
curl.exe -H "Authorization: Bearer <ADMIN_JWT>" "http://localhost:8080/api/dev/otp/audit?email=you@example.com"
```

Ordinary users cannot call these endpoints. Without the dev/local profile,
the endpoints do not exist. OTP values are never written to logs.
