package org.example.twittermedia.service.Impl;

import org.example.twittermedia.security.AccountRules;

import org.example.twittermedia.dto.LoginDTO;
import org.example.twittermedia.dto.RegisterDTO;
import org.example.twittermedia.dto.UserResponseDTO;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.AuthService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
private final BCryptPasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }


    @Override
    public UserResponseDTO register(RegisterDTO registerDTO) {
        if (registerDTO == null) throw new IllegalArgumentException("Kayıt bilgileri eksik.");
        String email = AccountRules.normalizeEmail(registerDTO.getEmail());
        String username = AccountRules.normalizeUsername(registerDTO.getUsername());
        AccountRules.validateUsername(username);
        AccountRules.validateEmail(email);
        String displayName = AccountRules.cleanDisplayName(registerDTO.getDisplayName());
        AccountRules.validatePassword(registerDTO.getPassword(), username, email);
        AccountRules.validateBirthDate(registerDTO.getBirthDate());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Bu e-posta adresiyle zaten bir hesap var.");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Bu kullanıcı adı alınmış.");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setBirthDate(registerDTO.getBirthDate());
        user.setDisplayName(displayName);
        user.setPassword(hashPassword(registerDTO.getPassword()));
        user.setProvider("local");
        User savedUser = userRepository.save(user);
        return convertToUserResponseDTO(savedUser);
    }

    /** Hatalı e-posta ve hatalı şifre aynı mesajı verir: hangi e-postanın kayıtlı olduğu sızmaz. */
    public static final String BAD_CREDENTIALS = "E-posta ya da şifre hatalı.";

    @Override
    public UserResponseDTO login(LoginDTO loginDTO) {
        String email = loginDTO == null ? null : AccountRules.normalizeEmail(loginDTO.getEmail());
        String password = loginDTO == null ? null : loginDTO.getPassword();
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("E-posta ve şifre gerekli.");
        }
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        // Kullanıcı yoksa da hash karşılaştırması yapılır: yanıt süresi hesabın varlığını ele vermesin
        String hash = user != null && user.getPassword() != null ? user.getPassword() : DUMMY_HASH;
        boolean ok = checkPassword(password, hash) && user != null && user.getPassword() != null;
        if (!ok) {
            throw new BadCredentialsException(BAD_CREDENTIALS);
        }
        if (!user.isEnabled()) {
            throw new AccountDisabledException("Hesabınız askıya alındı. Destek için yöneticiyle iletişime geçin.");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        return convertToUserResponseDTO(user);
    }

    private static final String DUMMY_HASH = new BCryptPasswordEncoder().encode("dummy-password-for-timing");

    public static class BadCredentialsException extends RuntimeException {
        public BadCredentialsException(String m) { super(m); }
    }

    public static class AccountDisabledException extends RuntimeException {
        public AccountDisabledException(String m) { super(m); }
    }

    @Override
    public void logout(Long userId) {
    }

    @Override
    public boolean checkPassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
    @Override
    public String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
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
        dto.setBirthDate(user.getBirthDate());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setVerified(user.isVerified());
        dto.setAdmin(user.isAdmin());
        return dto;
    }



}
