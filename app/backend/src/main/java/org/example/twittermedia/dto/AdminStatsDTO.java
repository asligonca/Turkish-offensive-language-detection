package org.example.twittermedia.dto;

public class AdminStatsDTO {
    private long totalUsers;
    private long totalPosts;
    private long totalLikes;
    private long totalRetweets;
    private long activeUsersToday;
    private long activeUsersThisWeek;

    public AdminStatsDTO() {
    }

    public AdminStatsDTO(long totalUsers, long totalPosts, long totalLikes, long totalRetweets, long activeUsersToday, long activeUsersThisWeek) {
        this.totalUsers = totalUsers;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalRetweets = totalRetweets;
        this.activeUsersToday = activeUsersToday;
        this.activeUsersThisWeek = activeUsersThisWeek;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTotalPosts() {
        return totalPosts;
    }

    public void setTotalPosts(long totalPosts) {
        this.totalPosts = totalPosts;
    }

    public long getTotalLikes() {
        return totalLikes;
    }

    public void setTotalLikes(long totalLikes) {
        this.totalLikes = totalLikes;
    }

    public long getTotalRetweets() {
        return totalRetweets;
    }

    public void setTotalRetweets(long totalRetweets) {
        this.totalRetweets = totalRetweets;
    }

    public long getActiveUsersToday() {
        return activeUsersToday;
    }

    public void setActiveUsersToday(long activeUsersToday) {
        this.activeUsersToday = activeUsersToday;
    }

    public long getActiveUsersThisWeek() {
        return activeUsersThisWeek;
    }

    public void setActiveUsersThisWeek(long activeUsersThisWeek) {
        this.activeUsersThisWeek = activeUsersThisWeek;
    }
}
