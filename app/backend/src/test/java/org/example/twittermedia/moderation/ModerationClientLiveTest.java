package org.example.twittermedia.moderation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** moderation/app.py localhost:8000'de çalışıyorsa koşar, değilse atlanır. */
class ModerationClientLiveTest {

    private final ModerationClient client = new ModerationClient("http://localhost:8000", true, 10000, 120000);

    @Test
    void classifiesAgainstRunningService() {
        var result = client.classify("@mehmet seni bulacağım ve öldüreceğim");
        assumeTrue(result.isPresent(), "moderasyon servisi çalışmıyor");
        assertEquals(ModerationLabels.TEHDIT, result.get().label());
        assertTrue(result.get().score() > 0.5);
        assertEquals(5, result.get().probs().size());
    }

    @Test
    void batchKeepsOrder() {
        var results = client.classifyBatch(List.of("Bugün hava çok güzel, herkese iyi günler", "Lan ne biçim maç bu amk"));
        assumeTrue(!results.isEmpty(), "moderasyon servisi çalışmıyor");
        assertEquals(ModerationLabels.YOK, results.get(0).label());
        assertEquals(ModerationLabels.HEDEFSIZ_KUFUR, results.get(1).label());
    }

    @Test
    void unreachableServiceFailsOpen() {
        var down = new ModerationClient("http://localhost:1", true, 500, 500);
        assertTrue(down.classify("merhaba").isEmpty());
        assertTrue(down.classifyBatch(List.of("merhaba")).isEmpty());
    }
}
