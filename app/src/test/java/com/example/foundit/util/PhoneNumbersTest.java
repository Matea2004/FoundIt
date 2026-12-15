package com.example.foundit.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhoneNumbersTest {

    @Test
    public void emptyIsAllowedBecauseThePhoneIsOptional() {
        assertTrue(PhoneNumbers.isValidOrEmpty(""));
        assertTrue(PhoneNumbers.isValidOrEmpty("   "));
        assertTrue(PhoneNumbers.isValidOrEmpty(null));
        assertFalse(PhoneNumbers.isValid(""));
    }

    @Test
    public void acceptsLocalAndInternationalNumbers() {
        assertTrue(PhoneNumbers.isValid("070 555 010"));
        assertTrue(PhoneNumbers.isValid("+389 70 555 0101"));
        assertTrue(PhoneNumbers.isValid("+38970555010"));
        assertTrue(PhoneNumbers.isValid("  +389 70 555 0101  "));
    }

    @Test
    public void rejectsLettersAndOtherSymbols() {
        assertFalse(PhoneNumbers.isValid("070-555-010"));
        assertFalse(PhoneNumbers.isValid("call me"));
        assertFalse(PhoneNumbers.isValid("(070) 555 010"));
        assertFalse(PhoneNumbers.isValidOrEmpty("070 555 01x"));
    }

    @Test
    public void plusOnlyAtTheStart() {
        assertFalse(PhoneNumbers.isValid("389+70555010"));
        assertFalse(PhoneNumbers.isValid("++38970555010"));
    }

    @Test
    public void needsSixToFifteenDigits() {
        assertFalse(PhoneNumbers.isValid("12345"));
        assertTrue(PhoneNumbers.isValid("123456"));
        assertTrue(PhoneNumbers.isValid("123456789012345"));
        assertFalse(PhoneNumbers.isValid("1234567890123456"));
    }

    @Test
    public void cleanTrimsAndCollapsesSpaces() {
        assertEquals("+389 70 555", PhoneNumbers.clean("  +389   70 555 "));
        assertEquals("", PhoneNumbers.clean(null));
    }
}
