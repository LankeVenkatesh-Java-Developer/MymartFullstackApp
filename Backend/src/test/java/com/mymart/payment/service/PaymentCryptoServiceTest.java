package com.mymart.payment.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentCryptoServiceTest {

    private final PaymentCryptoService crypto = new PaymentCryptoService(
            "test-encryption-key-at-least-32-bytes-long!!");

    @Test
    void encryptDecrypt_roundTrip() {
        String secret = "rzp_test_super_secret_key_123";
        String encrypted = crypto.encrypt(secret);
        assertNotNull(encrypted);
        assertNotEquals(secret, encrypted);
        assertTrue(encrypted.startsWith("v1:"));
        assertEquals(secret, crypto.decrypt(encrypted));
    }

    @Test
    void encrypt_producesUniqueCiphertexts() {
        String secret = "same-secret";
        assertNotEquals(crypto.encrypt(secret), crypto.encrypt(secret));
    }

    @Test
    void decrypt_nullAndBlank_returnNull() {
        assertNull(crypto.decrypt(null));
        assertNull(crypto.decrypt("  "));
        assertNull(crypto.encrypt(null));
        assertNull(crypto.encrypt(""));
    }

    @Test
    void decrypt_legacyPlainValue_returnsAsIs() {
        assertEquals("plain-secret", crypto.decrypt("plain-secret"));
    }

    @Test
    void decrypt_tamperedValue_throws() {
        String encrypted = crypto.encrypt("secret");
        String tampered = encrypted.substring(0, encrypted.length() - 2) + "xx";
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(tampered));
    }
}
