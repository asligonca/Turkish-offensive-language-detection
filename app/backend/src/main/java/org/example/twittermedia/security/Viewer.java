package org.example.twittermedia.security;

/**
 * İsteği yapan (giriş yapmış) kullanıcının id'si; ActiveUserInterceptor her istekte doldurur, sonunda temizler.
 * Böylece tweet listeleri hangi uçtan gelirse gelsin "beğendim / retweetledim / kaydettim" durumu doğru döner.
 */
public final class Viewer {
    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    private Viewer() {}

    public static Long id() { return CURRENT.get(); }

    static void set(Long id) { CURRENT.set(id); }

    static void clear() { CURRENT.remove(); }
}
