package org.example.twittermedia.service;

import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.dto.UserDTO;

import java.util.List;

public interface SearchService {
    List<UserDTO> search(String query);
    List<PostResponseDTO> searchTweets(String query);
}
