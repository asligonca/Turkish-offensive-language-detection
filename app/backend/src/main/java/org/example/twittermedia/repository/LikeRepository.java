package org.example.twittermedia.repository;

import org.example.twittermedia.entity.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {

    Optional<Like> findByUserIdAndPostId(Long userId, Long postId);

    List<Like> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Like> findByPostId(Long postId);

    long countByPostId(Long postId);

    @org.springframework.data.jpa.repository.Query("SELECT l FROM org.example.twittermedia.entity.Like l, Post p WHERE l.postId = p.id AND p.userId = :me AND l.userId <> :me ORDER BY l.createdAt DESC")
    List<Like> findLikesOfUser(@org.springframework.data.repository.query.Param("me") Long me);
}