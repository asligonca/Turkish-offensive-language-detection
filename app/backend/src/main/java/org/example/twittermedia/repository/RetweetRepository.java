package org.example.twittermedia.repository;

import org.example.twittermedia.entity.Retweet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RetweetRepository extends JpaRepository<Retweet, Long> {

    Optional<Retweet> findByUserIdAndPostId(Long userId, Long postId);

    List<Retweet> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Retweet> findByPostId(Long postId);

    List<Retweet> findTop100ByUserIdInOrderByCreatedAtDesc(java.util.Collection<Long> userIds);

    @org.springframework.data.jpa.repository.Query("SELECT r FROM Retweet r, Post p WHERE r.postId = p.id AND p.userId = :me AND r.userId <> :me ORDER BY r.createdAt DESC")
    List<Retweet> findRetweetsOfUser(@org.springframework.data.repository.query.Param("me") Long me);

    long countByPostId(Long postId);
}