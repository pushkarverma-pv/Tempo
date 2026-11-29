package com.goaltracker.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CsrfUtilTest {

    @Test
    void generatedTokensAreUnpredictableAndValidateOnlyForSameSessionValue() {
        String firstSessionToken = CsrfUtil.generateToken();
        String secondSessionToken = CsrfUtil.generateToken();

        assertNotEquals(firstSessionToken, secondSessionToken);
        assertTrue(CsrfUtil.isValidToken(firstSessionToken, firstSessionToken));
        assertFalse(CsrfUtil.isValidToken(firstSessionToken, secondSessionToken));
        assertFalse(CsrfUtil.isValidToken(firstSessionToken, null));
        assertFalse(CsrfUtil.isValidToken(null, firstSessionToken));
    }
}
