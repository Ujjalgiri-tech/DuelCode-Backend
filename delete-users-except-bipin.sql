-- ============================================================
-- Delete all user records and related foreign keys except Bipin@gmail.com
-- Run against the `duelcode` database.
-- ============================================================

-- Safety check: Show what users will be affected
SELECT '--- Users that will be deleted (excluding Bipin@gmail.com) ---';
SELECT id, email, username, account_status FROM users WHERE email != 'Bipin@gmail.com' ORDER BY email;
SELECT '--- Total users to delete: ' + COUNT(*) AS cnt FROM users WHERE email != 'Bipin@gmail.com';

-- ============================================================
-- Step 1: Delete from child tables first (due to foreign key constraints)
-- ============================================================

-- 1. Delete from user_roles (join table for user-role many-to-many)
DELETE ur FROM user_roles ur
INNER JOIN users u ON ur.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 2. Delete from user_skill_profiles
DELETE usp FROM user_skill_profiles usp
INNER JOIN users u ON usp.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 3. Delete from user_levels
DELETE ul FROM user_levels ul
INNER JOIN users u ON ul.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 4. Delete from topic_skills
DELETE ts FROM topic_skills ts
INNER JOIN users u ON ts.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 5. Delete from submissions
DELETE s FROM submissions s
INNER JOIN users u ON s.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 6. Delete from question_recommendations
DELETE qr FROM question_recommendations qr
INNER JOIN users u ON qr.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 7. Delete from user_preferences
DELETE up FROM user_preferences up
INNER JOIN users u ON up.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 8. Delete from email_verification (OTP verification records) for non-Bipin users
DELETE ev FROM email_verification ev
INNER JOIN users u ON ev.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 9. Delete from level_evaluations
DELETE le FROM level_evaluations le
INNER JOIN users u ON le.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 10. Delete from learning_sessions
DELETE ls FROM learning_sessions ls
INNER JOIN users u ON ls.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 11. Delete from learning_attempts
DELETE la FROM learning_attempts la
INNER JOIN users u ON la.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 12. Delete from coding_sessions
DELETE cs FROM coding_sessions cs
INNER JOIN users u ON cs.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- 13. Delete from ai_question_generations
DELETE aq FROM ai_question_generations aq
INNER JOIN users u ON aq.user_id = u.id
WHERE u.email != 'Bipin@gmail.com';

-- ============================================================
-- Step 2: Finally, delete the user records themselves (except Bipin@gmail.com)
-- ============================================================

DELETE FROM users WHERE email != 'Bipin@gmail.com';

-- ============================================================
-- Verification: Show remaining data
-- ============================================================

-- Remaining users
SELECT '--- Remaining users ---';
SELECT id, email, username, account_status FROM users ORDER BY email;

-- Count of remaining users
SELECT '--- Total remaining users: ' + COUNT(*) AS cnt FROM users;

-- Verify Bipin account is intact
SELECT '--- Bipin account status ---';
SELECT id, email, username, account_status, email_verified, must_change_password FROM users WHERE email = 'Bipin@gmail.com';

-- Show remaining counts in child tables
SELECT 
    (SELECT COUNT(*) FROM users WHERE email = 'Bipin@gmail.com') AS bipin_user_count,
    (SELECT COUNT(*) FROM user_roles ur INNER JOIN users u ON ur.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_roles_count,
    (SELECT COUNT(*) FROM user_skill_profiles usp INNER JOIN users u ON usp.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_skill_profiles_count,
    (SELECT COUNT(*) FROM user_levels ul INNER JOIN users u ON ul.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_levels_count,
    (SELECT COUNT(*) FROM submissions s INNER JOIN users u ON s.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_submissions_count,
    (SELECT COUNT(*) FROM question_recommendations qr INNER JOIN users u ON qr.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_recommendations_count,
    (SELECT COUNT(*) FROM user_preferences up INNER JOIN users u ON up.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_preferences_count,
    (SELECT COUNT(*) FROM email_verification ev INNER JOIN users u ON ev.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_email_verification_count,
    (SELECT COUNT(*) FROM level_evaluations le INNER JOIN users u ON le.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_level_evaluations_count,
    (SELECT COUNT(*) FROM learning_sessions ls INNER JOIN users u ON ls.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_learning_sessions_count,
    (SELECT COUNT(*) FROM learning_attempts la INNER JOIN users u ON la.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_learning_attempts_count,
    (SELECT COUNT(*) FROM coding_sessions cs INNER JOIN users u ON cs.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_coding_sessions_count,
    (SELECT COUNT(*) FROM ai_question_generations aq INNER JOIN users u ON aq.user_id = u.id WHERE u.email = 'Bipin@gmail.com') AS bipin_ai_question_generations_count;