package org.example.twittermedia.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Açık bir oturum, hesap silinince ya da askıya alınınca hemen geçersiz olur.
 * Aksi halde askıya alınan kullanıcı tarayıcısındaki oturumla işlem yapmaya devam edebilirdi.
 */
@Component
public class ActiveUserInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    public ActiveUserInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null) return true;
        Object id = session.getAttribute("userId");
        if (!(id instanceof Long userId)) return true;
        Optional<User> user = userRepository.findById(userId);
        if (user.isPresent() && user.get().isEnabled()) {
            Viewer.set(userId);
            return true;
        }

        session.invalidate();
        response.setStatus(user.isPresent() ? HttpServletResponse.SC_FORBIDDEN : HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("text/plain;charset=UTF-8");
        response.getOutputStream().write((user.isPresent()
                ? "Hesabınız askıya alındı."
                : "Oturumunuz sona erdi, tekrar giriş yapın.").getBytes(StandardCharsets.UTF_8));
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Viewer.clear();
    }
}
