package org.example.twittermedia.dto;

public class SendMessageDTO {

    private String receiverUsername;
    private String content;
    private boolean confirmOffensive;

    public boolean isConfirmOffensive() {
        return confirmOffensive;
    }

    public void setConfirmOffensive(boolean confirmOffensive) {
        this.confirmOffensive = confirmOffensive;
    }

    public String getReceiverUsername() {
        return receiverUsername;
    }

    public void setReceiverUsername(String receiverUsername) {
        this.receiverUsername = receiverUsername;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
