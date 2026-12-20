package org.example.twittermedia.controller;

import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.AdminStatsDTO;
import org.example.twittermedia.dto.AdminUserDTO;
import org.example.twittermedia.dto.ModerationQueueItemDTO;
import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.AdminService;
import org.example.twittermedia.service.AnalysisService;
import org.example.twittermedia.service.ModerationAdminService;
import org.example.twittermedia.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final PdfService pdfService;
    private final UserRepository userRepository;
    private final ModerationAdminService moderationAdminService;
    private final AnalysisService analysisService;

    public AdminController(AdminService adminService, PdfService pdfService,
                           UserRepository userRepository, ModerationAdminService moderationAdminService,
                           AnalysisService analysisService) {
        this.analysisService = analysisService;
        this.adminService = adminService;
        this.pdfService = pdfService;
        this.userRepository = userRepository;
        this.moderationAdminService = moderationAdminService;
    }

    // admin kontrolü
    private Long checkAdminAccess(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Giriş yapmanız gerekiyor");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Giriş yapmanız gerekiyor"));
        if (!user.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bu işlem için admin yetkisi gerekiyor");
        }
        return userId;
    }

    /** Admin kendi hesabını ve platform hesabını (Hakem) kilitleyemez. */
    private void guardTarget(Long actorId, Long targetId, String what) {
        if (actorId.equals(targetId)) {
            throw new IllegalArgumentException("Kendi hesabınızda " + what + " yapamazsınız.");
        }
        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı"));
        if (org.example.twittermedia.moderation.HakemBot.EMAIL.equals(target.getEmail())) {
            throw new IllegalArgumentException("Hakem platform hesabıdır; " + what + " yapılamaz.");
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsDTO> getStatistics(HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getStatistics());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDTO>> getAllUsers(HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/users/top-by-tweets")
    public ResponseEntity<List<AdminUserDTO>> getTopUsersByTweets(
            @RequestParam(defaultValue = "10") int limit,
            HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getTopUsersByTweets(limit));
    }

    @GetMapping("/users/top-by-followers")
    public ResponseEntity<List<AdminUserDTO>> getTopUsersByFollowers(
            @RequestParam(defaultValue = "10") int limit,
            HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getTopUsersByFollowers(limit));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<AdminUserDTO> getUserById(@PathVariable Long userId, HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getUserById(userId));
    }

    @PostMapping("/users/{userId}/toggle-status")
    public ResponseEntity<Map<String, String>> toggleUserStatus(@PathVariable Long userId, HttpSession session) {
        guardTarget(checkAdminAccess(session), userId, "askıya alma");
        adminService.toggleUserStatus(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "User status toggled successfully");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/users/{userId}/toggle-verification")
    public ResponseEntity<Map<String, String>> toggleUserVerification(@PathVariable Long userId, HttpSession session) {
        checkAdminAccess(session);
        adminService.toggleUserVerification(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "User verification toggled successfully");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/users/{userId}/toggle-admin")
    public ResponseEntity<Map<String, String>> toggleAdminRole(@PathVariable Long userId, HttpSession session) {
        guardTarget(checkAdminAccess(session), userId, "yetki değişikliği");
        adminService.toggleAdminRole(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Admin role toggled successfully");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long userId, HttpSession session) {
        guardTarget(checkAdminAccess(session), userId, "silme");
        adminService.deleteUser(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "User deleted successfully");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/posts")
    public ResponseEntity<List<Post>> getAllPosts(HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getAllPosts());
    }

    @GetMapping("/posts/top-by-likes")
    public ResponseEntity<List<Post>> getTopPostsByLikes(
            @RequestParam(defaultValue = "10") int limit,
            HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(adminService.getTopPostsByLikes(limit));
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<Map<String, String>> deletePost(@PathVariable Long postId, HttpSession session) {
        checkAdminAccess(session);
        adminService.deletePost(postId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Post deleted successfully");
        return ResponseEntity.ok(response);
    }

    // ===================== Moderasyon =====================

    @GetMapping("/moderation/queue")
    public ResponseEntity<List<ModerationQueueItemDTO>> getModerationQueue(HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(moderationAdminService.getQueue());
    }

    @GetMapping("/moderation/stats")
    public ResponseEntity<Map<String, Object>> getModerationStats(HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(moderationAdminService.getStats());
    }

    @PostMapping("/moderation/posts/{postId}/approve")
    public ResponseEntity<Map<String, String>> approvePost(@PathVariable Long postId, HttpSession session) {
        checkAdminAccess(session);
        moderationAdminService.approve(postId);
        return ResponseEntity.ok(Map.of("message", "Tweet onaylandı"));
    }

    @PostMapping("/moderation/posts/{postId}/remove")
    public ResponseEntity<Map<String, Object>> removePost(@PathVariable Long postId, HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(moderationAdminService.remove(postId));
    }

    @PostMapping("/moderation/posts/{postId}/relabel")
    public ResponseEntity<Map<String, String>> relabelPost(@PathVariable Long postId,
                                                           @RequestBody Map<String, String> body,
                                                           HttpSession session) {
        checkAdminAccess(session);
        moderationAdminService.relabel(postId, body.get("label"), (Long) session.getAttribute("userId"));
        return ResponseEntity.ok(Map.of("message", "Etiket düzeltildi"));
    }

    @PostMapping("/moderation/users/{userId}/lift-restriction")
    public ResponseEntity<Map<String, String>> liftRestriction(@PathVariable Long userId, HttpSession session) {
        checkAdminAccess(session);
        moderationAdminService.liftRestriction(userId);
        return ResponseEntity.ok(Map.of("message", "Kısıtlama kaldırıldı"));
    }

    @PostMapping("/moderation/backfill")
    public ResponseEntity<Map<String, Object>> backfill(@RequestParam(defaultValue = "1000") int max,
                                                        HttpSession session) {
        checkAdminAccess(session);
        return ResponseEntity.ok(Map.of("classified", moderationAdminService.backfill(Math.min(max, 10000))));
    }

    @GetMapping("/moderation/corrections.csv")
    public ResponseEntity<byte[]> exportCorrections(HttpSession session) {
        checkAdminAccess(session);
        // UTF-8 BOM: Excel Türkçe karakterleri doğru açsın
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] csv = moderationAdminService.exportCorrectionsCsv().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + csv.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(csv, 0, out, bom.length, csv.length);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8));
        headers.setContentDispositionFormData("attachment", "moderasyon_duzeltmeleri.csv");
        return new ResponseEntity<>(out, headers, HttpStatus.OK);
    }

    /** Toplu analiz: istemci CSV'yi parçalar, 64'lük gruplar halinde gönderir. Sonuçlar kaydedilmez. */
    @PostMapping("/analysis/batch")
    public ResponseEntity<?> batchAnalyze(@RequestBody Map<String, List<String>> body, HttpSession session) {
        checkAdminAccess(session);
        try {
            return ResponseEntity.ok(analysisService.batch(body.get("texts")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
        }
    }

        // Export endpoints
    @GetMapping("/export/users/pdf")
    public ResponseEntity<byte[]> exportUsersToPdf(HttpSession session) {
        checkAdminAccess(session);
        List<AdminUserDTO> users = adminService.getAllUsers();
        byte[] pdfBytes = pdfService.generateUsersPdf(users);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "users_" + System.currentTimeMillis() + ".pdf");

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/export/posts/pdf")
    public ResponseEntity<byte[]> exportPostsToPdf(HttpSession session) {
        checkAdminAccess(session);
        List<Post> posts = adminService.getAllPosts();
        byte[] pdfBytes = pdfService.generatePostsPdf(posts);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "posts_" + System.currentTimeMillis() + ".pdf");

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", String.valueOf(e.getReason())));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleException(RuntimeException e) {
        Map<String, String> error = new HashMap<>();
        error.put("error", e.getMessage() == null ? "İşlem yapılamadı" : e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
}
