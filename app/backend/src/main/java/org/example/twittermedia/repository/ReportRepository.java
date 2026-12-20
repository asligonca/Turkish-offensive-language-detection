package org.example.twittermedia.repository;

import org.example.twittermedia.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByPostIdAndStatus(Long postId, String status);

    long countByPostIdAndStatus(Long postId, String status);

    long countByStatus(String status);

    boolean existsByPostIdAndReporterIdAndStatus(Long postId, Long reporterId, String status);
}
