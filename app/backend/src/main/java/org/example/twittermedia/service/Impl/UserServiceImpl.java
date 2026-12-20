package org.example.twittermedia.service.Impl;

import org.example.twittermedia.security.AccountRules;

import org.example.twittermedia.dto.UpdateProfileDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.dto.UserResponseDTO;
import org.example.twittermedia.entity.Media;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.MediaService;
import org.example.twittermedia.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
public  class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final MediaService mediaService;

    public UserServiceImpl(UserRepository userRepository, MediaService mediaService) {
        this.userRepository = userRepository;
        this.mediaService = mediaService;
    }


    public UserResponseDTO getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        return convertToUserResponseDTO(user);
    }

    @Override
    public UserResponseDTO updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        if (dto.getDisplayName() != null) {
            user.setDisplayName(AccountRules.cleanDisplayName(dto.getDisplayName()));
        }
        if (dto.getBio() != null) {
            user.setBio(AccountRules.cleanBio(dto.getBio()));
        }
        if (dto.getLocation() != null) {
            user.setLocation(AccountRules.cleanLocation(dto.getLocation()));
        }
        if (dto.getWebsite() != null) {
            user.setWebsite(AccountRules.cleanWebsite(dto.getWebsite()));
        }

        User updatedUser = userRepository.save(user);

        return convertToUserResponseDTO(updatedUser);
    }
    @Override
    public List<UserDTO> getRandomUserSuggestions(Long currentUserId, int limit) {
        List<User> users = userRepository.findRandomUsersExcluding(currentUserId, limit);
        return users.stream()
                .map(this::convertToUserDTO)
                .collect(Collectors.toList());
    }

    private UserDTO convertToUserDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setDisplayName(user.getDisplayName());
        dto.setProfileImageUrl(user.getProfileImageUrl());
        return dto;
    }
    @Override
    public UserResponseDTO updateProfilePhoto(Long userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));


        Media media = mediaService.saveUpload(file, userId, MediaServiceImpl.PROFILE_MEDIA, true);

        user.setProfileImageUrl(media.getUrl());
        User updatedUser = userRepository.save(user);

        return convertToUserResponseDTO(updatedUser);
    }

    @Override
    public UserResponseDTO updateBannerPhoto(Long userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        Media media = mediaService.saveUpload(file, userId, MediaServiceImpl.PROFILE_MEDIA, true);

        user.setBannerImageUrl(media.getUrl());
        User updatedUser = userRepository.save(user);

        return convertToUserResponseDTO(updatedUser);
    }

    @Override
    public UserResponseDTO getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .filter(User::isEnabled)   // askıya alınan hesabın profili görünmez
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));

        // Başkasının profilinde e-posta ve doğum tarihi gösterilmez
        UserResponseDTO dto = convertToUserResponseDTO(user);
        dto.setEmail(null);
        dto.setBirthDate(null);
        return dto;
    }

    private UserResponseDTO convertToUserResponseDTO(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setDisplayName(user.getDisplayName());
        dto.setBio(user.getBio());
        dto.setProfileImageUrl(user.getProfileImageUrl());
        dto.setBannerImageUrl(user.getBannerImageUrl());
        dto.setLocation(user.getLocation());
        dto.setWebsite(user.getWebsite());
        dto.setFollowersCount(user.getFollowersCount());
        dto.setFollowingCount(user.getFollowingCount());
        dto.setTweetsCount(user.getTweetsCount());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setVerified(user.isVerified());
        dto.setAdmin(user.isAdmin());
        dto.setBot(org.example.twittermedia.moderation.HakemBot.EMAIL.equals(user.getEmail()));
        return dto;
    }
}