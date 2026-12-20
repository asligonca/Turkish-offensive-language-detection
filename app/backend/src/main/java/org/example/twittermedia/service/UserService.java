package org.example.twittermedia.service;

import org.example.twittermedia.dto.UpdateProfileDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.dto.UserResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UserService {

    UserResponseDTO getCurrentUser(Long userId);

    UserResponseDTO updateProfile(Long userId, UpdateProfileDTO dto);

    UserResponseDTO updateProfilePhoto(Long userId, MultipartFile file);

    UserResponseDTO updateBannerPhoto(Long userId, MultipartFile file);

    UserResponseDTO getUserByUsername(String username);

    List<UserDTO> getRandomUserSuggestions(Long currentUserId, int limit);

}