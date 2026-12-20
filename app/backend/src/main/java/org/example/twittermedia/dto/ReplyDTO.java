package org.example.twittermedia.dto;

import java.util.List;

public class ReplyDTO {

    private Long parentPostId;
    private String content;
    private List<Long> mediaIds;
    // Kullanıcı "hakaret içerebilir" uyarısını onayladı mı
    private boolean confirmOffensive;

    public Long getParentPostId() {
        return parentPostId;
    }

    public void setParentPostId(Long parentPostId) {
        this.parentPostId = parentPostId;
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
