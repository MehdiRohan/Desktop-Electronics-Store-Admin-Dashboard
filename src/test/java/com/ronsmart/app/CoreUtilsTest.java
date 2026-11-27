package com.ronsmart.app;

import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.PasswordUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreUtilsTest {

    @Test
    void passwordHashingAndVerificationWorks() {
        String hash = PasswordUtil.hash("Admin@123");
        assertTrue(hash.startsWith("sha256:"));
        assertTrue(hash.length() <= 100);
        assertTrue(PasswordUtil.verify("Admin@123", hash));
        assertFalse(PasswordUtil.verify("wrong", hash));
        assertFalse(PasswordUtil.needsRehash(hash));
    }

    @Test
    void legacyPlaintextPasswordRemainsVerifiable() {
        assertTrue(PasswordUtil.verify("secret", "secret"));
        assertFalse(PasswordUtil.verify("other", "secret"));
        assertTrue(PasswordUtil.needsRehash("secret"));
    }

    @Test
    void currencyFormatterFormatsCleanly() {
        assertEquals("৳ 5,400", CurrencyFormatter.format(5400.0));
        assertEquals("৳ 1,250.50", CurrencyFormatter.format(1250.5));
        assertEquals("৳ 0", CurrencyFormatter.format(0));
    }
}
