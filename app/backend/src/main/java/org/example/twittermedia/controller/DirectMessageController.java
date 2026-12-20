package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.ConversationDTO;
import org.example.twittermedia.dto.DirectMessageDTO;
import org.example.twittermedia.dto.SendMessageDTO;
import org.example.twittermedia.service.DirectMessageService;
import org.example.twittermedia.moderation.ModerationWarningException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/messages")
public class DirectMessageController {

    private final DirectMessageService directMessageService;

    public DirectMessageController(DirectMessageService directMessageService) {
        this.directMessageService = directMessageService;
    }


    @PostMapping
    public ResponseEntity<?> sendMessage(@RequestBody SendMessageDTO dto, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            DirectMessageDTO message = directMessageService.sendMessage(userId, dto.getReceiverUsername(),
                    dto.getContent(), dto.isConfirmOffensive());
            return ResponseEntity.status(HttpStatus.CREATED).body(message);
        } catch (ModerationWarningException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.toBody());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/conversation/{username}")
    public ResponseEntity<?> getConversation(@PathVariable String username, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            List<DirectMessageDTO> messages = directMessageService.getConversation(userId, username);
            return ResponseEntity.ok(messages);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @GetMapping("/conversations")
    public ResponseEntity<?> getConversations(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<ConversationDTO> conversations = directMessageService.getConversations(userId);
        return ResponseEntity.ok(conversations);
    }

    @PostMapping("/read/{username}")
    public ResponseEntity<?> markAsRead(@PathVariable String username, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            directMessageService.markAsRead(userId, username);
            return ResponseEntity.ok("Mesajlar okundu olarak işaretlendi");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        Long count = directMessageService.getUnreadCount(userId);
        return ResponseEntity.ok(count);
    }

    @GetMapping("/requests")
    public ResponseEntity<?> getMessageRequests(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        return ResponseEntity.ok(directMessageService.getMessageRequests(userId));
    }

    @PostMapping("/requests/{messageId}/accept")
    public ResponseEntity<?> acceptMessageRequest(@PathVariable Long messageId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        try {
            directMessageService.acceptMessageRequest(userId, messageId);
            return ResponseEntity.ok(java.util.Map.of("message", "İstek kabul edildi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/requests/{messageId}")
    public ResponseEntity<?> deleteMessageRequest(@PathVariable Long messageId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        try {
            directMessageService.deleteMessageRequest(userId, messageId);
            return ResponseEntity.ok(java.util.Map.of("message", "İstek silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
