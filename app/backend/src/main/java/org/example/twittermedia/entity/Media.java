package org.example.twittermedia.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "media")
public class Media {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String url;

    private long size;

    @Column(name = "post_id")
    private Long postId;  // Basit foreign key

    // Yükleyen kullanıcı: başkasının yüklediği dosya tweete eklenemesin (eski kayıtlarda boş)
    @Column(name = "owner_id")
    private Long ownerId;

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public Media() {}

    public Media(String fileName, String type, String url, long size) {
        this.fileName = fileName;
        this.type = type;
        this.url = url;
        this.size = size;
    }

    // Getter/Setter'lar
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
}