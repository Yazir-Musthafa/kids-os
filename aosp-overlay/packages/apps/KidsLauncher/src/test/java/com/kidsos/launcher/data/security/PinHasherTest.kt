package com.kidsos.launcher.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun hashAndVerify_succeedsForMatchingPin_andFailsForWrongPin() {
        val hash1 = PinHasher.hashPin("4829")
        val hash2 = PinHasher.hashPin("4829")

        assertNotEquals("Salts must produce unique hashes", hash1, hash2)
        assertTrue(PinHasher.verifyPin("4829", hash1))
        assertTrue(PinHasher.verifyPin("4829", hash2))
        assertFalse(PinHasher.verifyPin("0000", hash1))
        assertFalse(PinHasher.verifyPin("4829", null))
        assertFalse(PinHasher.verifyPin("4829", "malformed"))
    }

    @Test
    fun pinFormatValidation_enforcesDigitsAndLength() {
        assertTrue(PinHasher.isValidPinFormat("1234"))
        assertTrue(PinHasher.isValidPinFormat("987654"))
        assertFalse(PinHasher.isValidPinFormat("123"))
        assertFalse(PinHasher.isValidPinFormat("12ab"))
    }
}
