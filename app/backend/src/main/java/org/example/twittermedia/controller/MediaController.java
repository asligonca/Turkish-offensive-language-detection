package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.entity.Media;
import org.example.twittermedia.service.MediaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** Tweet / yanıt medyası: önce yüklenir, dönen id tweetle birlikte gönderilir. */
@RestController
@RequestMapping("/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        try {
            Media m = mediaService.saveUpload(file, userId, null, false);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("id", m.getId(), "url", m.getUrl(), "type", m.getType()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
