package org.example.twittermedia.repository;

import org.example.twittermedia.entity.TweetAnalysis;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TweetAnalysisRepository extends JpaRepository<TweetAnalysis, Long> {

    List<TweetAnalysis> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
