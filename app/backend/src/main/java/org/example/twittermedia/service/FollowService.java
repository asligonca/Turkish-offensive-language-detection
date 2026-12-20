package org.example.twittermedia.service;

import org.example.twittermedia.dto.UserDTO;

import java.util.List;

public interface FollowService {

    void followUser(Long followerId, String targetUsername);

    void unfollowUser(Long followerId, String targetUsername);

    List<UserDTO> getFollowers(Long userId);

    List<UserDTO> getFollowing(Long userId);

    List<UserDTO> getFollowersByUsername(String username);

    List<UserDTO> getFollowingByUsername(String username);

    boolean isFollowing(Long followerId, Long followingId);
}