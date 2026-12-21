package org.example.twittermedia.service;

import org.example.twittermedia.dto.AnalysisResultDTO;
import org.example.twittermedia.entity.TweetAnalysis;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.TweetFetcher;
import org.example.twittermedia.repository.TweetAnalysisRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** "Tweet analiz" sayfası ve admin toplu analiz. */
@Service
public class AnalysisService {

    public static final int MAX_TEXT = 2000;      // moderation/app.py ile aynı sınır
    public static final int MAX_BATCH = 64;

    private final ModerationClient moderationClient;
    private final TweetFetcher tweetFetcher;
    private final TweetAnalysisRepository repository;

    public AnalysisService(ModerationClient moderationClient, TweetFetcher tweetFetcher,
                           TweetAnalysisRepository repository) {
        this.moderationClient = moderationClient;
        this.tweetFetcher = tweetFetcher;
        this.repository = repository;
    }

    /** input: tweet metni veya x.com/twitter.com linki. */
    public AnalysisResultDTO analyze(Long userId, String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Analiz için bir tweet metni ya da linki yapıştırın.");
        }
        String text = input.trim();
        String sourceUrl = null;
        String author = null;
        // x.com / twitter.com bağlantısı gibi görünüp tweet bağlantısı olmayan girdi metin diye analiz edilmez
        if (!TweetFetcher.looksLikeTweetUrl(text)
                && text.trim().matches("(?i)^(https?://)?(www\\.|mobile\\.)?(x|twitter)\\.com(/\\S*)?$")) {
            throw new IllegalArgumentException("Bu bir tweet bağlantısı değil. Biçim: https://x.com/kullanici/status/123…");
        }
        if (TweetFetcher.looksLikeTweetUrl(text)) {
            TweetFetcher.FetchedTweet tweet = tweetFetcher.fetch(text);
            text = tweet.text();
            sourceUrl = tweet.url();
            author = tweet.authorName();
        }
        if (text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("Metin en fazla " + MAX_TEXT + " karakter olabilir.");
        }
        ModerationClient.Result result = moderationClient.classify(text)
                .orElseThrow(() -> new IllegalStateException("Model servisine ulaşılamadı. moderation/app.py çalışıyor mu?"));

        TweetAnalysis a = new TweetAnalysis();
        a.setUserId(userId);
        a.setText(text);
        a.setSourceUrl(sourceUrl);
        a.setAuthorName(author);
        a.setLabel(result.label());
        a.setScore(result.score());
        a.setProbsJson(toJson(result.probs()));
        return toDto(repository.save(a));
    }

    public List<AnalysisResultDTO> history(Long userId, int limit) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, Math.min(Math.max(limit, 1), 200)))
                .stream().map(this::toDto).toList();
    }

    public void delete(Long userId, Long id) {
        TweetAnalysis a = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Analiz bulunamadı."));
        if (!a.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Bu analiz size ait değil.");
        }
        repository.delete(a);
    }

    /** Kullanıcının kendi analizindeki metin için kelime katkıları (SHAP). label null ise tahmin edilen sınıf. */
    public Map<String, Object> explain(Long userId, Long id, String label) {
        TweetAnalysis a = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Analiz bulunamadı."));
        if (!a.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Bu analiz size ait değil.");
        }
        if (label != null && !label.isBlank() && !ModerationLabels.DISPLAY_NAMES.containsKey(label)) {
            throw new IllegalArgumentException("Bilinmeyen sınıf: " + label);
        }
        Map<String, Object> out = new LinkedHashMap<>(moderationClient.explain(a.getText(), label)
                .orElseThrow(() -> new IllegalStateException("Açıklama alınamadı. moderation/app.py çalışıyor ve /explain ucu var mı?")));
        Object explained = out.get("explained_label");
        out.put("explained_label_name", ModerationLabels.displayName(explained == null ? null : explained.toString()));
        return out;
    }

    /** Admin toplu analiz: en fazla 64 metin, kaydedilmez. Boş satırlar "bos" olarak döner. */
    public List<AnalysisResultDTO> batch(List<String> texts) {
        if (texts == null || texts.isEmpty()) return List.of();
        if (texts.size() > MAX_BATCH) {
            throw new IllegalArgumentException("Tek istekte en fazla " + MAX_BATCH + " metin gönderilebilir.");
        }
        List<String> cleaned = texts.stream()
                .map(t -> t == null ? "" : t.trim())
                .map(t -> t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t)
                .toList();
        List<String> nonEmpty = cleaned.stream().filter(t -> !t.isEmpty()).toList();
        List<ModerationClient.Result> results = moderationClient.classifyBatch(nonEmpty);
        if (!nonEmpty.isEmpty() && results.size() != nonEmpty.size()) {
            throw new IllegalStateException("Model servisine ulaşılamadı. moderation/app.py çalışıyor mu?");
        }
        List<AnalysisResultDTO> out = new ArrayList<>();
        int j = 0;
        for (String t : cleaned) {
            if (t.isEmpty()) {
                out.add(new AnalysisResultDTO(null, "", null, null, null, "Boş", null, false, Map.of(), null));
            } else {
                ModerationClient.Result r = results.get(j++);
                out.add(new AnalysisResultDTO(null, t, null, null, r.label(), ModerationLabels.displayName(r.label()),
                        r.score(), ModerationLabels.isTck(r.label()), r.probs(), null));
            }
        }
        return out;
    }

    private AnalysisResultDTO toDto(TweetAnalysis a) {
        return new AnalysisResultDTO(a.getId(), a.getText(), a.getSourceUrl(), a.getAuthorName(), a.getLabel(),
                ModerationLabels.displayName(a.getLabel()), a.getScore(), ModerationLabels.isTck(a.getLabel()),
                fromJson(a.getProbsJson()), a.getCreatedAt());
    }

    // Basit, bağımlılıksız: {"yok":0.0123,...} (anahtarlar sabit sınıf adları)
    private static String toJson(Map<String, Double> probs) {
        if (probs == null) return "{}";
        return probs.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":" + e.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static Map<String, Double> fromJson(String json) {
        Map<String, Double> map = new LinkedHashMap<>();
        if (json == null || json.length() < 2) return map;
        for (String part : json.substring(1, json.length() - 1).split(",")) {
            String[] kv = part.split(":");
            if (kv.length == 2) {
                map.put(kv[0].replace("\"", "").trim(), Double.valueOf(kv[1].trim()));
            }
        }
        return map;
    }
}
