package org.example.twittermedia.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Kayıt / profil kuralları: e2e saldırı testinde bulunan açıkların geri gelmemesi için. */
class AccountRulesTest {

    @ParameterizedTest
    @ValueSource(strings = {"ab", "a b", "ali!", "12345", "admin", "Hakem", "xxxxxxxxxxxxxxxxxxxxx", "çağrı"})
    void invalidUsernames(String u) {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateUsername(u));
    }

    @Test
    void validUsername() {
        assertDoesNotThrow(() -> AccountRules.validateUsername("ali_2024"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc@", "@x.com", "a..b@x.com", "a@b", "a b@x.com", "bot@bot.local"})
    void invalidEmails(String e) {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateEmail(e));
    }

    @Test
    void emailIsNormalized() {
        assertEquals("ali@ornek.com", AccountRules.normalizeEmail("  Ali@Ornek.COM "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"kisa1A", "abcdefgh1", "ABCDEFGH1", "Abcdefghi", " Abcdefg1", "aliveli_Ab1"})
    void weakPasswords(String p) {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validatePassword(p, "aliveli_", "ali@ornek.com"));
    }

    @Test
    void strongPassword() {
        assertDoesNotThrow(() -> AccountRules.validatePassword("Deneme.Sifre9", "aliveli", "ali@ornek.com"));
    }

    @Test
    void birthDateRules() {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateBirthDate(null));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateBirthDate(LocalDate.now().plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateBirthDate(LocalDate.now().minusYears(17)));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.validateBirthDate(LocalDate.now().minusYears(121)));
        assertDoesNotThrow(() -> AccountRules.validateBirthDate(LocalDate.now().minusYears(25)));
    }

    @Test
    void websiteOnlyHttp() {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.cleanWebsite("javascript:alert(1)"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.cleanWebsite("data:text/html,x"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.cleanWebsite("localhost"));
        assertEquals("https://ornek.com", AccountRules.cleanWebsite("ornek.com"));
        assertEquals("http://ornek.com/a", AccountRules.cleanWebsite("http://ornek.com/a"));
    }
}
