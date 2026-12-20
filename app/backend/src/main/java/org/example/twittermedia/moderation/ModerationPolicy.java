package org.example.twittermedia.moderation;

import org.example.twittermedia.enums.ModerationStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Model tahminini yayın kararına çevirir.
 *
 * yok              -> yayınla
 * hedefsiz_kufur   -> yayınla, akışta bulanık göster
 * tck125_sovme     -> kullanıcıya "emin misin?" sor; onaylarsa yayınla + inceleme kuyruğu
 * tck106_tehdit    -> skor >= hold eşiği: admin onayına kadar yayınlama (PENDING); altı: sövme gibi
 * tck216_asagilama -> yayınla + inceleme kuyruğu (sınıfın precision'ı düşük, otomatik işlem yok)
 *
 * Skor min-confidence altındaysa hiçbir otomatik işlem yapılmaz, TCK etiketiyse yalnızca kuyruğa girer.
 * Servis kapalıysa etiket boş kalır, tweet yayınlanır ve kuyruğa girer (admin sonra toplu sınıflandırabilir).
 */
@Component
public class ModerationPolicy {

    private final double minConfidence;
    private final double warnThreshold;
    private final double holdThreshold;

    public ModerationPolicy(@Value("${moderation.threshold.min-confidence:0.53}") double minConfidence,
                            @Value("${moderation.threshold.warn:0.53}") double warnThreshold,
                            @Value("${moderation.threshold.hold:0.85}") double holdThreshold) {
        this.minConfidence = minConfidence;
        this.warnThreshold = warnThreshold;
        this.holdThreshold = holdThreshold;
    }

    public Decision decide(Optional<ModerationClient.Result> prediction) {
        if (prediction.isEmpty() || !ModerationLabels.isValid(prediction.get().label())) {
            return new Decision(null, null, ModerationStatus.APPROVED, true, false);
        }
        String label = prediction.get().label();
        double score = prediction.get().score() == null ? 0.0 : prediction.get().score();

        if (score < minConfidence) {
            return new Decision(label, score, ModerationStatus.APPROVED, ModerationLabels.isTck(label), false);
        }
        return switch (label) {
            case ModerationLabels.TEHDIT -> score >= holdThreshold
                    ? new Decision(label, score, ModerationStatus.PENDING, true, false)
                    : new Decision(label, score, ModerationStatus.APPROVED, true, score >= warnThreshold);
            case ModerationLabels.SOVME ->
                    new Decision(label, score, ModerationStatus.APPROVED, true, score >= warnThreshold);
            case ModerationLabels.ASAGILAMA ->
                    new Decision(label, score, ModerationStatus.APPROVED, true, false);
            default -> new Decision(label, score, ModerationStatus.APPROVED, false, false);
        };
    }

    public double getMinConfidence() {
        return minConfidence;
    }

    /**
     * @param requiresConfirmation kullanıcı onay vermeden kaydedilmemeli
     */
    public record Decision(String label, Double score, ModerationStatus status,
                           boolean needsReview, boolean requiresConfirmation) {
    }
}
