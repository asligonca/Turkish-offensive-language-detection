package org.example.twittermedia.moderation;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * x.com / twitter.com tweet linkinden metni, X'in herkese açık oEmbed servisiyle alır
 * (publish.x.com; giriş veya API anahtarı gerekmez). Yalnızca bu sabit hosta istek atılır.
 */
@Component
public class TweetFetcher {

    // https://x.com/kullanici/status/123..., twitter.com, mobile.twitter.com, www.* ; sorgu parametreleri yok sayılır
    private static final Pattern TWEET_URL = Pattern.compile(
            "^(?:https?://)?(?:www\\.|mobile\\.)?(?:x|twitter)\\.com/([A-Za-z0-9_]{1,15})/status(?:es)?/(\\d{1,25})(?:[/?#].*)?$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FIRST_PARAGRAPH = Pattern.compile("<p[^>]*>(.*?)</p>", Pattern.DOTALL);

    private final RestClient restClient;

    public TweetFetcher() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public static boolean looksLikeTweetUrl(String input) {
        return input != null && TWEET_URL.matcher(input.trim()).matches();
    }

    public record FetchedTweet(String text, String authorName, String url) {
    }

    /** @throws IllegalArgumentException link geçersizse, IllegalStateException tweet alınamazsa */
    public FetchedTweet fetch(String input) {
        Matcher m = TWEET_URL.matcher(input.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Bu bir tweet linki değil. Örnek: https://x.com/kullanici/status/123…");
        }
        String canonical = "https://twitter.com/" + m.group(1) + "/status/" + m.group(2);
        URI uri = UriComponentsBuilder.fromUriString("https://publish.x.com/oembed")
                .queryParam("url", canonical)
                .queryParam("omit_script", "true")
                .queryParam("dnt", "true")
                .encode().build().toUri();

        Map<?, ?> body;
        try {
            body = restClient.get().uri(uri).retrieve().body(Map.class);
        } catch (Exception e) {
            throw new IllegalStateException("Tweet alınamadı. Tweet silinmiş, korumalı hesaba ait ya da X'e ulaşılamıyor olabilir.");
        }
        String html = body == null ? null : (String) body.get("html");
        String text = Optional.ofNullable(html).map(TweetFetcher::extractText).orElse("");
        if (text.isBlank()) {
            throw new IllegalStateException("Tweet metni bulunamadı (yalnızca görsel içeren bir tweet olabilir).");
        }
        String author = body.get("author_name") instanceof String s ? s : null;
        return new FetchedTweet(text, author, "https://x.com/" + m.group(1) + "/status/" + m.group(2));
    }

    /** oEmbed blockquote içindeki ilk <p>: <br> -> satır sonu, etiketler atılır, HTML karakterleri çözülür. */
    static String extractText(String html) {
        Matcher p = FIRST_PARAGRAPH.matcher(html);
        if (!p.find()) return "";
        String inner = p.group(1).replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "");
        return HtmlUtils.htmlUnescape(inner).trim();
    }
}
