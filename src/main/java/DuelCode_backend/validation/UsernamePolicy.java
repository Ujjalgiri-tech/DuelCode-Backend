package DuelCode_backend.validation;

import java.util.Locale;

/**
 * Authoritative username and display-name rules.
 *
 * Username: 1-10 alphabetic characters (letters only), no spaces, numbers or
 * special symbols. Full name: separate display-name field; letters with spaces
 * and common name punctuation are allowed, but digits-only values are rejected.
 */
public final class UsernamePolicy {

    /** Username regex: 1-10 alphabetic characters (A-Za-z only). */
    public static final String USERNAME_REGEX = "^[A-Za-z]{1,10}$";
    public static final String USERNAME_MESSAGE =
        "Username must be 1–10 letters only (no numbers, spaces or special characters)";

    public static boolean hasLetter(String username) {
        if (username == null) return false;
        return username.matches(".*[A-Za-z].*");
    }

    public static final String FULL_NAME_REGEX = "^[\\p{L}][\\p{L} .'-]*$";
    public static final String FULL_NAME_MESSAGE =
        "Full name must contain letters only (spaces, apostrophes, hyphens and dots are allowed)";

    private UsernamePolicy() {
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches(USERNAME_REGEX);
    }

    public static boolean isValidFullName(String fullName) {
        return fullName != null && !fullName.isBlank() && fullName.length() <= 200
            && fullName.trim().matches(FULL_NAME_REGEX);
    }

    /** Letters-only base derived from an email local part, at most 8 characters. */
    public static String baseFromEmail(String email) {
        String local = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        int at = local.indexOf('@');
        if (at >= 0) local = local.substring(0, at);
        String letters = local.replaceAll("[^a-z]", "");
        if (letters.isEmpty()) letters = "user";
        return letters.length() > 8 ? letters.substring(0, 8) : letters;
    }

    /** Random fallback when every short suffix is taken. */
    public static String randomLetters(int length) {
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append((char) ('a' + random.nextInt(26)));
        }
        return sb.toString();
    }
}
