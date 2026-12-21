package org.example.twittermedia.moderation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Python moderasyon servisini (moderation/app.py) çağırır.
 * Servis kapalıysa veya hata verirse boş döner: tweet yine kaydedilir, sınıfı boş kalır (fail-open).
 */
@Service
public class ModerationClient {

    private static final Logger log = LoggerFactory.getLogger(ModerationClient.class);

    private final RestClient restClient;
    private final RestClient batchClient;   // 64 metin CPU'da birkaç saniye sürebilir
    private final RestClient explainClient; // SHAP açıklaması tweet başına onlarca saniye sürebilir
    private final boolean enabled;

    public ModerationClient(@Value("${moderation.url:http://localhost:8000}") String baseUrl,
                            @Value("${moderation.enabled:true}") boolean enabled,
                            @Value("${moderation.timeout-ms:3000}") int timeoutMs,
                            @Value("${moderation.explain-timeout-ms:120000}") int explainTimeoutMs) {
        this.restClient = client(baseUrl, timeoutMs, timeoutMs);
        this.batchClient = client(baseUrl, timeoutMs, Math.max(timeoutMs, 60000));
        this.explainClient = client(baseUrl, timeoutMs, Math.max(timeoutMs, explainTimeoutMs));
        this.enabled = enabled;
    }

    private static RestClient client(String baseUrl, int connectMs, int readMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectMs));
        factory.setReadTimeout(Duration.ofMillis(readMs));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public Optional<Result> classify(String text) {
        if (!enabled || text == null || text.isBlank()) {
            return Optional.empty();
        }
        try {
            Result result = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", text))
                    .retrieve()
                    .body(Result.class);
            return Optional.ofNullable(result);
        } catch (Exception e) {
            log.warn("Moderasyon servisine ulaşılamadı, tweet sınıfsız kaydedilecek: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Toplu sınıflandırma (en fazla 64 metin). Servis kapalıysa boş liste döner. */
    public List<Result> classifyBatch(List<String> texts) {
        if (!enabled || texts == null || texts.isEmpty()) {
            return List.of();
        }
        try {
            Result[] results = batchClient.post()
                    .uri("/predict/batch")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("texts", texts))
                    .retrieve()
                    .body(Result[].class);
            return results == null ? List.of() : List.of(results);
        } catch (Exception e) {
            log.warn("Moderasyon servisine ulaşılamadı (toplu): {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * SHAP açıklaması (moderation/app.py /explain). label null ise tahmin edilen sınıf açıklanır.
     * Yanıt olduğu gibi aktarılır: label, explained_label, score, base_value, clean_text, tokens, words, model, method.
     */
    public Optional<Map<String, Object>> explain(String text, String label) {
        if (!enabled || text == null || text.isBlank()) {
            return Optional.empty();
        }
        Map<String, Object> body = new HashMap<>();
        body.put("text", text);
        if (label != null && !label.isBlank()) {
            body.put("label", label);
        }
        try {
            Map<String, Object> result = explainClient.post()
                    .uri("/explain")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            return Optional.ofNullable(result);
        } catch (Exception e) {
            log.warn("Moderasyon servisinden açıklama alınamadı: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** /predict yanıtı. label: yok | hedefsiz_kufur | tck125_sovme | tck106_tehdit | tck216_asagilama */
    public record Result(String label, Double score, Boolean offensive, Map<String, Double> probs, String model) {
    }
}
