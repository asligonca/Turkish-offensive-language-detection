package org.example.twittermedia.controller;

import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/search")
public class SearchController {
    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/users")
    public ResponseEntity<?> searchUsers(@RequestParam(required = false) String query,
                                         @RequestParam(required = false) String q) {
        if (query == null) query = q;
        if (query == null || query.isBlank()) return ResponseEntity.ok(List.of());
        try {
            List<UserDTO> users = searchService.search(query);
            return ResponseEntity.ok(users);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @GetMapping("/tweets")
    public ResponseEntity<?> searchTweets(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) return ResponseEntity.ok(List.of());
        try {
            List<PostResponseDTO> tweets = searchService.searchTweets(q);
            return ResponseEntity.ok(tweets);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

}
