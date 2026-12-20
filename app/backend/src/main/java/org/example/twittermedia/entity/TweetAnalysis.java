package org.example.twittermedia.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Kullanıcının "Tweet analiz" sayfasında yaptığı tek bir analiz (kullanıcıya özel geçmiş). */
@Entity
@Table(name = "tweet_analyses")
public class TweetAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    // x.com / twitter.com linkinden geldiyse link ve yazar
    @Column(length = 500)
    private String sourceUrl;

    @Column(length = 200)
    private String authorName;

    @Column(nullable = false, length = 4000)
    private String text;

    @Column(nullable = false, length = 32)
    private String label;

    @Column(nullable = false)
    private Double score;

    // {"yok":0.01,...} — 5 sınıfın olasılıkları
    @Column(length = 1000)
    private String probsJson;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getProbsJson() { return probsJson; }
    public void setProbsJson(String probsJson) { this.probsJson = probsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
