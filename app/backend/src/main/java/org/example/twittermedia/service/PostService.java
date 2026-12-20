package org.example.twittermedia.service;

import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.entity.Post;

import java.util.List;

public interface PostService {

    PostResponseDTO createPost(Long userId, String content, List<Long> mediaIds, boolean confirmOffensive);

    PostResponseDTO createPost(Long userId, String content, List<Long> mediaIds, boolean confirmOffensive, Long quotedPostId);

    List<PostResponseDTO> getProfileTimeline(String username);

    List<PostResponseDTO> getUserRepliesByUsername(String username);

    List<PostResponseDTO> getLikedPostsByUsername(String username);

    List<PostResponseDTO> getQuotes(Long postId, Long viewerId);

    PostResponseDTO getPostById(Long id, Long userId);

    List<PostResponseDTO> getAllPosts();
    List<PostResponseDTO> getRandomPosts(int limit, Long userId);

    List<PostResponseDTO> getFollowingFeed(Long userId);

    List<PostResponseDTO> getPostsByUsername(String username);

    void deletePost(Long postId, Long userId);
    PostResponseDTO convertToResponseDTO(Post post);

    PostResponseDTO toggleLike(Long postId, Long userId);
    List<PostResponseDTO> getLikedPosts(Long userId);

    // Rr
    PostResponseDTO toggleRetweet(Long postId, Long userId);
    List<PostResponseDTO> getRetweetedPosts(Long userId);

    // Reply
    PostResponseDTO replyToPost(Long userId, Long parentPostId, String content, List<Long> mediaIds, boolean confirmOffensive);
    List<PostResponseDTO> getReplies(Long postId, Long userId);
    List<PostResponseDTO> getUserReplies(Long userId);



    // Media içeren tweet'ler
    List<PostResponseDTO> getUserMediaPosts(String username);

    // Sadece fotoğraflar
    List<PostResponseDTO> getUserPhotoPosts(String username);

    // Sadece videolar
    List<PostResponseDTO> getUserVideoPosts(String username);

    // Bookmark
    PostResponseDTO toggleBookmark(Long postId, Long userId);
    List<PostResponseDTO> getBookmarkedPosts(Long userId);

}