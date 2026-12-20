package org.example.twittermedia.notification;

import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.entity.Follow;
import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.moderation.HakemBot;
import org.example.twittermedia.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Bildirimler sunucuda üretilir: takip, beğeni, retweet, yanıt, alıntı, bahsetme.
 * Her olay kendi zamanıyla gelir (eskiden beğeni bildirimi tweet'in atılma saatini gösteriyordu).
 */
@Service
public class NotificationService {

    public record Item(String type, UserDTO actor, Long postId, String postContent,
                       Long targetPostId, String targetContent, LocalDateTime createdAt, boolean unread) {}

    private static final int LIMIT = 100;

    private final UserRepository users;
    private final FollowRepository follows;
    private final LikeRepository likes;
    private final RetweetRepository retweets;
    private final PostRepository posts;
    private final HakemBot hakemBot;

    public NotificationService(UserRepository users, FollowRepository follows, LikeRepository likes,
                               RetweetRepository retweets, PostRepository posts, HakemBot hakemBot) {
        this.users = users;
        this.follows = follows;
        this.likes = likes;
        this.retweets = retweets;
        this.posts = posts;
        this.hakemBot = hakemBot;
    }

    public List<Item> list(Long me) {
        User user = users.findById(me).orElseThrow();
        LocalDateTime seen = user.getNotificationsSeenAt();
        Map<Long, Optional<User>> userCache = new HashMap<>();
        Map<Long, Optional<Post>> postCache = new HashMap<>();
        List<Item> out = new ArrayList<>();

        java.util.function.Function<Long, Optional<User>> actor = id -> userCache.computeIfAbsent(id, users::findById);
        java.util.function.Function<Long, Optional<Post>> post = id -> postCache.computeIfAbsent(id, posts::findById);

        for (Follow f : follows.findByFollowingId(me)) {
            add(out, "follow", actor.apply(f.getFollowerId()), null, null, f.getCreatedAt(), seen);
        }
        likes.findLikesOfUser(me).stream().limit(LIMIT).forEach(l ->
                add(out, "like", actor.apply(l.getUserId()), null, post.apply(l.getPostId()).orElse(null), l.getCreatedAt(), seen));
        retweets.findRetweetsOfUser(me).stream().limit(LIMIT).forEach(r ->
                add(out, "retweet", actor.apply(r.getUserId()), null, post.apply(r.getPostId()).orElse(null), r.getCreatedAt(), seen));
        posts.findRepliesToUser(me).stream().filter(Post::isPubliclyVisible).limit(LIMIT).forEach(r ->
                add(out, hakemBot.isBot(r.getUserId()) ? "hakem" : "reply", actor.apply(r.getUserId()), r,
                        post.apply(r.getParentId()).orElse(null), r.getCreatedAt(), seen));
        posts.findQuotesOfUser(me).stream().filter(Post::isPubliclyVisible).limit(LIMIT).forEach(q ->
                add(out, "quote", actor.apply(q.getUserId()), q, post.apply(q.getQuotedPostId()).orElse(null), q.getCreatedAt(), seen));

        // "@ali" "@ali_veli"yi kapsamasın: tam kullanıcı adı eşleşmesi
        Pattern mention = Pattern.compile("(?i)(^|[^A-Za-z0-9_])@" + Pattern.quote(user.getUsername()) + "(?![A-Za-z0-9_])");
        posts.findMentionCandidates(user.getUsername(), me).stream()
                .filter(Post::isPubliclyVisible)
                .filter(p -> !hakemBot.isBot(p.getUserId()))          // Hakem'in uyarısı zaten "hakem" olarak geliyor
                .filter(p -> mention.matcher(p.getContent()).find())
                .filter(p -> p.getParentId() == null || post.apply(p.getParentId()).map(pp -> !pp.getUserId().equals(me)).orElse(true))
                .limit(LIMIT)
                .forEach(p -> add(out, "mention", actor.apply(p.getUserId()), p, null, p.getCreatedAt(), seen));

        out.sort((a, b) -> b.createdAt().compareTo(a.createdAt()));
        return out.size() > LIMIT ? out.subList(0, LIMIT) : out;
    }

    public long unreadCount(Long me) {
        return list(me).stream().filter(Item::unread).count();
    }

    public void markSeen(Long me) {
        users.findById(me).ifPresent(u -> {
            u.setNotificationsSeenAt(LocalDateTime.now());
            users.save(u);
        });
    }

    private void add(List<Item> out, String type, Optional<User> actor, Post post, Post target,
                     LocalDateTime at, LocalDateTime seen) {
        if (actor.isEmpty() || !actor.get().isEnabled() || at == null) return;
        if (target != null && !target.isPubliclyVisible()) return;
        User a = actor.get();
        UserDTO dto = new UserDTO(a.getId(), a.getUsername(), a.getDisplayName(), a.getProfileImageUrl(), a.isVerified());
        dto.setBot(hakemBot.isBot(a.getId()));
        out.add(new Item(type, dto,
                post == null ? null : post.getId(), post == null ? null : post.getContent(),
                target == null ? null : target.getId(), target == null ? null : target.getContent(),
                at, seen == null || at.isAfter(seen)));
    }
}
