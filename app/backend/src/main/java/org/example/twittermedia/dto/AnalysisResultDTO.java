package org.example.twittermedia.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** Tweet analiz sonucu (tekil analiz, geçmiş ve admin toplu analiz ortak). */
public record AnalysisResultDTO(
        Long id,
        String text,
        String sourceUrl,
        String authorName,
        String label,
        String labelName,
        Double score,
        boolean offensive,
        Map<String, Double> probs,
        LocalDateTime createdAt
) {
}
