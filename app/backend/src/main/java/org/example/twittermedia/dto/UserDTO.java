package org.example.twittermedia.dto;

public class UserDTO {

    private Long id;
    private String username;
    private String displayName;
    private String profileImageUrl;
    private Boolean verified;
    private String bio;
    private Boolean isAdmin;
    private Boolean bot;          // Hakem gibi platform hesabı

    public Boolean getBot() {
        return bot;
    }

    public void setBot(Boolean bot) {
        this.bot = bot;
    }


    public UserDTO() {}

    public UserDTO(Long id, String username, String displayName, String profileImageUrl, Boolean verified) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.profileImageUrl = profileImageUrl;
        this.verified = verified;
    }

    public UserDTO(Long id, String username, String displayName, String profileImageUrl, Boolean verified, String bio) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.profileImageUrl = profileImageUrl;
        this.verified = verified;
        this.bio = bio;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public Boolean getVerified() {
        return verified;
    }

    public void setVerified(Boolean verified) {
        this.verified = verified;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Boolean getIsAdmin() {
        return isAdmin;
    }

    public void setIsAdmin(Boolean isAdmin) {
        this.isAdmin = isAdmin;
    }
}