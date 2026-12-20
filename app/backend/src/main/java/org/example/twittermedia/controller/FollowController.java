package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.service.FollowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PostMapping("/follow/{username}")
    public ResponseEntity<?> followUser(@PathVariable String username, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            followService.followUser(userId, username);
            return ResponseEntity.ok("Kullanıcı takip edildi");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/unfollow/{username}")
    public ResponseEntity<?> unfollowUser(@PathVariable String username, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            followService.unfollowUser(userId, username);
            return ResponseEntity.ok("Takipten çıkıldı");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }


    @GetMapping("/followers")
    public ResponseEntity<?> getFollowers(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<UserDTO> followers = followService.getFollowers(userId);
        return ResponseEntity.ok(followers);
    }

    @GetMapping("/following")
    public ResponseEntity<?> getFollowing(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<UserDTO> following = followService.getFollowing(userId);
        return ResponseEntity.ok(following);
    }

    @GetMapping("/follow/{username}/followers")
    public ResponseEntity<?> getUserFollowers(@PathVariable String username) {
        try {
            List<UserDTO> followers = followService.getFollowersByUsername(username);
            return ResponseEntity.ok(followers);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/follow/{username}/following")
    public ResponseEntity<?> getUserFollowing(@PathVariable String username) {
        try {
            List<UserDTO> following = followService.getFollowingByUsername(username);
            return ResponseEntity.ok(following);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}