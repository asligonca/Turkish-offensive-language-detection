package org.example.twittermedia.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.twittermedia.security.AccountRules;
import org.example.twittermedia.security.LoginThrottle;
import org.example.twittermedia.service.Impl.AuthServiceImpl;
import org.springframework.dao.DataIntegrityViolationException;

import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.dto.LoginDTO;
import org.example.twittermedia.dto.RegisterDTO;
import org.example.twittermedia.dto.UserResponseDTO;
import org.example.twittermedia.entity.Media;
import org.example.twittermedia.service.AuthService;
import org.example.twittermedia.service.MediaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final MediaService mediaService;
    private final LoginThrottle loginThrottle;

    public AuthController(AuthService authService, MediaService mediaService, LoginThrottle loginThrottle) {
        this.authService = authService;
        this.mediaService = mediaService;
        this.loginThrottle = loginThrottle;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody(required = false) RegisterDTO registerDTO) {
        try {
            UserResponseDTO user = authService.register(registerDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // Aynı anda iki kayıt: benzersizlik kısıtı yakalar
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Bu e-posta ya da kullanıcı adı zaten kullanılıyor.");
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginDTO loginDTO, HttpServletRequest request) {
        String email = loginDTO == null ? "" : String.valueOf(AccountRules.normalizeEmail(loginDTO.getEmail()));
        String ip = request.getRemoteAddr();
        long locked = loginThrottle.minutesLocked(email, ip);
        if (locked > 0) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Çok fazla hatalı deneme. " + locked + " dakika sonra tekrar deneyin.");
        }
        try {
            UserResponseDTO user = authService.login(loginDTO);
            loginThrottle.success(email);
            // Oturum sabitleme saldırısına karşı girişte oturum kimliği yenilenir
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            return ResponseEntity.ok(user);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (AuthServiceImpl.BadCredentialsException e) {
            loginThrottle.failure(email, ip);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
        } catch (AuthServiceImpl.AccountDisabledException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok("Çıkış başarılı");
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Giriş yapmanız gerekiyor");
        }

        return ResponseEntity.ok("User ID: " + userId);
    }





}