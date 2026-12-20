package org.example.twittermedia.moderation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Modelin TCK sınıfları için ceza bilgisi (5237 sayılı TCK) ve Hakem hesabının yanıt metni.
 * Bilgilendirme amaçlıdır; kesin sonuç; kastın, bağlamın ve (gerekiyorsa) mağdurun şikâyetinin değerlendirilmesine bağlıdır.
 *
 * 125/1 hakaret: 3 ay - 2 yıl hapis veya adli para cezası; 125/4 alenen işlenirse 1/6 artırılır; şikâyete bağlı (131).
 * 106/1 tehdit (hayat, vücut, cinsel dokunulmazlık): 6 ay - 2 yıl hapis, şikâyet aranmaz; 106/2 silahla vb.: 2 - 5 yıl.
 * 216/2 halkın bir kesimini alenen aşağılama: 6 ay - 1 yıl hapis.
 */
public final class TckBilgi {

    public static final String UYARI = "(YZ tahmini, hukuki tavsiye değildir)";
    private static final int MAX = 280;

    /** Test setinde sınıf bazında F1 (model kartı): düşük olan sınıfta kullanıcı uyarılır. */
    private static final Map<String, Double> TEST_F1 = Map.of(ModerationLabels.ASAGILAMA, 0.46);

    private TckBilgi() {
    }

    /** DM uyarısı gibi tek satırlık bilgi. Null: TCK sınıfı değil. */
    public static String kisaCeza(String label) {
        if (label == null) return null;
        return switch (label) {
            case ModerationLabels.SOVME -> "TCK 125: hakaret 3 aydan 2 yıla kadar hapis veya adli para cezası gerektirebilir.";
            case ModerationLabels.TEHDIT -> "TCK 106: tehdit 6 aydan 2 yıla kadar hapis cezası gerektirebilir.";
            case ModerationLabels.ASAGILAMA -> "TCK 216: halkın bir kesimini alenen aşağılamak 6 aydan 1 yıla kadar hapis cezası gerektirebilir.";
            default -> null;
        };
    }

    /**
     * Hakem'in yanıtında kullanılan, modelden ve veritabanından gelen bilgiler.
     *
     * @param author        tweet sahibinin kullanıcı adı
     * @param label         modelin en olası sınıfı
     * @param score         o sınıfın olasılığı
     * @param probs         5 sınıfın tamamı (servis vermediyse boş olabilir)
     * @param target        tweette hedef alınan ilk @kullanıcı (yoksa null)
     * @param priorFlagged  bu hesabın daha önce TCK sınıfına girmiş paylaşım sayısı
     */
    public record Girdi(String author, String label, double score, Map<String, Double> probs,
                        String target, long priorFlagged) {
    }

    /** Null: TCK sınıfı değil. En fazla 280 karakter; sığmayan isteğe bağlı cümleler önem sırasına göre düşer. */
    public static String botYaniti(Girdi g) {
        String suc = switch (g.label() == null ? "" : g.label()) {
            // Ad sonuna ek getirmek (ünlü uyumu) güvenilmez; hedef parantezle yazılır
            case ModerationLabels.SOVME -> g.target() != null ? "hakaret (hedef: @" + g.target() + ")" : "bir kişiye yönelik hakaret";
            case ModerationLabels.TEHDIT -> g.target() != null ? "tehdit (hedef: @" + g.target() + ")" : "tehdit";
            case ModerationLabels.ASAGILAMA -> "bir topluluğu aşağılayan söylem";
            default -> null;
        };
        if (suc == null) return null;

        // 1) Modelin kararı: güven düzeyine göre ifade
        String yuzde = pct(g.score());
        String karar;
        if (g.score() >= 0.90) {
            karar = "Model bu paylaşımı yüksek güvenle (" + yuzde + ") " + suc + " sayıyor.";
        } else if (g.score() >= 0.70) {
            karar = "Model bu paylaşımı " + yuzde + " olasılıkla " + suc + " sayıyor.";
        } else {
            karar = "Model bu paylaşımda " + suc + " görüyor, ama emin değil (" + yuzde + "); yanlış alarm olabilir.";
        }

        // 2) İlgili madde: bağlama göre
        String madde = switch (g.label()) {
            case ModerationLabels.SOVME -> "TCK 125: 3 aydan 2 yıla kadar hapis veya adli para cezası; herkese açık paylaşımda ceza 1/6 artar.";
            case ModerationLabels.TEHDIT -> "TCK 106: 6 aydan 2 yıla kadar hapis; silahla ya da kimliği gizleyerek yapılırsa 2-5 yıl.";
            default -> "TCK 216/2: halkın bir kesimini alenen aşağılamanın cezası 6 aydan 1 yıla kadar hapis.";
        };

        // 3) İsteğe bağlı, veriye dayalı cümleler (önem sırasıyla)
        List<String> ek = new ArrayList<>();
        Double f1 = TEST_F1.get(g.label());
        if (f1 != null) ek.add("Bu sınıfta model zayıf (F1 " + String.format(java.util.Locale.ROOT, "%.2f", f1) + ").");
        if (g.priorFlagged() > 0) {
            ek.add("Bu hesabın işaretlenen " + (g.priorFlagged() + 1) + ". paylaşımı.");
        }
        String ikinci = ikinciOlasilik(g);
        if (ikinci != null) ek.add(ikinci);
        if (ModerationLabels.SOVME.equals(g.label())) ek.add("Soruşturma mağdurun şikâyetine bağlıdır.");
        if (ModerationLabels.TEHDIT.equals(g.label())) ek.add("Hayata yönelik tehditte şikâyet aranmaz.");

        String metin = "@" + g.author() + " " + karar + " " + madde;
        for (String e : ek) {
            if ((metin + " " + e + " " + UYARI).length() <= MAX) metin += " " + e;
        }
        if ((metin + " " + UYARI).length() <= MAX) metin += " " + UYARI;
        return metin.length() > MAX ? metin.substring(0, MAX) : metin;
    }

    /** Model ikinci bir sınıfa da kayda değer olasılık verdiyse (%8 ve üstü) onu söyler. */
    private static String ikinciOlasilik(Girdi g) {
        if (g.probs() == null || g.probs().isEmpty()) return null;
        return g.probs().entrySet().stream()
                .filter(e -> !e.getKey().equals(g.label()) && e.getValue() != null && e.getValue() >= 0.08)
                .max(Comparator.comparingDouble(Map.Entry::getValue))
                .map(e -> "İkinci olasılık: " + kisaAd(e.getKey()) + " " + pct(e.getValue()) + ".")
                .orElse(null);
    }

    private static String kisaAd(String label) {
        return switch (label) {
            case ModerationLabels.YOK -> "uygun";
            case ModerationLabels.HEDEFSIZ_KUFUR -> "hedefsiz küfür";
            case ModerationLabels.SOVME -> "hakaret";
            case ModerationLabels.TEHDIT -> "tehdit";
            case ModerationLabels.ASAGILAMA -> "aşağılama";
            default -> label;
        };
    }

    private static String pct(double p) {
        return "%" + Math.round(p * 100);
    }
}
