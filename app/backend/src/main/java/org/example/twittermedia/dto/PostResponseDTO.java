package org.example.twittermedia.dto;

import java.time.LocalDateTime;
import java.util.List;

public class PostResponseDTO {

    private Long id;
    private String content;
    private Integer likeCount;
    private Integer retweetCount;
    private Integer replyCount;
    private LocalDateTime createdAt;
    private LocalDateTime retweetedAt;
    private boolean liked;
    private boolean retweeted;
    private boolean bookmarked;
    private UserDTO retweetedBy;
    private PostResponseDTO quotedPost;      // alıntılanan tweet (tek seviye)
    private boolean quoteUnavailable;        // alıntılanan tweet silinmiş / gizli
    private long quoteCount;

    public PostResponseDTO getQuotedPost() {
        return quotedPost;
    }

    public void setQuotedPost(PostResponseDTO quotedPost) {
        this.quotedPost = quotedPost;
    }

    public boolean isQuoteUnavailable() {
        return quoteUnavailable;
    }

    public void setQuoteUnavailable(boolean quoteUnavailable) {
        this.quoteUnavailable = quoteUnavailable;
    }

    public long getQuoteCount() {
        return quoteCount;
    }

    public void setQuoteCount(long quoteCount) {
        this.quoteCount = quoteCount;
    }

    private UserDTO user;
    private List<MediaDTO> media;

    // Moderasyon
    private String moderationLabel;     // yok | hedefsiz_kufur | tck125_sovme | tck106_tehdit | tck216_asagilama | null
    private Double moderationScore;
    private String moderationStatus;    // APPROVED | PENDING | HIDDEN
    private boolean sensitive;          // akışta bulanık göster
    private boolean collapsed;          // yanıt listesinde "gizlenen yanıt" olarak katla
    private PostResponseDTO botReply;   // Hakem'ın TCK uyarısı (varsa)

    public PostResponseDTO getBotReply() {
        return botReply;
    }

    public void setBotReply(PostResponseDTO botReply) {
        this.botReply = botReply;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public Integer getRetweetCount() {
        return retweetCount;
    }

    public void setRetweetCount(Integer retweetCount) {
        this.retweetCount = retweetCount;
    }

    public Integer getReplyCount() {
        return replyCount;
    }

    public void setReplyCount(Integer replyCount) {
        this.replyCount = replyCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getRetweetedAt() {
        return retweetedAt;
    }

    public void setRetweetedAt(LocalDateTime retweetedAt) {
        this.retweetedAt = retweetedAt;
    }

    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
    }

    public boolean isRetweeted() {
        return retweeted;
    }

    public void setRetweeted(boolean retweeted) {
        this.retweeted = retweeted;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public void setBookmarked(boolean bookmarked) {
        this.bookmarked = bookmarked;
    }

    public UserDTO getRetweetedBy() {
        return retweetedBy;
    }

    public void setRetweetedBy(UserDTO retweetedBy) {
        this.retweetedBy = retweetedBy;
    }

    public UserDTO getUser() {
        return user;
    }

    public void setUser(UserDTO user) {
        this.user = user;
    }

    public List<MediaDTO> getMedia() {
        return media;
    }

    public void setMedia(List<MediaDTO> media) {
        this.media = media;
    }

    public String getModerationLabel() {
        return moderationLabel;
    }

    public void setModerationLabel(String moderationLabel) {
        this.moderationLabel = moderationLabel;
    }

    public Double getModerationScore() {
        return moderationScore;
    }

    public void setModerationScore(Double moderationScore) {
        this.moderationScore = moderationScore;
    }

    public String getModerationStatus() {
        return moderationStatus;
    }

    public void setModerationStatus(String moderationStatus) {
        this.moderationStatus = moderationStatus;
    }

    public boolean isSensitive() {
        return sensitive;
    }

    public void setSensitive(boolean sensitive) {
        this.sensitive = sensitive;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
    }
}
