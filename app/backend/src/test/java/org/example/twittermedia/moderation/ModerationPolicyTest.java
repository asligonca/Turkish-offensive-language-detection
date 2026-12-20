package org.example.twittermedia.moderation;

import org.example.twittermedia.enums.ModerationStatus;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ModerationPolicyTest {

    private final ModerationPolicy policy = new ModerationPolicy(0.53, 0.53, 0.85);

    private static Optional<ModerationClient.Result> result(String label, double score) {
        return Optional.of(new ModerationClient.Result(label, score, ModerationLabels.isTck(label), Map.of(), "test"));
    }

    @Test
    void cleanTweetIsPublished() {
        var d = policy.decide(result(ModerationLabels.YOK, 0.9));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertFalse(d.needsReview());
        assertFalse(d.requiresConfirmation());
    }

    @Test
    void untargetedProfanityIsPublishedWithoutReview() {
        var d = policy.decide(result(ModerationLabels.HEDEFSIZ_KUFUR, 0.9));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertFalse(d.needsReview());
        assertFalse(d.requiresConfirmation());
        assertTrue(ModerationLabels.isSensitive(d.label()));
    }

    @Test
    void insultAsksForConfirmationAndGoesToQueue() {
        var d = policy.decide(result(ModerationLabels.SOVME, 0.8));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertTrue(d.requiresConfirmation());
        assertTrue(d.needsReview());
    }

    @Test
    void confidentThreatIsHeldForAdmin() {
        var d = policy.decide(result(ModerationLabels.TEHDIT, 0.9));
        assertEquals(ModerationStatus.PENDING, d.status());
        assertFalse(d.requiresConfirmation());
        assertTrue(d.needsReview());
    }

    @Test
    void lessConfidentThreatOnlyWarns() {
        var d = policy.decide(result(ModerationLabels.TEHDIT, 0.7));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertTrue(d.requiresConfirmation());
    }

    @Test
    void degradingSpeechIsReviewedButNotBlocked() {
        var d = policy.decide(result(ModerationLabels.ASAGILAMA, 0.95));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertFalse(d.requiresConfirmation());
        assertTrue(d.needsReview());
    }

    @Test
    void lowConfidenceTakesNoAutomaticAction() {
        var d = policy.decide(result(ModerationLabels.TEHDIT, 0.4));
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertFalse(d.requiresConfirmation());
        assertTrue(d.needsReview());
    }

    @Test
    void serviceDownPublishesAndQueues() {
        var d = policy.decide(Optional.empty());
        assertNull(d.label());
        assertEquals(ModerationStatus.APPROVED, d.status());
        assertTrue(d.needsReview());
    }
}
