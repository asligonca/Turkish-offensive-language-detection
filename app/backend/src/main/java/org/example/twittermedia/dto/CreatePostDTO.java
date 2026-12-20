package org.example.twittermedia.dto;

import java.util.List;

public class CreatePostDTO {

    private String content;
    private List<Long> mediaIds;
    // Kullanıcı "hakaret içerebilir" uyarısını onayladı mı
    private boolean confirmOffensive;
    // Alıntılanan tweet (isteğe bağlı)
    private Long quotedPostId;

    public Long getQuotedPostId() {
        return quotedPostId;
    }

    public void setQuotedPostId(Long quotedPostId) {
        this.quotedPostId = quotedPostId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<Long> getMediaIds() {
        return mediaIds;
    }

    public void setMediaIds(List<Long> mediaIds) {
        this.mediaIds = mediaIds;
    }

    public boolean isConfirmOffensive() {
        return confirmOffensive;
    }

    public void setConfirmOffensive(boolean confirmOffensive) {
        this.confirmOffensive = confirmOffensive;
    }
}
