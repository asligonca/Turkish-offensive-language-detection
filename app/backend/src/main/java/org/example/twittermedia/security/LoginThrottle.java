package org.example.twittermedia.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kaba kuvvet koruması (bellek içi): aynı e-postaya {@value #MAX_FAILURES} yanlış şifreden sonra
 * {@link #LOCK} süresince giriş denenemez; aynı IP'den çok sayıda başarısız deneme de kilitlenir.
 * Tek sunucu için yeterli; birden çok sunucuda ortak bir depo (Redis vb.) gerekir.
 */
@Component
public class LoginThrottle {

    static final int MAX_FAILURES = 5;
    static final int MAX_IP_FAILURES = 30;
    static final Duration LOCK = Duration.ofMinutes(15);

    private record Entry(int failures, Instant lockedUntil, Instant firstFailure) {
    }

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    /** Kilitliyse kalan süre (dakika, en az 1), değilse 0. */
    public long minutesLocked(String email, String ip) {
        return Math.max(remaining("e:" + email), remaining("i:" + ip));
    }

    private long remaining(String key) {
        Entry e = entries.get(key);
        if (e == null || e.lockedUntil() == null) return 0;
        Duration left = Duration.between(Instant.now(), e.lockedUntil());
        if (left.isNegative()) {
            entries.remove(key);
            return 0;
        }
        return Math.max(1, (left.toSeconds() + 59) / 60);
    }

    public void failure(String email, String ip) {
        bump("e:" + email, MAX_FAILURES);
        bump("i:" + ip, MAX_IP_FAILURES);
    }

    private void bump(String key, int max) {
        entries.compute(key, (k, e) -> {
            Instant now = Instant.now();
            // 15 dakikadan eski başarısızlıklar sayılmaz
            if (e == null || (e.lockedUntil() == null && e.firstFailure().plus(LOCK).isBefore(now))) {
                e = new Entry(0, null, now);
            }
            int n = e.failures() + 1;
            return new Entry(n, n >= max ? now.plus(LOCK) : null, e.firstFailure());
        });
    }

    public void success(String email) {
        entries.remove("e:" + email);
    }

    public void reset() {
        entries.clear();
    }
}
