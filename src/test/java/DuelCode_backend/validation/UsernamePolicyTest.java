package DuelCode_backend.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UsernamePolicyTest {

    @Test
    void acceptsLettersOnlyUpToTenCharacters() {
        assertTrue(UsernamePolicy.isValidUsername("U"));
        assertTrue(UsernamePolicy.isValidUsername("Ujjal"));
        assertTrue(UsernamePolicy.isValidUsername("Bipin"));
        assertTrue(UsernamePolicy.isValidUsername("Developer"));
        assertTrue(UsernamePolicy.isValidUsername("Abcdefghij")); // 10
    }

    @Test
    void rejectsNumbersSpacesSymbolsAndLongNames() {
        assertFalse(UsernamePolicy.isValidUsername("1"));
        assertFalse(UsernamePolicy.isValidUsername("12"));
        assertFalse(UsernamePolicy.isValidUsername("123"));
        assertFalse(UsernamePolicy.isValidUsername("Ujjal123"));
        assertFalse(UsernamePolicy.isValidUsername("User_1"));
        assertFalse(UsernamePolicy.isValidUsername("User@123"));
        assertFalse(UsernamePolicy.isValidUsername("User Name"));
        assertFalse(UsernamePolicy.isValidUsername("Abcdefghijk")); // 11
        assertFalse(UsernamePolicy.isValidUsername(""));
        assertFalse(UsernamePolicy.isValidUsername(null));
    }

    @Test
    void fullNameAllowsReasonableNamesButNotDigits() {
        assertTrue(UsernamePolicy.isValidFullName("Ujjal"));
        assertTrue(UsernamePolicy.isValidFullName("Ujjal Giri"));
        assertTrue(UsernamePolicy.isValidFullName("O'Brien"));
        assertTrue(UsernamePolicy.isValidFullName("Jean-Luc Picard"));
        assertFalse(UsernamePolicy.isValidFullName("1"));
        assertFalse(UsernamePolicy.isValidFullName("123"));
        assertFalse(UsernamePolicy.isValidFullName("User123"));
        assertFalse(UsernamePolicy.isValidFullName("Jane@Doe"));
        assertFalse(UsernamePolicy.isValidFullName("   "));
    }

    @Test
    void generatedUsernameBaseIsLettersOnlyAndShort() {
        assertEquals("ujjalgir", UsernamePolicy.baseFromEmail("ujjal.giri@example.com")); // truncated to 8
        assertEquals("user", UsernamePolicy.baseFromEmail("12345@example.com"));
        assertTrue(UsernamePolicy.isValidUsername(UsernamePolicy.baseFromEmail("u@example.com")));
        assertTrue(UsernamePolicy.isValidUsername(UsernamePolicy.baseFromEmail("a@b.com") + "ab"));
    }
}
