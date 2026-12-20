package org.example.twittermedia.repository;

import org.example.twittermedia.entity.Post;
import org.example.twittermedia.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Post> findByUserIdAndParentIdIsNullOrderByCreatedAtDesc(Long userId);

    long countByQuotedPostId(Long quotedPostId);

    List<Post> findByQuotedPostIdOrderByCreatedAtDesc(Long quotedPostId);

    // Bildirimler: bana gelen yanıtlar ve alıntılar
    @Query("SELECT r FROM Post r, Post p WHERE r.parentId = p.id AND p.userId = :me AND r.userId <> :me ORDER BY r.createdAt DESC")
    List<Post> findRepliesToUser(@Param("me") Long me);

    @Query("SELECT q FROM Post q, Post p WHERE q.quotedPostId = p.id AND p.userId = :me AND q.userId <> :me ORDER BY q.createdAt DESC")
    List<Post> findQuotesOfUser(@Param("me") Long me);

    @Query("SELECT p FROM Post p WHERE LOWER(p.content) LIKE LOWER(CONCAT('%@', :username, '%')) AND p.userId <> :me ORDER BY p.createdAt DESC")
    List<Post> findMentionCandidates(@Param("username") String username, @Param("me") Long me);
    List<Post> findAllByOrderByCreatedAtDesc();

    List<Post> findByParentIdOrderByCreatedAtAsc(Long parentId);

    Optional<Post> findFirstByParentIdAndUserIdOrderByCreatedAtAsc(Long parentId, Long userId);

    // Hesabın bu paylaşımdan önce TCK sınıfına (güvenle) giren paylaşım sayısı
    @Query("SELECT COUNT(p) FROM Post p WHERE p.userId = :userId AND p.id < :beforeId " +
           "AND p.moderationLabel IN :labels AND p.moderationScore >= :minScore")
    long countFlaggedBefore(@Param("userId") Long userId, @Param("beforeId") Long beforeId,
                            @Param("labels") List<String> labels, @Param("minScore") double minScore);

    List<Post> findByUserIdAndParentIdIsNotNullOrderByCreatedAtDesc(Long userId);

    @Query("SELECT p FROM Post p WHERE p.userId IN :userIds ORDER BY p.createdAt DESC")
    List<Post> findFeedPosts(@Param("userIds") List<Long> userIds);

    // kullanıcının medya içeren postları
    @Query("SELECT DISTINCT p FROM Post p JOIN Media m ON p.id = m.postId WHERE p.userId = :userId ORDER BY p.createdAt DESC")
    List<Post> findPostsWithMediaByUserId(@Param("userId") Long userId);

    // kullanıcının belirli media tipli postları
    @Query("SELECT DISTINCT p FROM Post p JOIN Media m ON p.id = m.postId WHERE p.userId = :userId AND m.type = :mediaType ORDER BY p.createdAt DESC")
    List<Post> findPostsByUserIdAndMediaType(@Param("userId") Long userId, @Param("mediaType") String mediaType);

    // içinde geçen kelinmeye göre
    @Query("SELECT p FROM Post p WHERE LOWER(p.content) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\' ORDER BY p.createdAt DESC")
    List<Post> searchPosts(@Param("query") String query);


    // Akış: en yeni üst düzey tweet'ler (eskiden rastgele sıralıydı; yeni atılan tweet görünmüyordu)
    @Query(value = "SELECT TOP (:limit) * FROM posts WHERE parent_id IS NULL ORDER BY created_at DESC, id DESC", nativeQuery = true)
    List<Post> findRandomPosts(@Param("limit") int limit);



    // Moderasyon kuyruğu: incelenecek, onay bekleyen veya açık şikayeti olan tweet'ler
    @Query("SELECT p FROM Post p WHERE p.needsReview = true " +
           "OR p.moderationStatus = org.example.twittermedia.enums.ModerationStatus.PENDING " +
           "OR p.id IN (SELECT r.postId FROM Report r WHERE r.status = 'OPEN') " +
           "ORDER BY p.createdAt DESC")
    List<Post> findModerationQueue();

    // Henüz sınıflandırılmamış tweet'ler (servis kapalıyken atılanlar, eski kayıtlar)
    List<Post> findTop64ByModerationLabelIsNullOrderByIdAsc();

    long countByModerationLabel(String moderationLabel);

    long countByModerationLabelIsNull();

    long countByModerationStatus(org.example.twittermedia.enums.ModerationStatus status);
}
