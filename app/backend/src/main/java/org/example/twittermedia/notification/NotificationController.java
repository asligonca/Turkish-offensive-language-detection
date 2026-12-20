package org.example.twittermedia.notification;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<?> list(HttpSession session) {
        Long me = (Long) session.getAttribute("userId");
        if (me == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        return ResponseEntity.ok(service.list(me));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> unread(HttpSession session) {
        Long me = (Long) session.getAttribute("userId");
        if (me == null) return ResponseEntity.ok(Map.of("count", 0));
        return ResponseEntity.ok(Map.of("count", service.unreadCount(me)));
    }

    @PostMapping("/seen")
    public ResponseEntity<?> seen(HttpSession session) {
        Long me = (Long) session.getAttribute("userId");
        if (me == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        service.markSeen(me);
        return ResponseEntity.noContent().build();
    }
}
