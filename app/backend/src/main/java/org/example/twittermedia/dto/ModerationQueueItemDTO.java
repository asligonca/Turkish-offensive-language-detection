package org.example.twittermedia.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Admin moderasyon kuyruğundaki bir tweet. */
public record ModerationQueueItemDTO(
        Long postId,
        String content,
        Long userId,
        String username,
        int userStrikeCount,
        String moderationLabel,
        Double moderationScore,
        String moderationStatus,
        boolean needsReview,
        long openReportCount,
        List<String> reportCategories,
        LocalDateTime createdAt
) {
}
