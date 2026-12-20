package org.example.twittermedia.service;

import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.Report;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.repository.PostRepository;
import org.example.twittermedia.repository.ReportRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/** Kullanıcı şikayetleri. Model, şikayet formunda kategoriyi önceden seçmek için öneri verir. */
@Service
public class ReportService {

    public static final String OTHER = "diger";

    private final ReportRepository reportRepository;
    private final PostRepository postRepository;
    private final ModerationClient moderationClient;

    public ReportService(ReportRepository reportRepository, PostRepository postRepository,
                         ModerationClient moderationClient) {
        this.reportRepository = reportRepository;
        this.postRepository = postRepository;
        this.moderationClient = moderationClient;
    }

    /** Kayıtlı etiket varsa onu, yoksa modeli çağırıp öneri döner. */
    public Map<String, Object> suggest(Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Tweet bulunamadı!"));
        String label = post.getModerationLabel();
        Double score = post.getModerationScore();
        if (label == null) {
            var result = moderationClient.classify(post.getContent());
            if (result.isPresent()) {
                label = result.get().label();
                score = result.get().score();
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("label", label);
        body.put("labelName", ModerationLabels.displayName(label));
        body.put("score", score);
        body.put("categories", ModerationLabels.DISPLAY_NAMES);
        body.put("disclaimer", "Bu öneri bir yapay zekâ modelinin tahminidir, hukuki bir değerlendirme değildir.");
        return body;
    }

    public void report(Long reporterId, Long postId, String category, String note) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Tweet bulunamadı!"));
        if (!post.isPubliclyVisible()) {
            throw new RuntimeException("Tweet bulunamadı!");
        }
        if (post.getUserId().equals(reporterId)) {
            throw new RuntimeException("Kendi tweet'inizi şikayet edemezsiniz.");
        }
        if (category == null || !(ModerationLabels.isValid(category) || OTHER.equals(category))) {
            throw new RuntimeException("Geçersiz şikayet kategorisi.");
        }
        if (note != null && note.length() > 500) {
            throw new RuntimeException("Açıklama 500 karakterden uzun olamaz.");
        }
        if (reportRepository.existsByPostIdAndReporterIdAndStatus(postId, reporterId, Report.OPEN)) {
            throw new RuntimeException("Bu tweet'i zaten şikayet ettiniz.");
        }
        Report report = new Report();
        report.setPostId(postId);
        report.setReporterId(reporterId);
        report.setCategory(category);
        report.setSuggestedLabel(post.getModerationLabel());
        report.setNote(note);
        reportRepository.save(report);
    }
}
