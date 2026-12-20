package org.example.twittermedia.entity;

import jakarta.persistence.*;
import org.example.twittermedia.enums.ModerationStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 280)
    private String content;

    @Column(nullable = false)
    private Integer likeCount = 0;

    @Column(nullable = false)
    private Integer retweetCount = 0;

    @Column(nullable = false)
    private Integer replyCount = 0;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private Long parentId;

    // Alıntı tweet: hangi tweet'i alıntılıyor (null = normal tweet)
    @Column(name = "quoted_post_id")
    private Long quotedPostId;

    public Long getQuotedPostId() {
        return quotedPostId;
    }

    public void setQuotedPostId(Long quotedPostId) {
        this.quotedPostId = quotedPostId;
    }

    // Moderasyon modelinin tahmini (servis kapalıysa null)
    @Column(length = 32)
    private String moderationLabel;

    @Column
    private Double moderationScore;

    // null = APPROVED (moderasyondan önceki kayıtlar)
    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private ModerationStatus moderationStatus;

    // admin inceleme kuyruğunda mı (null = hayır)
    @Column
    private Boolean needsReview;

    /** Herkese görünür mü (PENDING ve HIDDEN yalnızca sahibine ve admine görünür). */
    public boolean isPubliclyVisible() {
        return moderationStatus == null || moderationStatus == ModerationStatus.APPROVED;
    }

    public ModerationStatus getModerationStatus() {
        return moderationStatus;
    }

    public void setModerationStatus(ModerationStatus moderationStatus) {
        this.moderationStatus = moderationStatus;
    }

    public Boolean getNeedsReview() {
        return needsReview;
    }

    public void setNeedsReview(Boolean needsReview) {
        this.needsReview = needsReview;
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

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }


    public Post() {
        this.createdAt = LocalDateTime.now();
    }

    // Getter & Setter
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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
}