package org.example.twittermedia.service.Impl;

import org.example.twittermedia.security.Viewer;

import org.example.twittermedia.dto.MediaDTO;
import org.example.twittermedia.dto.PostResponseDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.entity.*;
import org.example.twittermedia.enums.ModerationStatus;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.ModerationPolicy;
import org.example.twittermedia.moderation.ModerationWarningException;
import org.example.twittermedia.moderation.HakemBot;
import org.example.twittermedia.repository.*;
import org.example.twittermedia.service.MediaService;
import org.example.twittermedia.service.PostService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final MediaService mediaService;
    private final UserRepository userRepository;
    private final MediaRepository mediaRepository;
    private final FollowRepository followRepository;
    private final LikeRepository likeRepository;
    private final RetweetRepository retweetRepository;
    private final BookmarkRepository bookmarkRepository;
    private final ModerationClient moderationClient;
    private final ModerationPolicy moderationPolicy;
    private final HakemBot hakemBot;

    public PostServiceImpl(PostRepository postRepository, MediaService mediaService, UserRepository userRepository, MediaRepository mediaRepository, FollowRepository followRepository, LikeRepository likeRepository, RetweetRepository retweetRepository, BookmarkRepository bookmarkRepository,
                           ModerationClient moderationClient, ModerationPolicy moderationPolicy, HakemBot hakemBot) {
        this.hakemBot = hakemBot;
        this.moderationClient = moderationClient;
        this.moderationPolicy = moderationPolicy;
        this.postRepository = postRepository;
        this.mediaService = mediaService;
        this.userRepository = userRepository;
        this.mediaRepository = mediaRepository;
        this.followRepository = followRepository;
        this.likeRepository = likeRepository;
        this.retweetRepository = retweetRepository;
        this.bookmarkRepository = bookmarkRepository;
    }

    @Override
    public PostResponseDTO createPost(Long userId, String content, List<Long> mediaIds, boolean confirmOffensive) {
        return createPost(userId, content, mediaIds, confirmOffensive, null);
    }

    @Override
    public PostResponseDTO createPost(Long userId, String content, List<Long> mediaIds, boolean confirmOffensive, Long quotedPostId) {
        if (quotedPostId != null) {
            findVisiblePost(quotedPostId, userId);   // gizli / silinmiş tweet alıntılanamaz
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("Tweet içeriği boş olamaz!");
        }

        if (content.length() > 280) {
            throw new RuntimeException("Tweet 280 karakterden uzun olamaz!");
        }

        assertNotRestricted(userId);
        mediaService.attachToPost(mediaIds, userId, null);   // önce doğrula: hata varsa tweet kaydedilmez
        ModerationPolicy.Decision decision = moderate(content, confirmOffensive);

        Post post = new Post();
        applyDecision(post, decision);
        post.setUserId(userId);
        post.setContent(content);
        post.setQuotedPostId(quotedPostId);
        post.setLikeCount(0);
        post.setRetweetCount(0);
        post.setReplyCount(0);
        post.setCreatedAt(LocalDateTime.now());

        Post savedPost = postRepository.save(post);

        mediaService.attachToPost(mediaIds, userId, savedPost.getId());

        hakemBot.replyIfNeeded(savedPost);
        return convertToResponseDTO(savedPost, userId);
    }

    // ===================== Moderasyon yardımcıları =====================

    private void assertNotRestricted(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        if (user.isRestrictedNow()) {
            throw new RuntimeException("Hesabınız " + user.getRestrictedUntil().withNano(0)
                    + " tarihine kadar tweet atamaz (topluluk kuralları ihlali).");
        }
    }

    /** Modeli çağırır; uyarı gerekiyorsa ve kullanıcı onaylamadıysa ModerationWarningException fırlatır. */
    private ModerationPolicy.Decision moderate(String content, boolean confirmOffensive) {
        ModerationPolicy.Decision decision = moderationPolicy.decide(moderationClient.classify(content));
        if (decision.requiresConfirmation() && !confirmOffensive) {
            throw new ModerationWarningException(decision.label(), decision.score());
        }
        return decision;
    }

    private void applyDecision(Post post, ModerationPolicy.Decision decision) {
        post.setModerationLabel(decision.label());
        post.setModerationScore(decision.score());
        post.setModerationStatus(decision.status());
        post.setNeedsReview(decision.needsReview());
    }

    /** Tweet yoksa ya da bu kullanıcıya görünmüyorsa (onay bekliyor / kaldırıldı) "bulunamadı" der. */
    private Post findVisiblePost(Long postId, Long userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("Tweet bulunamadı!"));
        if (!visibleTo(post, userId) && !isAdmin(userId)) {
            throw new PostNotFoundException("Tweet bulunamadı!");
        }
        return post;
    }

    public static class PostNotFoundException extends RuntimeException {
        public PostNotFoundException(String m) { super(m); }
    }

    /** PENDING/HIDDEN tweet'ler yalnızca sahibine görünür. */
    private boolean visibleTo(Post post, Long viewerId) {
        return post.isPubliclyVisible() || (viewerId != null && viewerId.equals(post.getUserId()));
    }

    private boolean isAdmin(Long userId) {
        return userId != null && userRepository.findById(userId).map(User::isAdmin).orElse(false);
    }

    @Override
    public PostResponseDTO getPostById(Long id, Long userId) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tweet bulunamadı!"));
        if (!visibleTo(post, userId) && !isAdmin(userId)) {
            throw new RuntimeException("Tweet bulunamadı!");
        }
        return convertToResponseDTO(post, userId);
    }

    @Override
    public List<PostResponseDTO> getAllPosts() {
        Long viewer = Viewer.id();
        // /posts eskiden de yanıtları içeriyordu (Hakem yanıtı dahil); davranış korunuyor
        return timeline(postRepository.findAllByOrderByCreatedAtDesc(), retweetRepository.findAll(), viewer);
    }

    @Override
    public List<PostResponseDTO> getFollowingFeed(Long userId) {
        List<Long> followedUserIds = followRepository.findByFollowerId(userId).stream()
                .map(Follow::getFollowingId)
                .collect(Collectors.toList());
        if (followedUserIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Post> posts = postRepository.findFeedPosts(followedUserIds);
        return timeline(posts, retweetRepository.findTop100ByUserIdInOrderByCreatedAtDesc(followedUserIds), userId);
    }

    /**
     * Tweet'leri ve retweet'leri tek zaman akışında birleştirir. Aynı tweet bir kez görünür:
     * en son olayıyla (ör. 2 saat önce atılmış ama 5 dk önce retweetlenmiş tweet, retweet olarak üstte).
     */
    private List<PostResponseDTO> timeline(List<Post> posts, List<Retweet> retweets, Long viewer) {
        record Item(Post post, Retweet rt, LocalDateTime at) {}
        java.util.Map<Long, Item> latest = new java.util.LinkedHashMap<>();
        for (Post p : posts) {
            if (!p.isPubliclyVisible() && !(viewer != null && viewer.equals(p.getUserId()))) continue;
            latest.merge(p.getId(), new Item(p, null, p.getCreatedAt()), (a, b) -> a.at().isAfter(b.at()) ? a : b);
        }
        for (Retweet r : retweets) {
            Post p = postRepository.findById(r.getPostId()).orElse(null);
            if (p == null || !p.isPubliclyVisible()) continue;
            latest.merge(p.getId(), new Item(p, r, r.getCreatedAt()), (a, b) -> a.at().isAfter(b.at()) ? a : b);
        }
        return latest.values().stream()
                .sorted((a, b) -> b.at().compareTo(a.at()))
                .map(it -> {
                    PostResponseDTO dto = convertToResponseDTO(it.post(), viewer);
                    if (it.rt() != null) {
                        dto.setRetweetedAt(it.rt().getCreatedAt());
                        userRepository.findById(it.rt().getUserId()).ifPresent(u -> dto.setRetweetedBy(smallUser(u)));
                    }
                    return dto;
                })
                .toList();
    }

    private UserDTO smallUser(User u) {
        UserDTO d = new UserDTO(u.getId(), u.getUsername(), u.getDisplayName(), u.getProfileImageUrl(), u.isVerified());
        d.setBot(hakemBot.isBot(u.getId()));
        return d;
    }

    private User requireUser(String username) {
        return userRepository.findByUsername(username)
                .filter(User::isEnabled)
                .orElseThrow(() -> new PostNotFoundException("Kullanıcı bulunamadı: " + username));
    }

    /** Profil "Tweetler" sekmesi: kullanıcının kendi tweet'leri (yanıtlar hariç) + retweet'leri. */
    @Override
    public List<PostResponseDTO> getProfileTimeline(String username) {
        User user = requireUser(username);
        return timeline(postRepository.findByUserIdAndParentIdIsNullOrderByCreatedAtDesc(user.getId()),
                retweetRepository.findByUserIdOrderByCreatedAtDesc(user.getId()), Viewer.id());
    }

    /** Profil "Yanıtlar" sekmesi: o kullanıcının (giriş yapanın değil) yanıtları. */
    @Override
    public List<PostResponseDTO> getUserRepliesByUsername(String username) {
        return getUserReplies(requireUser(username).getId());
    }

    /** Profil "Beğeniler" sekmesi: o kullanıcının beğendikleri. */
    @Override
    public List<PostResponseDTO> getLikedPostsByUsername(String username) {
        return getLikedPosts(requireUser(username).getId());
    }

    /** Bir tweet'i alıntılayan tweet'ler. */
    @Override
    public List<PostResponseDTO> getQuotes(Long postId, Long viewer) {
        findVisiblePost(postId, viewer);
        return postRepository.findByQuotedPostIdOrderByCreatedAtDesc(postId).stream()
                .filter(p -> visibleTo(p, viewer))
                .map(p -> convertToResponseDTO(p, viewer))
                .toList();
    }

    @Override
    public List<PostResponseDTO> getPostsByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));

        List<Post> posts = postRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        return posts.stream()
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public void deletePost(Long postId, Long userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Tweet bulunamadı!"));

        if (!post.getUserId().equals(userId)) {
            throw new RuntimeException("Bu tweet'i silme yetkiniz yok!");
        }

        List<Media> mediaList = mediaService.getMediaByPostId(postId);
        for (Media media : mediaList) {
            mediaService.deleteMedia(media.getId());
        }

        // Hakem'in bu tweete yazdığı uyarı da gider; yanıt silinirse üst tweetin yanıt sayısı düşer
        hakemBot.findReply(postId).ifPresent(postRepository::delete);
        retweetRepository.deleteAll(retweetRepository.findByPostId(postId));
        likeRepository.deleteAll(likeRepository.findByPostId(postId));
        if (post.getParentId() != null) {
            postRepository.findById(post.getParentId()).ifPresent(parent -> {
                parent.setReplyCount(Math.max(0, (parent.getReplyCount() == null ? 0 : parent.getReplyCount()) - 1));
                postRepository.save(parent);
            });
        }
        postRepository.delete(post);
    }
    @Override
    public PostResponseDTO toggleLike(Long postId, Long userId) {
        Post post = findVisiblePost(postId, userId);

        Optional<Like> existingLike = likeRepository.findByUserIdAndPostId(userId, postId);

        if (existingLike.isPresent()) {
            likeRepository.delete(existingLike.get());
        } else {
            Like like = new Like();
            like.setUserId(userId);
            like.setPostId(postId);
            like.setCreatedAt(LocalDateTime.now());
            likeRepository.save(like);

        }

        post.setLikeCount((int) likeRepository.countByPostId(postId));
        postRepository.save(post);
        return convertToResponseDTO(post, userId);
    }

    @Override
    public List<PostResponseDTO> getLikedPosts(Long userId) {
        List<Like> likes = likeRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return likes.stream()
                .map(like -> postRepository.findById(like.getPostId()).orElse(null))
                .filter(post -> post != null && post.isPubliclyVisible())
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public PostResponseDTO toggleRetweet(Long postId, Long userId) {
        Post post = findVisiblePost(postId, userId);

        Optional<Retweet> existingRetweet = retweetRepository.findByUserIdAndPostId(userId, postId);

        if (existingRetweet.isPresent()) {
            retweetRepository.delete(existingRetweet.get());
        } else {
            Retweet retweet = new Retweet();
            retweet.setUserId(userId);
            retweet.setPostId(postId);
            retweet.setCreatedAt(LocalDateTime.now());
            retweetRepository.save(retweet);

        }

        post.setRetweetCount((int) retweetRepository.countByPostId(postId));
        postRepository.save(post);
        return convertToResponseDTO(post, userId);
    }

    @Override
    public List<PostResponseDTO> getRetweetedPosts(Long userId) {
        List<Retweet> retweets = retweetRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return retweets.stream()
                .map(retweet -> postRepository.findById(retweet.getPostId()).orElse(null))
                .filter(post -> post != null && post.isPubliclyVisible())
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public PostResponseDTO replyToPost(Long userId, Long parentPostId, String content, List<Long> mediaIds, boolean confirmOffensive) {
        Post parentPost = findVisiblePost(parentPostId, userId);

        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("Yorum içeriği boş olamaz!");
        }

        if (content.length() > 280) {
            throw new RuntimeException("Yorum 280 karakterden uzun olamaz!");
        }

        assertNotRestricted(userId);
        mediaService.attachToPost(mediaIds, userId, null);
        ModerationPolicy.Decision decision = moderate(content, confirmOffensive);

        Post reply = new Post();
        applyDecision(reply, decision);
        reply.setUserId(userId);
        reply.setContent(content);
        reply.setParentId(parentPostId);
        reply.setLikeCount(0);
        reply.setRetweetCount(0);
        reply.setReplyCount(0);
        reply.setCreatedAt(LocalDateTime.now());

        Post savedReply = postRepository.save(reply);

        mediaService.attachToPost(mediaIds, userId, savedReply.getId());

        parentPost.setReplyCount(parentPost.getReplyCount() + 1);
        postRepository.save(parentPost);

        hakemBot.replyIfNeeded(savedReply);
        return convertToResponseDTO(savedReply, userId);
    }

    @Override
    public List<PostResponseDTO> getReplies(Long postId, Long userId) {
        findVisiblePost(postId, userId);   // gizli tweet'in yanıtları da gizli
        List<Post> replies = postRepository.findByParentIdOrderByCreatedAtAsc(postId);

        // Hakaretli yanıtlar listede kalır ama "gizlenen yanıt" olarak katlanır (sahibi hariç)
        return replies.stream()
                .filter(reply -> visibleTo(reply, userId))
                .map(reply -> {
                    PostResponseDTO dto = convertToResponseDTO(reply, userId);
                    boolean ownReply = userId != null && userId.equals(reply.getUserId());
                    boolean confident = reply.getModerationScore() != null
                            && reply.getModerationScore() >= moderationPolicy.getMinConfidence();
                    dto.setCollapsed(!ownReply && confident && ModerationLabels.isTck(reply.getModerationLabel()));
                    return dto;
                })
                .toList();
    }

    @Override
    public List<PostResponseDTO> getUserReplies(Long userId) {
        List<Post> replies = postRepository.findByUserIdAndParentIdIsNotNullOrderByCreatedAtDesc(userId);

        // Gizli (onay bekleyen) bir tweet'e yazılmış yanıt, o tweet'in varlığını sızdırmasın
        return replies.stream()
                .filter(Post::isPubliclyVisible)
                .filter(r -> r.getParentId() == null || postRepository.findById(r.getParentId())
                        .map(Post::isPubliclyVisible).orElse(false))
                .map(this::convertToResponseDTO)
                .toList();
    }


    public List<PostResponseDTO> getFeed(Long userId) {
        List<Follow> following = followRepository.findByFollowerId(userId);

        if (following.isEmpty()) {
            return List.of();
        }

        List<Long> followingIds = following.stream()
                .map(Follow::getFollowingId)
                .toList();

        List<Post> posts = postRepository.findFeedPosts(followingIds);

        return posts.stream()
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public List<PostResponseDTO> getUserMediaPosts(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));

        List<Post> posts = postRepository.findPostsWithMediaByUserId(user.getId());

        return posts.stream()
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public List<PostResponseDTO> getUserPhotoPosts(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));

        List<Post> posts = postRepository.findPostsByUserIdAndMediaType(user.getId(), "IMAGE");

        return posts.stream()
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .toList();
    }
    public List<PostResponseDTO> getRandomPosts(int limit, Long userId){
        limit = Math.max(1, Math.min(limit, 200));
        List<Post> posts = postRepository.findRandomPosts(limit);
        if (userId == null) {
            return timeline(posts, List.of(), null);
        }
        // Akış: en yeni tweet'ler + takip ettiklerimin ve benim retweet'lerim
        List<Long> ids = new ArrayList<>(followRepository.findByFollowerId(userId).stream().map(Follow::getFollowingId).toList());
        ids.add(userId);
        return timeline(posts, retweetRepository.findTop100ByUserIdInOrderByCreatedAtDesc(ids), userId);
    }


    @Override
    public List<PostResponseDTO> getUserVideoPosts(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + username));

        List<Post> videoPosts = postRepository.findPostsByUserIdAndMediaType(user.getId(), "VIDEO");
        List<Post> gifPosts = postRepository.findPostsByUserIdAndMediaType(user.getId(), "GIF");

        List<Post> allVideoPosts = new ArrayList<>(videoPosts);
        allVideoPosts.addAll(gifPosts);

        allVideoPosts.sort((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt()));

        return allVideoPosts.stream()
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Override
    public PostResponseDTO convertToResponseDTO(Post post) {
        return convertToResponseDTO(post, Viewer.id());
    }

    public PostResponseDTO convertToResponseDTO(Post post, Long currentUserId) {
        return convert(post, currentUserId, true);
    }

    private PostResponseDTO convert(Post post, Long currentUserId, boolean withQuote) {
        PostResponseDTO dto = new PostResponseDTO();

        dto.setId(post.getId());
        dto.setContent(post.getContent());
        dto.setLikeCount(post.getLikeCount());
        dto.setRetweetCount(post.getRetweetCount());
        dto.setReplyCount(post.getReplyCount());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setModerationLabel(post.getModerationLabel());
        dto.setModerationScore(post.getModerationScore());
        dto.setModerationStatus((post.getModerationStatus() == null ? ModerationStatus.APPROVED : post.getModerationStatus()).name());
        dto.setSensitive(ModerationLabels.isSensitive(post.getModerationLabel()));

        User user = userRepository.findById(post.getUserId())
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));


        UserDTO userDTO = new UserDTO(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getProfileImageUrl(),
                user.isVerified()
        );
        userDTO.setBot(hakemBot.isBot(user.getId()));
        dto.setUser(userDTO);

        // TCK etiketli tweet'in altında Hakem'ın uyarısı gösterilir
        if (ModerationLabels.isTck(post.getModerationLabel()) && !hakemBot.isBot(post.getUserId())) {
            hakemBot.findReply(post.getId())
                    .ifPresent(r -> dto.setBotReply(convert(r, currentUserId, false)));
        }

        // Alıntı tweet: alıntılanan tweet tek seviye gömülür (alıntının alıntısı yalnızca bağlantı olur)
        if (post.getQuotedPostId() != null) {
            Post quoted = postRepository.findById(post.getQuotedPostId()).orElse(null);
            if (withQuote && quoted != null && visibleTo(quoted, currentUserId)) {
                dto.setQuotedPost(convert(quoted, currentUserId, false));
            } else if (quoted == null || !visibleTo(quoted, currentUserId)) {
                dto.setQuoteUnavailable(true);
            }
        }
        if (withQuote) {
            dto.setQuoteCount(postRepository.countByQuotedPostId(post.getId()));
        }

        List<Media> mediaList = mediaService.getMediaByPostId(post.getId());
        List<MediaDTO> mediaDTOList = mediaList.stream()
                .map(this::convertToMediaDTO)
                .toList();
        dto.setMedia(mediaDTOList);

        if (currentUserId != null) {
            dto.setLiked(likeRepository.findByUserIdAndPostId(currentUserId, post.getId()).isPresent());
            dto.setRetweeted(retweetRepository.findByUserIdAndPostId(currentUserId, post.getId()).isPresent());
            dto.setBookmarked(bookmarkRepository.findByUserIdAndPostId(currentUserId, post.getId()).isPresent());
        }

        return dto;
    }

    private MediaDTO convertToMediaDTO(Media media) {
        MediaDTO dto = new MediaDTO();
        dto.setId(media.getId());
        dto.setUrl(media.getUrl());
        dto.setType(media.getType());
        dto.setSize(media.getSize());
        return dto;
    }

    @Override
    public PostResponseDTO toggleBookmark(Long postId, Long userId) {
        Post post = findVisiblePost(postId, userId);

        Optional<Bookmark> existing = bookmarkRepository.findByUserIdAndPostId(userId, postId);

        if (existing.isPresent()) {
            bookmarkRepository.delete(existing.get());
        } else {
            Bookmark bookmark = new Bookmark();
            bookmark.setUserId(userId);
            bookmark.setPostId(postId);
            bookmark.setCreatedAt(LocalDateTime.now());
            bookmarkRepository.save(bookmark);
        }

        return convertToResponseDTO(post, userId);
    }

    @Override
    public List<PostResponseDTO> getBookmarkedPosts(Long userId) {
        List<Bookmark> bookmarks = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return bookmarks.stream()
                .map(bookmark -> postRepository.findById(bookmark.getPostId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(Post::isPubliclyVisible)
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }
}