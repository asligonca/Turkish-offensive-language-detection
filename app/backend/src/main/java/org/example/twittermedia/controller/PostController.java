package org.example.twittermedia.controller;
import org.example.twittermedia.dto.ReplyDTO;
import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.CreatePostDTO;
import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.dto.ReportRequestDTO;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.ModerationWarningException;
import org.example.twittermedia.service.PostService;
import org.example.twittermedia.service.ReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/posts")
public class PostController {

    private final PostService postService;

    private final ReportService reportService;

    public PostController(PostService postService, ReportService reportService) {
        this.postService = postService;
        this.reportService = reportService;
    }

    /** 409: istemci kullanıcıya sorar, onaylarsa confirmOffensive=true ile tekrar gönderir. */
    private ResponseEntity<Map<String, Object>> moderationWarning(ModerationWarningException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.toBody());
    }

    // ===================== Şikayet =====================

    @GetMapping("/{id}/report-suggestion")
    public ResponseEntity<?> getReportSuggestion(@PathVariable Long id, HttpSession session) {
        if (session.getAttribute("userId") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        try {
            return ResponseEntity.ok(reportService.suggest(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/{id}/report")
    public ResponseEntity<?> reportPost(@PathVariable Long id, @RequestBody ReportRequestDTO dto, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Giriş yapmanız gerekiyor");
        }
        try {
            reportService.report(userId, id, dto.getCategory(), dto.getNote());
            return ResponseEntity.ok(Map.of("message", "Şikayetiniz alındı, admin inceleyecek."));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping
    public ResponseEntity<?> createPost(@RequestBody CreatePostDTO dto, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            PostResponseDTO post = postService.createPost(userId, dto.getContent(), dto.getMediaIds(), dto.isConfirmOffensive(), dto.getQuotedPostId());
            return ResponseEntity.status(HttpStatus.CREATED).body(post);
        } catch (ModerationWarningException e) {
            return moderationWarning(e);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPostById(@PathVariable Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            PostResponseDTO post = postService.getPostById(id, userId);
            return ResponseEntity.ok(post);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

//bunu kullanmıyoruz suan
    @GetMapping
    public ResponseEntity<List<PostResponseDTO>> getAllPosts() {
        List<PostResponseDTO> posts = postService.getAllPosts();
        return ResponseEntity.ok(posts);
    }

//bunu ana sayfada kullanıyoruz akısta
    @GetMapping("/random")
    public ResponseEntity<List<PostResponseDTO>> getRandomPosts(@RequestParam(defaultValue = "50") int limit, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        List<PostResponseDTO> posts = postService.getRandomPosts(limit, userId);
        return ResponseEntity.ok(posts);
    }


    @GetMapping("/following")
    public ResponseEntity<?> getFollowingFeed(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<PostResponseDTO> posts = postService.getFollowingFeed(userId);
        return ResponseEntity.ok(posts);
    }

    // Profil sekmeleri: giriş yapanın değil, profili açılan kullanıcının verisi
    @GetMapping("/user/{username}/timeline")
    public ResponseEntity<List<PostResponseDTO>> getProfileTimeline(@PathVariable String username) {
        return ResponseEntity.ok(postService.getProfileTimeline(username));
    }

    @GetMapping("/user/{username}/replies")
    public ResponseEntity<List<PostResponseDTO>> getUserRepliesByUsername(@PathVariable String username) {
        return ResponseEntity.ok(postService.getUserRepliesByUsername(username));
    }

    @GetMapping("/user/{username}/likes")
    public ResponseEntity<List<PostResponseDTO>> getLikedPostsByUsername(@PathVariable String username) {
        return ResponseEntity.ok(postService.getLikedPostsByUsername(username));
    }

    @GetMapping("/{id}/quotes")
    public ResponseEntity<List<PostResponseDTO>> getQuotes(@PathVariable Long id, HttpSession session) {
        return ResponseEntity.ok(postService.getQuotes(id, (Long) session.getAttribute("userId")));
    }

    @GetMapping("/user/{username}")
    public ResponseEntity<List<PostResponseDTO>> getPostsByUsername(@PathVariable String username) {
        List<PostResponseDTO> posts = postService.getPostsByUsername(username);
        return ResponseEntity.ok(posts);
    }

   //frontende eklenecek! unutma
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePost(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            postService.deletePost(id, userId);
            return ResponseEntity.ok("Tweet silindi");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<?> toggleLike(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            PostResponseDTO post = postService.toggleLike(id, userId);
            return ResponseEntity.ok(post);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }


    @GetMapping("/liked")
    public ResponseEntity<?> getLikedPosts(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<PostResponseDTO> likedPosts = postService.getLikedPosts(userId);
        return ResponseEntity.ok(likedPosts);
    }

    @PostMapping("/{id}/retweet")
    public ResponseEntity<?> toggleRetweet(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            PostResponseDTO post = postService.toggleRetweet(id, userId);
            return ResponseEntity.ok(post);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/retweeted")
    public ResponseEntity<?> getRetweetedPosts(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<PostResponseDTO> retweetedPosts = postService.getRetweetedPosts(userId);
        return ResponseEntity.ok(retweetedPosts);
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<?> replyToPost(@PathVariable Long id,
                                         @RequestBody ReplyDTO dto,
                                         HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            PostResponseDTO reply = postService.replyToPost(userId, id, dto.getContent(), dto.getMediaIds(), dto.isConfirmOffensive());
            return ResponseEntity.status(HttpStatus.CREATED).body(reply);
        } catch (ModerationWarningException e) {
            return moderationWarning(e);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @GetMapping("/{id}/replies")
    public ResponseEntity<List<PostResponseDTO>> getReplies(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        List<PostResponseDTO> replies = postService.getReplies(id, userId);
        return ResponseEntity.ok(replies);
    }

    @GetMapping("/replies")
    public ResponseEntity<?> getUserReplies(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<PostResponseDTO> replies = postService.getUserReplies(userId);
        return ResponseEntity.ok(replies);
    }
 //profilde media kısmı
    @GetMapping("/user/{username}/media")
    public ResponseEntity<List<PostResponseDTO>> getUserMediaPosts(@PathVariable String username) {
        List<PostResponseDTO> posts = postService.getUserMediaPosts(username);
        return ResponseEntity.ok(posts);
    }
    //fotolu kısım
    @GetMapping("/user/{username}/photos")
    public ResponseEntity<List<PostResponseDTO>> getUserPhotoPosts(@PathVariable String username) {
        List<PostResponseDTO> posts = postService.getUserPhotoPosts(username);
        return ResponseEntity.ok(posts);
    }
    //sadece video
    @GetMapping("/user/{username}/videos")
    public ResponseEntity<List<PostResponseDTO>> getUserVideoPosts(@PathVariable String username) {
        List<PostResponseDTO> posts = postService.getUserVideoPosts(username);
        return ResponseEntity.ok(posts);
    }

    @PostMapping("/{id}/bookmark")
    public ResponseEntity<?> toggleBookmark(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        try {
            PostResponseDTO post = postService.toggleBookmark(id, userId);
            return ResponseEntity.ok(post);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/bookmarked")
    public ResponseEntity<?> getBookmarkedPosts(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        List<PostResponseDTO> bookmarkedPosts = postService.getBookmarkedPosts(userId);
        return ResponseEntity.ok(bookmarkedPosts);
    }
}