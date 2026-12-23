package DuelCode_backend.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordPolicyTest {

    @Test
    void acceptsValidPasswordsAtLengthBoundsAndAllSpecialCharacters() {
        assertTrue(PasswordPolicy.isValid("DuelCode@123")); // 12 chars
        assertTrue(PasswordPolicy.isValid("Abcdef@1"));     // 8 chars
        assertTrue(PasswordPolicy.isValid("Abcdefghij@123")); // 14 chars
        assertTrue(PasswordPolicy.isValid("Pass@/1a"));
        assertTrue(PasswordPolicy.isValid("Pass$!1a"));
        assertTrue(PasswordPolicy.isValid("Pass&*1a"));
    }

    @Test
    void rejectsLengthBelowAndAboveBounds() {
        assertFalse(PasswordPolicy.isValid("Abc@123"));        // 7 chars
        assertFalse(PasswordPolicy.isValid("Duel@1"));         // 6 chars
        assertFalse(PasswordPolicy.isValid("Abcdefghij@1234")); // 15 chars
    }

    @Test
    void rejectsMissingCharacterClasses() {
        assertFalse(PasswordPolicy.isValid("abc123@@"));       // no uppercase
        assertFalse(PasswordPolicy.isValid("DUELCODE@123"));   // no lowercase
        assertFalse(PasswordPolicy.isValid("DuelCode@abc"));   // no number
        assertFalse(PasswordPolicy.isValid("DuelCode123"));    // no special
        assertFalse(PasswordPolicy.isValid("DuelCode#123"));   // disallowed special
        assertFalse(PasswordPolicy.isValid("DuelCode 123"));   // space not allowed
        assertFalse(PasswordPolicy.isValid(null));
    }

    @Test
    void oldUnsafePasswordExamplesAreRejected() {
        assertFalse(PasswordPolicy.isValid("abc123"));
        assertFalse(PasswordPolicy.isValid("duelcode@123"));
        assertFalse(PasswordPolicy.isValid("DUELCODE@123"));
        assertFalse(PasswordPolicy.isValid("DuelCode@abc"));
        assertFalse(PasswordPolicy.isValid("DuelCode123"));
        assertFalse(PasswordPolicy.isValid("Duel@1"));
    }
}
