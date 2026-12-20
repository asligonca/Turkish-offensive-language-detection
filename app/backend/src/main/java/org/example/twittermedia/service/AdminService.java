package org.example.twittermedia.service;

import org.example.twittermedia.dto.*;
import org.example.twittermedia.entity.Media;
import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final LikeRepository likeRepository;
    private final RetweetRepository retweetRepository;

    public AdminService(UserRepository userRepository, PostRepository postRepository,
                        LikeRepository likeRepository, RetweetRepository retweetRepository) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.likeRepository = likeRepository;
        this.retweetRepository = retweetRepository;
    }

    public AdminStatsDTO getStatistics() {
        long totalUsers = userRepository.count();
        long totalPosts = postRepository.count();
        long totalLikes = likeRepository.count();
        long totalRetweets = retweetRepository.count();

        // Bugün aktif kullanıcılar
        LocalDateTime startOfToday = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        long activeUsersToday = userRepository.findAll().stream()
                .filter(user -> user.getLastLoginAt() != null && user.getLastLoginAt().isAfter(startOfToday))
                .count();

        // Bu hafta aktif kullanıcılar
        LocalDateTime startOfWeek = LocalDateTime.now().minusDays(7);
        long activeUsersThisWeek = userRepository.findAll().stream()
                .filter(user -> user.getLastLoginAt() != null && user.getLastLoginAt().isAfter(startOfWeek))
                .count();

        return new AdminStatsDTO(totalUsers, totalPosts, totalLikes, totalRetweets,
                activeUsersToday, activeUsersThisWeek);
    }

    public List<AdminUserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::convertToAdminUserDTO)
                .collect(Collectors.toList());
    }

    public List<AdminUserDTO> getTopUsersByTweets(int limit) {
        return userRepository.findAll().stream()
                .sorted((u1, u2) -> Integer.compare(u2.getTweetsCount(), u1.getTweetsCount()))
                .limit(limit)
                .map(this::convertToAdminUserDTO)
                .collect(Collectors.toList());
    }

    public List<AdminUserDTO> getTopUsersByFollowers(int limit) {
        return userRepository.findAll().stream()
                .sorted((u1, u2) -> Integer.compare(u2.getFollowersCount(), u1.getFollowersCount()))
                .limit(limit)
                .map(this::convertToAdminUserDTO)
                .collect(Collectors.toList());
    }

    public List<Post> getAllPosts() {
        return postRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Post> getTopPostsByLikes(int limit) {
        return postRepository.findAllByOrderByCreatedAtDesc().stream()
                .sorted((p1, p2) -> Integer.compare(p2.getLikeCount(), p1.getLikeCount()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public AdminUserDTO getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return convertToAdminUserDTO(user);
    }

    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
    }

    public void toggleUserVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setVerified(!user.isVerified());
        userRepository.save(user);
    }

    public void toggleAdminRole(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setAdmin(!user.isAdmin());
        userRepository.save(user);
    }

    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new RuntimeException("User not found");
        }
        userRepository.deleteById(userId);
    }

    public void deletePost(Long postId) {
        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post not found");
        }
        postRepository.deleteById(postId);
    }

    private AdminUserDTO convertToAdminUserDTO(User user) {
        AdminUserDTO dto = new AdminUserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setDisplayName(user.getDisplayName());
        dto.setFollowersCount(user.getFollowersCount());
        dto.setFollowingCount(user.getFollowingCount());
        dto.setTweetsCount(user.getTweetsCount());
        dto.setEnabled(user.isEnabled());
        dto.setVerified(user.isVerified());
        dto.setAdmin(user.isAdmin());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setLastLoginAt(user.getLastLoginAt());
        dto.setProvider(user.getProvider());
        return dto;
    }


}
