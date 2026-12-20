package org.example.twittermedia.service;

import org.example.twittermedia.dto.ModerationQueueItemDTO;
import org.example.twittermedia.entity.ModerationCorrection;
import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.Report;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.enums.ModerationStatus;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.ModerationPolicy;
import org.example.twittermedia.repository.ModerationCorrectionRepository;
import org.example.twittermedia.repository.PostRepository;
import org.example.twittermedia.repository.ReportRepository;
import org.example.twittermedia.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Admin moderasyon kuyruğu, kararlar, uyarı (strike) sistemi, etiket düzeltmeleri ve istatistikler. */
@Service
public class ModerationAdminService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final ModerationCorrectionRepository correctionRepository;
    private final ModerationClient moderationClient;
    private final ModerationPolicy moderationPolicy;
    private final org.example.twittermedia.moderation.HakemBot hakemBot;
    private final int strikeLimit;
    private final int restrictionHours;

    public ModerationAdminService(PostRepository postRepository, UserRepository userRepository,
                                  ReportRepository reportRepository,
                                  ModerationCorrectionRepository correctionRepository,
                                  ModerationClient moderationClient, ModerationPolicy moderationPolicy,
                                  org.example.twittermedia.moderation.HakemBot hakemBot,
                                  @Value("${moderation.strike.limit:3}") int strikeLimit,
                                  @Value("${moderation.strike.restriction-hours:24}") int restrictionHours) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.correctionRepository = correctionRepository;
        this.moderationClient = moderationClient;
        this.moderationPolicy = moderationPolicy;
        this.hakemBot = hakemBot;
        this.strikeLimit = strikeLimit;
        this.restrictionHours = restrictionHours;
    }

    public List<ModerationQueueItemDTO> getQueue() {
        return postRepository.findModerationQueue().stream().map(this::toQueueItem).toList();
    }

    /** Tweet uygun: yayınla, kuyruktan çıkar, şikayetleri kapat. */
    @Transactional
    public void approve(Long postId) {
        Post post = findPost(postId);
        post.setModerationStatus(ModerationStatus.APPROVED);
        post.setNeedsReview(false);
        postRepository.save(post);
        resolveReports(postId);
        hakemBot.replyIfNeeded(post);   // onaya kadar bekleyen TCK uyarısı şimdi yazılır
    }

    /** Tweet kaldırılır (HIDDEN), sahibine bir uyarı yazılır; limit dolunca geçici kısıtlama. */
    @Transactional
    public Map<String, Object> remove(Long postId) {
        Post post = findPost(postId);
        boolean alreadyHidden = post.getModerationStatus() == ModerationStatus.HIDDEN;
        post.setModerationStatus(ModerationStatus.HIDDEN);
        post.setNeedsReview(false);
        hakemBot.hideReply(postId);
        postRepository.save(post);
        resolveReports(postId);

        Map<String, Object> result = new LinkedHashMap<>();
        User user = userRepository.findById(post.getUserId()).orElse(null);
        if (user != null && !alreadyHidden) {
            int strikes = user.getStrikeCount() + 1;
            user.setStrikeCount(strikes);
            if (strikeLimit > 0 && strikes % strikeLimit == 0) {
                user.setRestrictedUntil(LocalDateTime.now().plusHours(restrictionHours));
            }
            userRepository.save(user);
            result.put("strikeCount", strikes);
            result.put("restrictedUntil", user.getRestrictedUntil());
        }
        return result;
    }

    /** Admin etiketi düzeltir; kayıt yeniden eğitim verisine girer. */
    @Transactional
    public void relabel(Long postId, String label, Long adminId) {
        if (!ModerationLabels.isValid(label)) {
            throw new RuntimeException("Geçersiz etiket: " + label);
        }
        Post post = findPost(postId);
        ModerationCorrection correction = new ModerationCorrection();
        correction.setPostId(postId);
        correction.setText(post.getContent());
        correction.setModelLabel(post.getModerationLabel());
        correction.setCorrectedLabel(label);
        correction.setAdminId(adminId);
        correctionRepository.save(correction);

        post.setModerationLabel(label);
        post.setModerationScore(1.0);   // insan kararı
        postRepository.save(post);
    }

    public void liftRestriction(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setRestrictedUntil(null);
        userRepository.save(user);
    }

    /** Sınıfı boş tweet'leri 64'lük gruplarla sınıflandırır. Servis kapalıysa 0 döner. */
    @Transactional
    public int backfill(int maxPosts) {
        int done = 0;
        while (done < maxPosts) {
            List<Post> batch = postRepository.findTop64ByModerationLabelIsNullOrderByIdAsc();
            if (batch.isEmpty()) break;
            List<ModerationClient.Result> results =
                    moderationClient.classifyBatch(batch.stream().map(Post::getContent).toList());
            if (results.size() != batch.size()) break;   // servis kapalı
            for (int i = 0; i < batch.size(); i++) {
                Post post = batch.get(i);
                ModerationPolicy.Decision d = moderationPolicy.decide(Optional.of(results.get(i)));
                post.setModerationLabel(d.label());
                post.setModerationScore(d.score());
                // Yayında olan tweet geri çekilmez; tehdit vb. yalnızca kuyruğa girer
                post.setNeedsReview(d.needsReview() || d.status() == ModerationStatus.PENDING);
                if (post.getModerationStatus() == null) {
                    post.setModerationStatus(ModerationStatus.APPROVED);
                }
            }
            postRepository.saveAll(batch);
            done += batch.size();
        }
        return done;
    }

    public Map<String, Object> getStats() {
        Map<String, Long> byLabel = new LinkedHashMap<>();
        for (String label : ModerationLabels.ALL) {
            byLabel.put(label, postRepository.countByModerationLabel(label));
        }
        byLabel.put("sınıfsız", postRepository.countByModerationLabelIsNull());

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("byLabel", byLabel);
        stats.put("labelNames", ModerationLabels.DISPLAY_NAMES);
        stats.put("pending", postRepository.countByModerationStatus(ModerationStatus.PENDING));
        stats.put("hidden", postRepository.countByModerationStatus(ModerationStatus.HIDDEN));
        stats.put("openReports", reportRepository.countByStatus(Report.OPEN));
        stats.put("queueSize", postRepository.findModerationQueue().size());
        stats.put("corrections", correctionRepository.count());
        stats.put("restrictedUsers", userRepository.findAll().stream().filter(User::isRestrictedNow).count());
        return stats;
    }

    /** Eğitim verisiyle aynı sütunlar: text, madde, etiket. */
    public String exportCorrectionsCsv() {
        StringBuilder sb = new StringBuilder("text,madde,etiket,model_madde,post_id,tarih\n");
        for (ModerationCorrection c : correctionRepository.findAllByOrderByCreatedAtAsc()) {
            sb.append(csv(c.getText())).append(',')
                    .append(c.getCorrectedLabel()).append(',')
                    .append(ModerationLabels.isTck(c.getCorrectedLabel()) ? "offensive" : "not_offensive").append(',')
                    .append(c.getModelLabel() == null ? "" : c.getModelLabel()).append(',')
                    .append(c.getPostId()).append(',')
                    .append(c.getCreatedAt()).append('\n');
        }
        return sb.toString();
    }

    private static String csv(String value) {
        String v = value == null ? "" : value;
        // Excel formül enjeksiyonunu önle
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private void resolveReports(Long postId) {
        List<Report> reports = reportRepository.findByPostIdAndStatus(postId, Report.OPEN);
        reports.forEach(r -> r.setStatus(Report.RESOLVED));
        reportRepository.saveAll(reports);
    }

    private Post findPost(Long postId) {
        return postRepository.findById(postId).orElseThrow(() -> new RuntimeException("Post not found"));
    }

    private ModerationQueueItemDTO toQueueItem(Post post) {
        User user = userRepository.findById(post.getUserId()).orElse(null);
        List<Report> reports = reportRepository.findByPostIdAndStatus(post.getId(), Report.OPEN);
        return new ModerationQueueItemDTO(
                post.getId(),
                post.getContent(),
                post.getUserId(),
                user == null ? "?" : user.getUsername(),
                user == null ? 0 : user.getStrikeCount(),
                post.getModerationLabel(),
                post.getModerationScore(),
                (post.getModerationStatus() == null ? ModerationStatus.APPROVED : post.getModerationStatus()).name(),
                Boolean.TRUE.equals(post.getNeedsReview()),
                reports.size(),
                reports.stream().map(Report::getCategory).distinct().toList(),
                post.getCreatedAt()
        );
    }
}
