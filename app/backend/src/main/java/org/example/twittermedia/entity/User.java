package org.example.twittermedia.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;


    @Column(nullable = true)
    private String password;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Column(length = 100)
    private String displayName;


    @Column(length = 160)
    private String bio;
    private String profileImageUrl;
    private String bannerImageUrl;
    private String location;
    private String website;

    private int followersCount = 0;
    private int followingCount = 0;
    private int tweetsCount = 0;

@Column(name = "provider")
private String provider;

@Column(name = "provider_id")
private String providerId;

@Column(nullable = false,updatable = false)
private LocalDateTime createdAt;

@Column
private LocalDateTime lastLoginAt;

private boolean enabled=true;
private boolean verified=false;

@Column(name = "is_admin")
private boolean isAdmin = false;

    // Moderasyon: admin tarafından kaldırılan tweet sayısı ve geçici kısıtlama bitişi
    @Column
    private Integer strikeCount;

    @Column
    private LocalDateTime restrictedUntil;

    // Bildirimler sayfasının en son açıldığı an: okunmamış sayısı buna göre hesaplanır
    @Column(name = "notifications_seen_at")
    private LocalDateTime notificationsSeenAt;

    public LocalDateTime getNotificationsSeenAt() {
        return notificationsSeenAt;
    }

    public void setNotificationsSeenAt(LocalDateTime notificationsSeenAt) {
        this.notificationsSeenAt = notificationsSeenAt;
    }

    public int getStrikeCount() {
        return strikeCount == null ? 0 : strikeCount;
    }

    public void setStrikeCount(Integer strikeCount) {
        this.strikeCount = strikeCount;
    }

    public LocalDateTime getRestrictedUntil() {
        return restrictedUntil;
    }

    public void setRestrictedUntil(LocalDateTime restrictedUntil) {
        this.restrictedUntil = restrictedUntil;
    }

    public boolean isRestrictedNow() {
        return restrictedUntil != null && restrictedUntil.isAfter(LocalDateTime.now());
    }

    public User() {
        this.createdAt = LocalDateTime.now();
    }
    public User(String username, String email, String password, LocalDate birthDate) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.birthDate = birthDate;
        this.provider = "local";
        this.createdAt = LocalDateTime.now();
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public String getBannerImageUrl() {
        return bannerImageUrl;
    }

    public void setBannerImageUrl(String bannerImageUrl) {
        this.bannerImageUrl = bannerImageUrl;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public int getFollowersCount() {
        return followersCount;
    }

    public void setFollowersCount(int followersCount) {
        this.followersCount = followersCount;
    }

    public int getFollowingCount() {
        return followingCount;
    }

    public void setFollowingCount(int followingCount) {
        this.followingCount = followingCount;
    }

    public int getTweetsCount() {
        return tweetsCount;
    }

    public void setTweetsCount(int tweetsCount) {
        this.tweetsCount = tweetsCount;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getProviderId() {
        return providerId;
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isAdmin() {
        return isAdmin;
    }

    public void setAdmin(boolean admin) {
        isAdmin = admin;
    }
}
