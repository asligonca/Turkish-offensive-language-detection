package org.example.twittermedia.repository;

import org.example.twittermedia.entity.ModerationCorrection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModerationCorrectionRepository extends JpaRepository<ModerationCorrection, Long> {

    List<ModerationCorrection> findAllByOrderByCreatedAtAsc();
}
