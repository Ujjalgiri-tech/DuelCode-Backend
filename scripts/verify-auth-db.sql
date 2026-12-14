-- ============================================================
-- DuelCode - Database verification queries (safe: NO plaintext
-- passwords, NO plaintext OTPs, NO OTP hashes are selected)
-- Run against the `duelcode` database.
-- ============================================================

-- 1. Users with roles and verification status
SELECT
  u.id,
  u.username,
  u.full_name,
  u.email,
  u.email_verified,
  u.must_change_password,
  u.account_status,
  u.google_id IS NOT NULL AS linked_google,
  u.password IS NOT NULL AS has_password,
  (u.password LIKE '$2a$%' OR u.password LIKE '$2b$%') AS password_is_bcrypt,
  GROUP_CONCAT(r.name) AS roles,
  u.created_at
FROM users u
LEFT JOIN user_roles ur ON ur.user_id = u.id
LEFT JOIN roles r ON r.id = ur.role_id
GROUP BY u.id
ORDER BY u.id;

-- 2. Roles table
SELECT * FROM roles ORDER BY id;

-- 3. User-role relationship counts
SELECT r.name AS role_name, COUNT(*) AS user_count
FROM user_roles ur
JOIN roles r ON r.id = ur.role_id
GROUP BY r.name;

-- 4. OTP verification metadata (NO otp_hash, NO plaintext OTP)
SELECT
  ev.id,
  ev.user_id,
  ev.email,
  ev.purpose,
  ev.attempts,
  ev.expires_at,
  ev.created_at,
  ev.verified_at,
  ev.consumed_at,
  ev.consumed_at IS NOT NULL AS consumed,
  ev.expires_at < NOW() AS expired,
  (ev.consumed_at IS NULL AND ev.expires_at > NOW()) AS active
FROM email_verification ev
ORDER BY ev.created_at DESC
LIMIT 50;

-- 5. Duplicate email prevention (should return 0 rows)
SELECT email, COUNT(*) AS cnt
FROM users
GROUP BY email
HAVING COUNT(*) > 1;

-- 6. Duplicate username prevention (should return 0 rows)
SELECT username, COUNT(*) AS cnt
FROM users
GROUP BY username
HAVING COUNT(*) > 1;

-- 7. Admin account check (never shows password)
SELECT id, username, email, account_status, email_verified,
       must_change_password, password LIKE '$2a$%' AS bcrypt_hashed
FROM users
WHERE email = 'admin@gmail.com';

-- 8. Unverified accounts that cannot log in with password
SELECT id, email, account_status, email_verified
FROM users
WHERE email_verified = 0;

-- 9. Table presence check
SHOW TABLES LIKE 'email_verification';
SHOW TABLES LIKE 'users';
SHOW TABLES LIKE 'roles';
SHOW TABLES LIKE 'user_roles';
