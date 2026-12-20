package org.example.twittermedia.service.Impl;

import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OAuth2UserServiceImpl extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    public OAuth2UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);

        String email = oauth2User.getAttribute("email");
        String name = oauth2User.getAttribute("name");
        String googleId = oauth2User.getAttribute("sub");
        String picture = oauth2User.getAttribute("picture");

        Optional<User> existingUser = userRepository.findByProviderAndProviderId("google", googleId);

        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            user.setLastLoginAt(LocalDateTime.now());
        } else {
            user = new User();
            user.setEmail(email);
            user.setDisplayName(name);
            user.setUsername(generateUsernameFromEmail(email));
            user.setProfileImageUrl(picture);
            user.setProvider("google");
            user.setProviderId(googleId);
            user.setEnabled(true);
            user.setVerified(false);
            user.setBirthDate(LocalDate.of(2000, 1, 1));
        }

        userRepository.save(user);
        return oauth2User;
    }

    private String generateUsernameFromEmail(String email) {
        String username = email.split("@")[0];

        if (userRepository.existsByUsername(username)) {
            int suffix = 1;
            while (userRepository.existsByUsername(username + suffix)) {
                suffix++;
            }
            username = username + suffix;
        }

        return username;
    }
}