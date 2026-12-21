package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.service.AnalysisService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** "Tweet analiz" sayfası: metin veya x.com linki -> model sınıfı; kullanıcıya özel geçmiş. */
@RestController
@RequestMapping("/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping
    public ResponseEntity<?> analyze(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Giriş yapmanız gerekiyor"));
        }
        try {
            return ResponseEntity.ok(analysisService.analyze(userId, body.get("input")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
        }
    }

    /** Kayıtlı analizin kelime katkıları (SHAP). Gövde isteğe bağlı: {"label": "yok"} */
    @PostMapping("/{id}/explain")
    public ResponseEntity<?> explain(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body,
                                     HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Giriş yapmanız gerekiyor"));
        }
        try {
            return ResponseEntity.ok(analysisService.explain(userId, id, body == null ? null : body.get("label")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> history(@RequestParam(defaultValue = "50") int limit, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Giriş yapmanız gerekiyor"));
        }
        return ResponseEntity.ok(analysisService.history(userId, limit));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Giriş yapmanız gerekiyor"));
        }
        try {
            analysisService.delete(userId, id);
            return ResponseEntity.ok(Map.of("message", "Silindi"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
