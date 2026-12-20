package org.example.twittermedia.moderation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TweetFetcherTest {

    @Test
    void recognisesTweetLinks() {
        assertTrue(TweetFetcher.looksLikeTweetUrl("https://x.com/jack/status/20"));
        assertTrue(TweetFetcher.looksLikeTweetUrl("x.com/jack/status/20?s=46&t=abc"));
        assertTrue(TweetFetcher.looksLikeTweetUrl("https://mobile.twitter.com/Some_User/status/1234567890/photo/1"));
        assertFalse(TweetFetcher.looksLikeTweetUrl("https://x.com/jack"));
        assertFalse(TweetFetcher.looksLikeTweetUrl("https://evil.com/x.com/jack/status/20"));
        assertFalse(TweetFetcher.looksLikeTweetUrl("sen tam bir şerefsizsin"));
    }

    @Test
    void extractsParagraphText() {
        String html = "<blockquote class=\"twitter-tweet\"><p lang=\"tr\" dir=\"ltr\">Merhaba &amp; selam<br>ikinci satır "
                + "<a href=\"https://t.co/x\">#gündem</a></p>&mdash; Ali (@ali) <a href=\"#\">1 Ocak</a></blockquote>";
        assertEquals("Merhaba & selam\nikinci satır #gündem", TweetFetcher.extractText(html));
    }

    @Test
    void fetchesPublicTweetWhenOnline() {
        try {
            var t = new TweetFetcher().fetch("https://x.com/jack/status/20");
            assertEquals("just setting up my twttr", t.text());
            assertEquals("jack", t.authorName());
        } catch (IllegalStateException offline) {
            org.junit.jupiter.api.Assumptions.abort("X'e ulaşılamadı");
        }
    }
}
