package org.example.twittermedia.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Kullanıcı şikayeti. category: 5 model sınıfından biri veya "diger". */
@Entity
@Table(name = "reports")
public class Report {

    public static final String OPEN = "OPEN";
    public static final String RESOLVED = "RESOLVED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long postId;

    @Column(nullable = false)
    private Long reporterId;

    @Column(nullable = false, length = 32)
    private String category;

    // Şikayet anında modelin önerdiği sınıf
    @Column(length = 32)
    private String suggestedLabel;

    @Column(length = 500)
    private String note;

    @Column(nullable = false, length = 16)
    private String status = OPEN;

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

    public Long getReporterId() {
        return reporterId;
    }

    public void setReporterId(Long reporterId) {
        this.reporterId = reporterId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSuggestedLabel() {
        return suggestedLabel;
    }

    public void setSuggestedLabel(String suggestedLabel) {
        this.suggestedLabel = suggestedLabel;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
