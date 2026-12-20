package org.example.twittermedia.landing;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.TckBilgi;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tanıtım sayfası: "/" giriş yapmamış ziyaretçiye tanıtımı, giriş yapmışa ana sayfayı açar.
 * Sayfadaki "kendin dene" kutusu için giriş gerektirmeyen, kayıt tutmayan, IP başına sınırlı bir model ucu.
 */
@Controller
public class LandingController {

    private static final int MAX_LEN = 280;
    private static final int PER_MINUTE = 20;

    private final ModerationClient moderationClient;
    private final Map<String, long[]> hits = new ConcurrentHashMap<>();   // ip -> [dakika, sayı]

    public LandingController(ModerationClient moderationClient) {
        this.moderationClient = moderationClient;
    }

    @GetMapping("/")
    public String root(HttpSession session) {
        return session.getAttribute("userId") != null ? "redirect:/home.html" : "forward:/landing.html";
    }

    @GetMapping("/tanitim")
    public String landing() {
        return "forward:/landing.html";
    }

    public record TryRequest(String text) {}

    @PostMapping("/public/classify")
    @ResponseBody
    public ResponseEntity<?> classify(@RequestBody(required = false) TryRequest body, HttpServletRequest request) {
        String text = body == null || body.text() == null ? "" : body.text().strip();
        if (text.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Bir cümle yazın."));
        }
        if (text.length() > MAX_LEN) {
            return ResponseEntity.badRequest().body(Map.of("error", "En fazla " + MAX_LEN + " karakter."));
        }
        if (!allow(request.getRemoteAddr())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Çok sık denediniz. Bir dakika sonra tekrar deneyin."));
        }
        return moderationClient.classify(text)
                .<ResponseEntity<?>>map(r -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("label", r.label());
                    out.put("name", ModerationLabels.DISPLAY_NAMES.getOrDefault(r.label(), r.label()));
                    out.put("score", r.score());
                    out.put("probs", r.probs());
                    out.put("penalty", TckBilgi.kisaCeza(r.label()));
                    return ResponseEntity.ok(out);
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(Map.of("error", "Model servisi şu anda yanıt vermiyor.")));
    }

    private boolean allow(String ip) {
        long minute = System.currentTimeMillis() / 60_000;
        long[] slot = hits.compute(ip == null ? "?" : ip, (k, v) -> v == null || v[0] != minute ? new long[]{minute, 1} : new long[]{minute, v[1] + 1});
        if (hits.size() > 10_000) hits.entrySet().removeIf(e -> e.getValue()[0] != minute);
        return slot[1] <= PER_MINUTE;
    }
}
