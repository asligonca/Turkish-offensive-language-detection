package org.example.twittermedia.repository;

import org.example.twittermedia.entity.DirectMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

    @Query("SELECT dm FROM DirectMessage dm WHERE " +
           "(dm.senderId = :userId1 AND dm.receiverId = :userId2) OR " +
           "(dm.senderId = :userId2 AND dm.receiverId = :userId1) " +
           "ORDER BY dm.createdAt ASC")
    List<DirectMessage> findConversation(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    @Query("SELECT DISTINCT CASE " +
           "WHEN dm.senderId = :userId THEN dm.receiverId " +
           "ELSE dm.senderId END " +
           "FROM DirectMessage dm " +
           "WHERE dm.senderId = :userId OR dm.receiverId = :userId")
    List<Long> findConversationPartners(@Param("userId") Long userId);

    @Query("SELECT COUNT(dm) FROM DirectMessage dm WHERE dm.receiverId = :userId AND dm.isRead = false " +
           "AND (dm.isRequest IS NULL OR dm.isRequest = false)")
    Long countUnreadMessages(@Param("userId") Long userId);

    @Query("SELECT COUNT(dm) FROM DirectMessage dm WHERE dm.receiverId = :receiverId AND dm.senderId = :senderId AND dm.isRead = false " +
           "AND (dm.isRequest IS NULL OR dm.isRequest = false)")
    Long countUnreadMessagesFromUser(@Param("receiverId") Long receiverId, @Param("senderId") Long senderId);

    @Query("SELECT dm FROM DirectMessage dm WHERE " +
           "(dm.senderId = :userId1 AND dm.receiverId = :userId2) OR " +
           "(dm.senderId = :userId2 AND dm.receiverId = :userId1) " +
           "ORDER BY dm.createdAt DESC")
    List<DirectMessage> findLastMessageBetween(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    // Mesaj istekleri: takip edilmeyen birinden gelen hakaretli mesajlar
    @Query("SELECT dm FROM DirectMessage dm WHERE dm.receiverId = :userId AND dm.isRequest = true ORDER BY dm.createdAt DESC")
    List<DirectMessage> findMessageRequests(@Param("userId") Long userId);

    @Query("SELECT dm FROM DirectMessage dm WHERE dm.receiverId = :receiverId AND dm.senderId = :senderId AND dm.isRequest = true")
    List<DirectMessage> findRequestsFromSender(@Param("receiverId") Long receiverId, @Param("senderId") Long senderId);
}
