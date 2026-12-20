package org.example.twittermedia.service;

import org.example.twittermedia.dto.LoginDTO;
import org.example.twittermedia.dto.RegisterDTO;
import org.example.twittermedia.dto.UserResponseDTO;

public interface AuthService {

    UserResponseDTO register(RegisterDTO registerDTO);

    UserResponseDTO login(LoginDTO loginDTO);

    void logout(Long userId);

    String hashPassword(String rawPassword);

    boolean checkPassword(String rawPassword, String encodedPassword);
}