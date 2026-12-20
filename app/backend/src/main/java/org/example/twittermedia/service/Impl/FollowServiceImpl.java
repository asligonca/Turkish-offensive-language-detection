package org.example.twittermedia.service.Impl;

import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.entity.Follow;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.FollowRepository;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.FollowService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class FollowServiceImpl implements FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;

    public FollowServiceImpl(FollowRepository followRepository,
                             UserRepository userRepository) {
        this.followRepository = followRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void followUser(Long followerId, String targetUsername) {
        User targetUser = userRepository.findByUsername(targetUsername)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + targetUsername));
        if (followerId.equals(targetUser.getId())) {
            throw new RuntimeException("Kendinizi takip edemezsiniz!");
        }

        Optional<Follow> existing = followRepository.findByFollowerIdAndFollowingId(
                followerId, targetUser.getId());

        if (existing.isPresent()) {
            throw new RuntimeException("Bu kullanıcıyı zaten takip ediyorsunuz!");
        }
        Follow follow = new Follow();
        follow.setFollowerId(followerId);
        follow.setFollowingId(targetUser.getId());
        followRepository.save(follow);

        User follower = userRepository.findById(followerId).orElseThrow();
        follower.setFollowingCount(follower.getFollowingCount() + 1);
        userRepository.save(follower);

        targetUser.setFollowersCount(targetUser.getFollowersCount() + 1);
        userRepository.save(targetUser);
    }

    @Override
    public void unfollowUser(Long followerId, String targetUsername) {
        User targetUser = userRepository.findByUsername(targetUsername)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + targetUsername));
        Follow follow = followRepository.findByFollowerIdAndFollowingId(
                        followerId, targetUser.getId())
                .orElseThrow(() -> new RuntimeException("Bu kullanıcıyı takip etmiyorsunuz!"));

        followRepository.delete(follow);
        User follower = userRepository.findById(followerId).orElseThrow();
        follower.setFollowingCount(follower.getFollowingCount() - 1);
        userRepository.save(follower);

        targetUser.setFollowersCount(targetUser.getFollowersCount() - 1);
        userRepository.save(targetUser);
    }

    @Override
    public List<UserDTO> getFollowers(Long userId) {
        List<Follow> follows = followRepository.findByFollowingId(userId);
        return follows.stream()
                .map(follow -> {
                    User user = userRepository.findById(follow.getFollowerId()).orElseThrow();
                    return new UserDTO(
                            user.getId(),
                            user.getUsername(),
                            user.getDisplayName(),
                            user.getProfileImageUrl(),
                            user.isVerified(),
                            user.getBio()
                    );
                })
                .toList();
    }

    @Override
    public List<UserDTO> getFollowing(Long userId) {
        List<Follow> follows = followRepository.findByFollowerId(userId);

        return follows.stream()
                .map(follow -> {
                    User user = userRepository.findById(follow.getFollowingId()).orElseThrow();
                    return new UserDTO(
                            user.getId(),
                            user.getUsername(),
                            user.getDisplayName(),
                            user.getProfileImageUrl(),
                            user.isVerified(),
                            user.getBio()
                    );
                })
                .toList();
    }

    @Override
    public List<UserDTO> getFollowersByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));
        return getFollowers(user.getId());
    }

    @Override
    public List<UserDTO> getFollowingByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));
        return getFollowing(user.getId());
    }

    @Override
    public boolean isFollowing(Long followerId, Long followingId) {
        return followRepository.findByFollowerIdAndFollowingId(followerId, followingId).isPresent();
    }
}