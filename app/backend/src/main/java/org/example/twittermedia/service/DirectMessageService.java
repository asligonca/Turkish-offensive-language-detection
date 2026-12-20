package org.example.twittermedia.service;

import org.example.twittermedia.dto.ConversationDTO;
import org.example.twittermedia.dto.DirectMessageDTO;

import java.util.List;

public interface DirectMessageService {

    /** Hakaretli mesajda confirmOffensive=false ise ModerationWarningException fırlatır (gönderen uyarılır). */
    DirectMessageDTO sendMessage(Long senderId, String receiverUsername, String content, boolean confirmOffensive);

    /** Sunucu içi kullanım: uyarı sorulmaz. */
    default DirectMessageDTO sendMessage(Long senderId, String receiverUsername, String content) {
        return sendMessage(senderId, receiverUsername, content, true);
    }

    List<DirectMessageDTO> getConversation(Long userId, String otherUsername);

    List<ConversationDTO> getConversations(Long userId);

    void markAsRead(Long userId, String otherUsername);

    Long getUnreadCount(Long userId);

    // Mesaj istekleri (takip edilmeyen birinden gelen hakaretli mesajlar)
    List<DirectMessageDTO> getMessageRequests(Long userId);

    void acceptMessageRequest(Long userId, Long messageId);

    void deleteMessageRequest(Long userId, Long messageId);
}
