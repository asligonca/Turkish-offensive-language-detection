package org.example.twittermedia.moderation;

import java.util.List;
import java.util.Map;

/** Modelin 5 sınıfı (config.json id2label sırası) ve Türkçe görünen adları. */
public final class ModerationLabels {

    public static final String YOK = "yok";
    public static final String HEDEFSIZ_KUFUR = "hedefsiz_kufur";
    public static final String SOVME = "tck125_sovme";
    public static final String TEHDIT = "tck106_tehdit";
    public static final String ASAGILAMA = "tck216_asagilama";

    public static final List<String> ALL = List.of(YOK, HEDEFSIZ_KUFUR, SOVME, TEHDIT, ASAGILAMA);

    public static final Map<String, String> DISPLAY_NAMES = Map.of(
            YOK, "Uygun",
            HEDEFSIZ_KUFUR, "Hedefsiz küfür",
            SOVME, "Hakaret / sövme (TCK 125)",
            TEHDIT, "Tehdit (TCK 106)",
            ASAGILAMA, "Aşağılama (TCK 216)"
    );

    private ModerationLabels() {
    }

    public static boolean isValid(String label) {
        return label != null && ALL.contains(label);
    }

    /** Eğitimdeki "offensive" tanımı: yalnızca TCK maddeleri. */
    public static boolean isTck(String label) {
        return SOVME.equals(label) || TEHDIT.equals(label) || ASAGILAMA.equals(label);
    }

    /** Akışta bulanık gösterilecek içerik. */
    public static boolean isSensitive(String label) {
        return HEDEFSIZ_KUFUR.equals(label);
    }

    public static String displayName(String label) {
        return label == null ? "-" : DISPLAY_NAMES.getOrDefault(label, label);
    }
}
