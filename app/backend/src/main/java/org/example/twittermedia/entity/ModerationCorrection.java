package org.example.twittermedia.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Adminin model etiketini düzelttiği kayıt. Yeniden eğitim için CSV olarak dışa aktarılır
 * (sütunlar eğitim verisiyle aynı: text, madde, etiket).
 */
@Entity
@Table(name = "moderation_corrections")
public class ModerationCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long postId;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(length = 32)
    private String modelLabel;

    @Column(nullable = false, length = 32)
    private String correctedLabel;

    @Column(nullable = false)
    private Long adminId;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() {
        return id;
    }

    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getModelLabel() {
        return modelLabel;
    }

    public void setModelLabel(String modelLabel) {
        this.modelLabel = modelLabel;
    }

    public String getCorrectedLabel() {
        return correctedLabel;
    }

    public void setCorrectedLabel(String correctedLabel) {
        this.correctedLabel = correctedLabel;
    }

    public Long getAdminId() {
        return adminId;
    }

    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
