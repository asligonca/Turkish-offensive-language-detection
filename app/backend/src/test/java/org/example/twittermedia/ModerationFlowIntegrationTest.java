package org.example.twittermedia;

import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.enums.ModerationStatus;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.repository.DirectMessageRepository;
import org.example.twittermedia.repository.PostRepository;
import org.example.twittermedia.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Uçtan uca moderasyon akışı: H2 bellek-içi DB + gerçek moderasyon servisi (localhost:8000).
 * Servis çalışmıyorsa atlanır.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:modtest;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "spring.session.jdbc.initialize-schema=always",
        "spring.security.oauth2.client.registration.google.client-id=test",
        "spring.security.oauth2.client.registration.google.client-secret=test",
        "logging.level.org.springframework.web=INFO",
        "logging.level.org.springframework.security=INFO",
        "moderation.url=http://localhost:8000",
        "moderation.timeout-ms=10000"
})
class ModerationFlowIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired DirectMessageRepository directMessageRepository;
    @Autowired ModerationClient moderationClient;

    MockMvc mvc;
    User alice, bob, admin;

    @BeforeEach
    void setUp() {
        assumeTrue(moderationClient.classify("merhaba").isPresent(), "moderasyon servisi çalışmıyor");
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        directMessageRepository.deleteAll();
        postRepository.deleteAll();
        userRepository.deleteAll();
        alice = userRepository.save(new User("alice", "alice@test.local", "x", LocalDate.of(2000, 1, 1)));
        bob = userRepository.save(new User("bob", "bob@test.local", "x", LocalDate.of(2000, 1, 1)));
        User a = new User("root", "root@test.local", "x", LocalDate.of(2000, 1, 1));
        a.setAdmin(true);
        admin = userRepository.save(a);
    }

    private MockHttpSession as(User u) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute("userId", u.getId());
        return s;
    }

    private String json(String content, boolean confirm) {
        return "{\"content\":\"" + content + "\",\"mediaIds\":[],\"confirmOffensive\":" + confirm + "}";
    }

    @Test
    void cleanTweetGetsLabelAndBadgeFields() throws Exception {
        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Bugün hava çok güzel, herkese iyi günler", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationLabel").value("yok"))
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.sensitive").value(false));
    }

    @Test
    void profanityIsSensitive() throws Exception {
        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Lan ne biçim maç bu amk", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationLabel").value("hedefsiz_kufur"))
                .andExpect(jsonPath("$.sensitive").value(true));
    }

    @Test
    void insultNeedsConfirmationThenGoesToQueue() throws Exception {
        String text = "@ahmet sen tam bir şerefsizsin";
        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON).content(json(text, false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.requiresConfirmation").value(true))
                .andExpect(jsonPath("$.label").value("tck125_sovme"));
        assertThat(postRepository.count()).isZero();

        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON).content(json(text, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationLabel").value("tck125_sovme"));

        mvc.perform(get("/admin/moderation/queue").session(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].moderationLabel").value("tck125_sovme"));
    }

    @Test
    void threatIsHiddenUntilApproved() throws Exception {
        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("@mehmet seni bulacağım ve öldüreceğim", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationStatus").value("PENDING"));
        Post p = postRepository.findAll().get(0);

        mvc.perform(get("/posts")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/posts/" + p.getId()).session(as(bob))).andExpect(status().isNotFound());
        mvc.perform(get("/posts/" + p.getId()).session(as(alice))).andExpect(status().isOk());

        assertThat(postRepository.count()).isEqualTo(1);   // gizli tweet'e Hakem henüz yazmaz

        mvc.perform(post("/admin/moderation/posts/" + p.getId() + "/approve").session(as(admin))).andExpect(status().isOk());
        // Onaydan sonra tweet ve Hakem'ın TCK 106 uyarısı yayında
        mvc.perform(get("/posts")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/posts/" + p.getId()).session(as(bob)))
                .andExpect(jsonPath("$.botReply.content").value(org.hamcrest.Matchers.containsString("TCK 106")));
    }

    @Test
    void offensiveReplyIsCollapsed() throws Exception {
        Post parent = new Post();
        parent.setUserId(bob.getId());
        parent.setContent("Bugün maç var");
        parent = postRepository.save(parent);
        mvc.perform(post("/posts/" + parent.getId() + "/reply").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("@bob sen tam bir şerefsizsin", true)))
                .andExpect(status().isCreated());

        mvc.perform(get("/posts/" + parent.getId() + "/replies").session(as(bob)))
                .andExpect(jsonPath("$[0].collapsed").value(true));
        mvc.perform(get("/posts/" + parent.getId() + "/replies").session(as(alice)))
                .andExpect(jsonPath("$[0].collapsed").value(false));
    }

    @Test
    void strikesRestrictUser() throws Exception {
        for (int i = 0; i < 3; i++) {
            Post p = new Post();
            p.setUserId(alice.getId());
            p.setContent("kötü tweet " + i);
            p = postRepository.save(p);
            mvc.perform(post("/admin/moderation/posts/" + p.getId() + "/remove").session(as(admin))).andExpect(status().isOk());
        }
        User a = userRepository.findById(alice.getId()).orElseThrow();
        assertThat(a.getStrikeCount()).isEqualTo(3);
        assertThat(a.getRestrictedUntil()).isAfter(LocalDateTime.now());

        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("merhaba", false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportSuggestionAndQueue() throws Exception {
        Post p = new Post();
        p.setUserId(bob.getId());
        p.setContent("Bu ülkedeki suriyeliler pislik, hepsi defolsun");
        p = postRepository.save(p);

        mvc.perform(get("/posts/" + p.getId() + "/report-suggestion").session(as(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("tck216_asagilama"));
        mvc.perform(post("/posts/" + p.getId() + "/report").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"tck216_asagilama\",\"note\":\"ırkçı\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/moderation/queue").session(as(admin)))
                .andExpect(jsonPath("$[0].openReportCount").value(1));

        // Admin etiketi düzeltir -> CSV'ye düşer
        mvc.perform(post("/admin/moderation/posts/" + p.getId() + "/relabel").session(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"label\":\"tck216_asagilama\"}"))
                .andExpect(status().isOk());
        String csv = mvc.perform(get("/admin/moderation/corrections.csv").session(as(admin)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).contains("tck216_asagilama,offensive");
    }

    @Test
    void hakemRepliesUnderTckTweetWithPenalty() throws Exception {
        String body = mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("@bob sen tam bir şerefsizsin", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationLabel").value("tck125_sovme"))
                .andExpect(jsonPath("$.replyCount").value(1))
                .andExpect(jsonPath("$.botReply.user.bot").value(true))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(body).contains("@alice").contains("hakaret (hedef: @bob)").contains("TCK 125").contains("3 aydan 2 yıla");

        // İkinci TCK paylaşımında yanıt hesabın geçmişini de söyler
        String second = mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("@bob sen tam bir aptalsın", true)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(second).contains("işaretlenen 2. paylaşımı");

        // Temiz tweet'e yanıt yazılmaz
        mvc.perform(post("/posts").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Bugün hava çok güzel", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.replyCount").value(0))
                .andExpect(jsonPath("$.botReply").doesNotExist());
    }

    @Test
    void offensiveDmFromStrangerGoesToRequests() throws Exception {
        // Önce gönderen uyarılır, mesaj kaydedilmez
        mvc.perform(post("/messages").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiverUsername\":\"bob\",\"content\":\"sen tam bir şerefsizsin\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.requiresConfirmation").value(true))
                .andExpect(jsonPath("$.label").value("tck125_sovme"))
                .andExpect(jsonPath("$.penalty").exists());
        assertThat(directMessageRepository.count()).isZero();

        // Onaylarsa gider; alıcı göndereni takip etmediği için istek kutusuna düşer
        mvc.perform(post("/messages").session(as(alice)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiverUsername\":\"bob\",\"content\":\"sen tam bir şerefsizsin\",\"confirmOffensive\":true}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/messages/conversations").session(as(bob))).andExpect(jsonPath("$.length()").value(0));
        String body = mvc.perform(get("/messages/requests").session(as(bob)))
                .andExpect(jsonPath("$.length()").value(1)).andReturn().getResponse().getContentAsString();
        Long id = directMessageRepository.findMessageRequests(bob.getId()).get(0).getId();

        mvc.perform(post("/messages/requests/" + id + "/accept").session(as(bob))).andExpect(status().isOk());
        mvc.perform(get("/messages/conversations").session(as(bob))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void backfillLabelsOldPosts() throws Exception {
        for (String t : List.of("Günaydın herkese", "@ali seni öldüreceğim")) {
            Post p = new Post();
            p.setUserId(bob.getId());
            p.setContent(t);
            postRepository.save(p);
        }
        mvc.perform(post("/admin/moderation/backfill").session(as(admin)))
                .andExpect(jsonPath("$.classified").value(2));
        assertThat(postRepository.countByModerationLabelIsNull()).isZero();
        // Yayındaki tweet geri çekilmez, kuyruğa girer
        assertThat(postRepository.countByModerationStatus(ModerationStatus.PENDING)).isZero();
        mvc.perform(get("/admin/moderation/stats").session(as(admin)))
                .andExpect(jsonPath("$.byLabel.tck106_tehdit").value(1));
    }
}
