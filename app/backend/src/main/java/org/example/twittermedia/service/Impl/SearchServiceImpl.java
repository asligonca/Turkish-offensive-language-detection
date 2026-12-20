package org.example.twittermedia.service.Impl;

import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.PostRepository;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.PostService;
import org.example.twittermedia.service.SearchService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SearchServiceImpl implements SearchService {
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostService postService;

    public SearchServiceImpl(UserRepository userRepository, PostRepository postRepository, PostService postService) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.postService = postService;
    }

    /** LIKE joker karakterleri (% _ \) düz metin olarak aranır. */
    static String escapeLike(String q) {
        return q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Override
    public List<UserDTO> search(String query) {
        if (query == null || query.isEmpty()) {
            throw new RuntimeException("Search query bos veya null olamaz");
        }
        if (query.length() > 100) throw new IllegalArgumentException("Arama en fazla 100 karakter olabilir.");
        List<User> users = userRepository.searchUsers(escapeLike(query.trim()));
        return users.stream()
                .map(user -> new UserDTO(
                        user.getId(),
                        user.getUsername(),
                        user.getDisplayName(),
                        user.getProfileImageUrl(),
                        user.isVerified()
                ))
                .toList();
    }


    @Override
    public List<PostResponseDTO> searchTweets(String query) {
        if(query == null || query.isEmpty()) {
            throw new RuntimeException("Search query bos veya null olamaz");
        }
        if (query.length() > 100) throw new IllegalArgumentException("Arama en fazla 100 karakter olabilir.");
        List<Post> posts = postRepository.searchPosts(escapeLike(query.trim()));
        return posts.stream()
                .filter(Post::isPubliclyVisible)
                .map(postService::convertToResponseDTO)
                .toList();



    }
}
