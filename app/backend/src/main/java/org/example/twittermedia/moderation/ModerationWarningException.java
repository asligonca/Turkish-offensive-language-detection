package org.example.twittermedia.moderation;

import java.util.HashMap;
import java.util.Map;

/** İçerik hakaret içerebilir; kullanıcı onay verirse (confirmOffensive=true) tekrar gönderilir. */
public class ModerationWarningException extends RuntimeException {

    private final String label;
    private final Double score;

    public ModerationWarningException(String label, Double score) {
        this(label, score, "Bu ifade " + ModerationLabels.displayName(label) + " içerebilir. Yine de paylaşılsın mı?");
    }

    private ModerationWarningException(String label, Double score, String message) {
        super(message);
        this.label = label;
        this.score = score;
    }

    /** DM için: mesajın alıcıya zarar verebileceğini söyler. */
    public static ModerationWarningException forMessage(String label, Double score) {
        long yuzde = Math.round((score == null ? 0 : score) * 100);
        return new ModerationWarningException(label, score,
                "Bu mesaj karşı tarafı incitebilir: model %" + yuzde + " olasılıkla "
                        + ModerationLabels.displayName(label) + " olarak değerlendirdi. Yine de gönderilsin mi?");
    }

    public String getLabel() {
        return label;
    }

    public Double getScore() {
        return score;
    }

    /** 409 gövdesi: istemci kullanıcıya sorar, onaylarsa confirmOffensive=true ile tekrar gönderir. */
    public Map<String, Object> toBody() {
        Map<String, Object> body = new HashMap<>();
        body.put("requiresConfirmation", true);
        body.put("label", label);
        body.put("labelName", ModerationLabels.displayName(label));
        body.put("score", score);
        body.put("message", getMessage());
        body.put("penalty", TckBilgi.kisaCeza(label));
        return body;
    }
}
