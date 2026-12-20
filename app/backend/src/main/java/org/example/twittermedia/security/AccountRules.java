package org.example.twittermedia.security;

import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Kayıt ve profil alanlarının kuralları. Hata mesajları doğrudan kullanıcıya gösterilir.
 * Aynı kurallar index.html'deki formda da (js/auth.js) anlık uygulanır; asıl karar burada verilir.
 */
public final class AccountRules {

    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 20;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 64;      // BCrypt 72 baytı aşanı sessizce keser; çok baytlı harf payı
    public static final int DISPLAY_NAME_MAX = 50;
    public static final int LOCATION_MAX = 30;
    public static final int WEBSITE_MAX = 100;
    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 120;

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]+$");
    // Pratik e-posta kuralı: yerel kısım, @, en az bir nokta içeren alan adı, 2+ harfli uzantı
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*\\.[A-Za-z]{2,24}$");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}\\p{Cf}]");
    private static final Set<String> RESERVED = Set.of(
            "admin", "administrator", "root", "system", "destek", "support", "moderator", "moderasyon",
            "hakem", "hakem_asistan", "mizan", "twitter", "x", "null", "undefined", "me", "home");

    private AccountRules() {
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeUsername(String username) {
        if (username == null) return null;
        String u = username.trim();
        return u.startsWith("@") ? u.substring(1) : u;
    }

    public static void validateEmail(String email) {
        if (email == null || email.isBlank()) fail("E-posta adresi gerekli.");
        if (email.length() > 254 || !EMAIL.matcher(email).matches() || email.contains(".."))
            fail("Geçerli bir e-posta adresi girin (ör. ad@ornek.com).");
        if (email.endsWith("@bot.local")) fail("Bu e-posta adresi kullanılamaz.");
    }

    public static void validateUsername(String username) {
        if (username == null || username.isBlank()) fail("Kullanıcı adı gerekli.");
        if (username.length() < USERNAME_MIN || username.length() > USERNAME_MAX)
            fail("Kullanıcı adı " + USERNAME_MIN + "-" + USERNAME_MAX + " karakter olmalı.");
        if (!USERNAME.matcher(username).matches())
            fail("Kullanıcı adında yalnızca harf (Türkçe karakter olmadan), rakam ve alt çizgi (_) olabilir.");
        if (username.chars().allMatch(Character::isDigit)) fail("Kullanıcı adı yalnızca rakamdan oluşamaz.");
        if (RESERVED.contains(username.toLowerCase(Locale.ROOT))) fail("Bu kullanıcı adı ayrılmış, başka bir ad seçin.");
    }

    public static void validatePassword(String password, String username, String email) {
        if (password == null || password.isEmpty()) fail("Şifre gerekli.");
        if (password.length() < PASSWORD_MIN) fail("Şifre en az " + PASSWORD_MIN + " karakter olmalı.");
        if (password.length() > PASSWORD_MAX) fail("Şifre en fazla " + PASSWORD_MAX + " karakter olabilir.");
        if (!password.equals(password.strip())) fail("Şifre boşlukla başlayamaz ya da bitemez.");
        if (password.chars().noneMatch(Character::isLowerCase)) fail("Şifrede en az bir küçük harf olmalı.");
        if (password.chars().noneMatch(Character::isUpperCase)) fail("Şifrede en az bir büyük harf olmalı.");
        if (password.chars().noneMatch(Character::isDigit)) fail("Şifrede en az bir rakam olmalı.");
        String lower = password.toLowerCase(Locale.ROOT);
        if (username != null && username.length() >= 3 && lower.contains(username.toLowerCase(Locale.ROOT)))
            fail("Şifre kullanıcı adını içeremez.");
        if (email != null && email.contains("@")) {
            String local = email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT);
            if (local.length() >= 3 && lower.contains(local)) fail("Şifre e-posta adresinizi içeremez.");
        }
    }

    /** Görünen adı temizler (kontrol karakterleri, baş/son boşluk) ve doğrular. */
    public static String cleanDisplayName(String displayName) {
        String d = displayName == null ? "" : CONTROL.matcher(displayName).replaceAll("").strip();
        if (d.isEmpty()) fail("Görünen ad gerekli.");
        if (d.length() > DISPLAY_NAME_MAX) fail("Görünen ad en fazla " + DISPLAY_NAME_MAX + " karakter olabilir.");
        return d;
    }

    public static void validateBirthDate(LocalDate birthDate) {
        if (birthDate == null) fail("Doğum tarihi gerekli.");
        LocalDate today = LocalDate.now();
        if (birthDate.isAfter(today)) fail("Doğum tarihi gelecekte olamaz.");
        int age = Period.between(birthDate, today).getYears();
        if (age < MIN_AGE) fail("Kaydolmak için en az " + MIN_AGE + " yaşında olmalısınız.");
        if (age > MAX_AGE) fail("Geçerli bir doğum tarihi girin.");
    }

    /** Profil: konum. Null: değiştirme. */
    public static String cleanLocation(String location) {
        if (location == null) return null;
        String l = CONTROL.matcher(location).replaceAll("").strip();
        if (l.length() > LOCATION_MAX) fail("Konum en fazla " + LOCATION_MAX + " karakter olabilir.");
        return l;
    }

    /** Profil: yalnızca http(s) bağlantısı. Boş: siler. Null: değiştirme. */
    public static String cleanWebsite(String website) {
        if (website == null) return null;
        String w = website.strip();
        if (w.isEmpty()) return "";
        if (!w.matches("(?i)^https?://.*")) w = "https://" + w;
        if (w.length() > WEBSITE_MAX) fail("Web sitesi en fazla " + WEBSITE_MAX + " karakter olabilir.");
        try {
            java.net.URI uri = new java.net.URI(w);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!(scheme.equals("http") || scheme.equals("https")) || uri.getHost() == null || !uri.getHost().contains("."))
                fail("Geçerli bir web sitesi girin (ör. https://ornek.com).");
        } catch (java.net.URISyntaxException e) {
            fail("Geçerli bir web sitesi girin (ör. https://ornek.com).");
        }
        return w;
    }

    public static String cleanBio(String bio) {
        if (bio == null) return null;
        String b = bio.replaceAll("[\\p{Cntrl}&&[^\\n]]", "").strip();
        if (b.length() > 160) fail("Bio en fazla 160 karakter olabilir.");
        return b;
    }

    private static void fail(String message) {
        throw new IllegalArgumentException(message);
    }
}
