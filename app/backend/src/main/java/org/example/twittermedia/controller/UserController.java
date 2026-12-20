package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.UpdateProfileDTO;
import org.example.twittermedia.dto.UserResponseDTO;
import org.example.twittermedia.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final org.example.twittermedia.repository.FollowRepository followRepository;

    public UserController(UserService userService, org.example.twittermedia.repository.FollowRepository followRepository) {
        this.userService = userService;
        this.followRepository = followRepository;
    }
//BURADA BİO DEĞİŞTİRME FOTO DEĞİŞTİRME FALAN YER ALIYOR
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }

        try {
            UserResponseDTO dto = userService.getCurrentUser(userId);
            return ResponseEntity.ok(dto);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody UpdateProfileDTO dto, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            UserResponseDTO user = userService.updateProfile(userId, dto);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{username}")
    public ResponseEntity<?> getUserByUsername(@PathVariable String username, HttpSession session) {
        try {
            Long me = (Long) session.getAttribute("userId");
            UserResponseDTO user = userService.getUserByUsername(username);
            if (me != null && me.equals(user.getId())) {
                user = userService.getCurrentUser(me);   // kendi profili: tüm alanlar
            } else if (me != null) {
                user.setFollowing(followRepository.findByFollowerIdAndFollowingId(me, user.getId()).isPresent());
                user.setFollowsYou(followRepository.findByFollowerIdAndFollowingId(user.getId(), me).isPresent());
            }
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    @PostMapping("/profile-photo")
    public ResponseEntity<?> uploadProfilePhoto(@RequestParam("file") MultipartFile file, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            UserResponseDTO user = userService.updateProfilePhoto(userId, file);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/banner-photo")
    public ResponseEntity<?> uploadBannerPhoto(@RequestParam("file") MultipartFile file, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            UserResponseDTO user = userService.updateBannerPhoto(userId, file);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

//random kişi cağooroyoz
    @GetMapping("/suggestions")
    public ResponseEntity<?> getRandomUserSuggestions(@RequestParam(defaultValue = "3") int limit, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            return ResponseEntity.ok(userService.getRandomUserSuggestions(userId, limit));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}