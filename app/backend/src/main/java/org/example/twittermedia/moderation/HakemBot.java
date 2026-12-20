package org.example.twittermedia.moderation;

import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.enums.ModerationStatus;
import org.example.twittermedia.repository.PostRepository;
import org.example.twittermedia.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.UUID;

/**
 * Hakem: platformun yapay zekâ hesabı. Model bir tweet'i ya da yanıtı TCK sınıfına (125, 106, 216) koyarsa,
 * altına ilgili maddenin öngördüğü cezayı hatırlatan bir yanıt yazar.
 *
 * Hesap ilk ihtiyaçta oluşturulur. Şifresi rastgele, kimse bilmez: giriş yapılamaz.
 */
@Component
public class HakemBot {

    private static final Logger log = LoggerFactory.getLogger(HakemBot.class);

    public static final String EMAIL = "hakem@bot.local";
    public static final String DISPLAY_NAME = "Hakem";
    public static final String AVATAR = "/img/hakem.svg";
    public static final String BANNER = "/img/hakem-banner.svg";
    // users.bio en fazla 160 karakter
    public static final String BIO = "Kural dışı paylaşıma düdük çalarım: model hakaret, tehdit ya da aşağılama "
            + "görürse ilgili TCK maddesini yazarım. Hukuki tavsiye vermem.";

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final ModerationPolicy moderationPolicy;
    private final ModerationClient moderationClient;

    private static final Pattern MENTION = Pattern.compile("@([A-Za-z0-9_]{1,30})");

    private volatile Long botId;

    public HakemBot(UserRepository userRepository, PostRepository postRepository, ModerationPolicy moderationPolicy,
                    ModerationClient moderationClient) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.moderationPolicy = moderationPolicy;
        this.moderationClient = moderationClient;
    }

    /** Hesabı döner, yoksa oluşturur (yanıt yazarken). */
    public synchronized Long botUserId() {
        if (botId != null && userRepository.existsById(botId)) return botId;
        User bot = userRepository.findByEmail(EMAIL).orElseGet(this::createBotUser);
        botId = bot.getId();
        return botId;
    }

    /** Okuma yolunda hesap oluşturmaz; hiç yanıt yazılmadıysa hesap da yoktur. */
    private Long existingBotId() {
        if (botId != null) return botId;
        Long id = userRepository.findByEmail(EMAIL).map(User::getId).orElse(null);
        if (id != null) botId = id;
        return id;
    }

    public boolean isBot(Long userId) {
        return userId != null && userId.equals(existingBotId());
    }

    private User createBotUser() {
        // "hakem" adı başka bir kullanıcıda ise yedek ad kullan
        String username = userRepository.existsByUsername("hakem") ? "hakem_asistan" : "hakem";
        User u = new User(username, EMAIL,
                new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()), LocalDate.of(2026, 1, 1));
        u.setDisplayName(DISPLAY_NAME);
        u.setBio(BIO);
        u.setProfileImageUrl(AVATAR);
        u.setBannerImageUrl(BANNER);
        u.setVerified(true);
        User saved = userRepository.save(u);
        log.info("Hakem hesabı oluşturuldu: @{}", saved.getUsername());
        return saved;
    }

    /** Tweet ya da yanıt kaydedildikten sonra çağrılır. Yanıt yazdıysa onu döner. */
    public Optional<Post> replyIfNeeded(Post post) {
        try {
            if (post == null || post.getId() == null || isBot(post.getUserId())) return Optional.empty();
            // Onay bekleyen / kaldırılan tweet'e herkese açık yanıt yazılmaz (varlığını sızdırır). Onaylanınca yazılır.
            if (!post.isPubliclyVisible()) return Optional.empty();
            String label = post.getModerationLabel();
            Double score = post.getModerationScore();
            if (!ModerationLabels.isTck(label) || score == null || score < moderationPolicy.getMinConfidence()) {
                return Optional.empty();
            }
            Optional<Post> existing = findReply(post.getId());
            if (existing.isPresent()) return existing;

            String author = userRepository.findById(post.getUserId()).map(User::getUsername).orElse(null);
            if (author == null) return Optional.empty();
            // Yanıt modelin bu tweet için verdiği gerçek çıktıdan kurulur: 5 sınıfın olasılıkları,
            // tweette hedef alınan kişi ve hesabın daha önce işaretlenen paylaşımları.
            Map<String, Double> probs = moderationClient.classify(post.getContent())
                    .map(ModerationClient.Result::probs).orElse(Map.of());
            long prior = postRepository.countFlaggedBefore(post.getUserId(), post.getId(),
                    List.of(ModerationLabels.SOVME, ModerationLabels.TEHDIT, ModerationLabels.ASAGILAMA),
                    moderationPolicy.getMinConfidence());
            String text = TckBilgi.botYaniti(new TckBilgi.Girdi(author, label, score, probs,
                    target(post.getContent(), author), prior));
            if (text == null) return Optional.empty();

            Post reply = new Post();
            reply.setUserId(botUserId());
            reply.setParentId(post.getId());
            reply.setContent(text);
            reply.setLikeCount(0);
            reply.setRetweetCount(0);
            reply.setReplyCount(0);
            reply.setCreatedAt(LocalDateTime.now());
            reply.setModerationLabel(ModerationLabels.YOK);
            reply.setModerationScore(1.0);
            reply.setModerationStatus(ModerationStatus.APPROVED);
            reply.setNeedsReview(false);
            Post saved = postRepository.save(reply);

            post.setReplyCount((post.getReplyCount() == null ? 0 : post.getReplyCount()) + 1);
            postRepository.save(post);
            return Optional.of(saved);
        } catch (RuntimeException e) {
            // Bot yanıtı yazılamasa da kullanıcının tweet'i kaydedilmiş olmalı
            log.warn("Hakem yanıtı yazılamadı (post {}): {}", post == null ? null : post.getId(), e.getMessage());
            return Optional.empty();
        }
    }

    /** Tweette geçen ilk @kullanıcı (yazarın kendisi değilse). */
    private static String target(String content, String author) {
        if (content == null) return null;
        Matcher m = MENTION.matcher(content);
        while (m.find()) {
            if (!m.group(1).equalsIgnoreCase(author)) return m.group(1);
        }
        return null;
    }

    /** Tweet kaldırılınca Hakem'ın yanıtı da gizlenir. */
    public void hideReply(Long postId) {
        findReply(postId).ifPresent(r -> {
            r.setModerationStatus(ModerationStatus.HIDDEN);
            postRepository.save(r);
        });
    }

    public Optional<Post> findReply(Long postId) {
        Long id = existingBotId();
        if (id == null) return Optional.empty();
        return postRepository.findFirstByParentIdAndUserIdOrderByCreatedAtAsc(postId, id);
    }
}
