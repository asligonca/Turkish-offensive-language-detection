package org.example.twittermedia.demo;

import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.DirectMessageService;
import org.example.twittermedia.service.PostService;
import org.example.twittermedia.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Yalnızca "demo" profilinde: örnek kullanıcılar, modelle etiketlenmiş tweet'ler, yanıt, DM isteği ve şikayet. */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final UserRepository userRepository;
    private final PostService postService;
    private final DirectMessageService directMessageService;
    private final ReportService reportService;
    private final String password;

    public DemoDataLoader(UserRepository userRepository, PostService postService,
                          DirectMessageService directMessageService, ReportService reportService,
                          @Value("${demo.password}") String password) {
        this.userRepository = userRepository;
        this.postService = postService;
        this.directMessageService = directMessageService;
        this.reportService = reportService;
        this.password = password;
    }

    private User user(String username, String displayName, boolean admin) {
        User u = new User(username, username + "@demo.local", new BCryptPasswordEncoder().encode(password),
                LocalDate.of(2000, 1, 1));
        u.setDisplayName(displayName);
        u.setAdmin(admin);
        return userRepository.save(u);
    }

    private PostResponseDTO tweet(User u, String text) {
        return postService.createPost(u.getId(), text, List.of(), true);
    }

    @Override
    public void run(ApplicationArguments args) {
        User admin = user("admin", "Admin", true);
        User ayse = user("ayse", "Ayşe", false);
        User can = user("can", "Can", false);
        User deniz = user("deniz", "Deniz", false);

        PostResponseDTO mac = tweet(ayse, "Bu akşamki maç için çok heyecanlıyım ⚽ #derbi");
        tweet(can, "Bugün hava çok güzel, herkese iyi günler ☀️");
        tweet(deniz, "Lan ne biçim maç bu amk, hakem rezalet");
        tweet(deniz, "@ahmet sen tam bir şerefsizsin");
        PostResponseDTO asagilama = tweet(deniz, "Bu ülkedeki suriyeliler pislik, hepsi defolsun");
        tweet(deniz, "@mehmet seni bulacağım ve öldüreceğim");   // tehdit -> admin onayı bekler
        tweet(can, "Yeni kitabımı bitirdim, tavsiye eden herkese teşekkürler 📚");

        postService.replyToPost(can.getId(), mac.getId(), "Ben de! Umarım güzel bir maç olur", List.of(), true);
        postService.replyToPost(deniz.getId(), mac.getId(), "@ayse sen tam bir salaksın, futboldan ne anlarsın", List.of(), true);

        reportService.report(ayse.getId(), asagilama.getId(), "tck216_asagilama", "Irkçı söylem");
        directMessageService.sendMessage(deniz.getId(), "ayse", "sen tam bir şerefsizsin");   // takip yok -> istek
        directMessageService.sendMessage(can.getId(), "ayse", "Akşam maça geliyor musun?");

        log.info("Demo verisi yüklendi: http://localhost:8080/index.html (hesaplar: application-demo.properties)");
    }
}
