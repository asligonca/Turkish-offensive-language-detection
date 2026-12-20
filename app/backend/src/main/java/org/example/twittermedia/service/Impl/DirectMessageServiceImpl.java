package org.example.twittermedia.service.Impl;

import org.example.twittermedia.dto.ConversationDTO;
import org.example.twittermedia.dto.DirectMessageDTO;
import org.example.twittermedia.dto.UserDTO;
import org.example.twittermedia.entity.DirectMessage;
import org.example.twittermedia.entity.User;
import org.example.twittermedia.moderation.ModerationClient;
import org.example.twittermedia.moderation.ModerationLabels;
import org.example.twittermedia.moderation.ModerationPolicy;
import org.example.twittermedia.moderation.ModerationWarningException;
import org.example.twittermedia.repository.DirectMessageRepository;
import org.example.twittermedia.repository.FollowRepository;
import org.example.twittermedia.repository.UserRepository;
import org.example.twittermedia.service.DirectMessageService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DirectMessageServiceImpl implements DirectMessageService {

    private final DirectMessageRepository directMessageRepository;
    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final ModerationClient moderationClient;
    private final ModerationPolicy moderationPolicy;

    public DirectMessageServiceImpl(DirectMessageRepository directMessageRepository, UserRepository userRepository,
                                    FollowRepository followRepository, ModerationClient moderationClient,
                                    ModerationPolicy moderationPolicy) {
        this.directMessageRepository = directMessageRepository;
        this.userRepository = userRepository;
        this.followRepository = followRepository;
        this.moderationClient = moderationClient;
        this.moderationPolicy = moderationPolicy;
    }

    /** Alıcıya gelen ve henüz kabul edilmemiş istek mesajı mı. */
    private boolean hiddenRequestFor(DirectMessage message, Long viewerId) {
        return message.isRequestMessage() && message.getReceiverId().equals(viewerId);
    }

    @Override
    public DirectMessageDTO sendMessage(Long senderId, String receiverUsername, String content, boolean confirmOffensive) {
        User receiver = userRepository.findByUsername(receiverUsername)
                .orElseThrow(() -> new RuntimeException("Alıcı bulunamadı: " + receiverUsername));

        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("Mesaj içeriği boş olamaz!");
        }

        if (content.length() > 1000) {
            throw new RuntimeException("Mesaj 1000 karakterden uzun olamaz!");
        }

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        if (org.example.twittermedia.moderation.HakemBot.EMAIL.equals(receiver.getEmail())) {
            throw new RuntimeException("Hakem bir yapay zekâ hesabıdır, mesaj almaz.");
        }
        if (!receiver.isEnabled()) {
            throw new RuntimeException("Alıcı bulunamadı: " + receiverUsername);
        }
        if (receiver.getId().equals(senderId)) {
            throw new RuntimeException("Kendinize mesaj gönderemezsiniz.");
        }
        if (sender.isRestrictedNow()) {
            throw new RuntimeException("Hesabınız " + sender.getRestrictedUntil().withNano(0)
                    + " tarihine kadar mesaj gönderemez (topluluk kuralları ihlali).");
        }

        DirectMessage message = new DirectMessage();
        message.setSenderId(senderId);
        message.setReceiverId(receiver.getId());
        message.setContent(content);

        // Hakaretli mesaj: önce gönderen uyarılır (onaylarsa gider). Takip edilmeyen birinden geliyorsa
        // alıcının "mesaj istekleri" kutusuna düşer.
        moderationClient.classify(content).ifPresent(result -> {
            message.setModerationLabel(result.label());
            message.setModerationScore(result.score());
            boolean offensive = ModerationLabels.isTck(result.label())
                    && result.score() != null && result.score() >= moderationPolicy.getMinConfidence();
            if (offensive && !confirmOffensive) {
                throw ModerationWarningException.forMessage(result.label(), result.score());
            }
            boolean receiverFollowsSender =
                    followRepository.findByFollowerIdAndFollowingId(receiver.getId(), senderId).isPresent();
            message.setIsRequest(offensive && !receiverFollowsSender);
        });

        DirectMessage savedMessage = directMessageRepository.save(message);

        return convertToDTO(savedMessage);
    }

    @Override
    public List<DirectMessageDTO> getConversation(Long userId, String otherUsername) {
        User otherUser = userRepository.findByUsername(otherUsername)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + otherUsername));

        List<DirectMessage> messages = directMessageRepository.findConversation(userId, otherUser.getId());

        return messages.stream()
                .filter(m -> !hiddenRequestFor(m, userId))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ConversationDTO> getConversations(Long userId) {
        List<Long> partnerIds = directMessageRepository.findConversationPartners(userId);
        List<ConversationDTO> conversations = new ArrayList<>();

        for (Long partnerId : partnerIds) {
            User partner = userRepository.findById(partnerId).orElse(null);
            if (partner == null) continue;

            List<DirectMessage> messages = directMessageRepository.findLastMessageBetween(userId, partnerId).stream()
                    .filter(m -> !hiddenRequestFor(m, userId))
                    .toList();
            if (messages.isEmpty()) continue;

            DirectMessage lastMessage = messages.get(0);

            ConversationDTO conversation = new ConversationDTO();

            UserDTO partnerDTO = new UserDTO();
            partnerDTO.setId(partner.getId());
            partnerDTO.setUsername(partner.getUsername());
            partnerDTO.setDisplayName(partner.getDisplayName());
            partnerDTO.setProfileImageUrl(partner.getProfileImageUrl());
            partnerDTO.setVerified(partner.isVerified());

            conversation.setOtherUser(partnerDTO);
            conversation.setLastMessage(lastMessage.getContent());
            conversation.setLastMessageTime(lastMessage.getCreatedAt());

            Long unreadCount = directMessageRepository.countUnreadMessagesFromUser(userId, partnerId);
            conversation.setUnreadCount(unreadCount.intValue());

            conversations.add(conversation);
        }

        // Sort by last message time
        conversations.sort((a, b) -> b.getLastMessageTime().compareTo(a.getLastMessageTime()));

        return conversations;
    }

    @Override
    public void markAsRead(Long userId, String otherUsername) {
        User otherUser = userRepository.findByUsername(otherUsername)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + otherUsername));

        List<DirectMessage> messages = directMessageRepository.findConversation(userId, otherUser.getId());

        for (DirectMessage message : messages) {
            if (message.getReceiverId().equals(userId) && !message.getIsRead()) {
                message.setIsRead(true);
                directMessageRepository.save(message);
            }
        }
    }

    @Override
    public Long getUnreadCount(Long userId) {
        return directMessageRepository.countUnreadMessages(userId);
    }

    private DirectMessageDTO convertToDTO(DirectMessage message) {
        DirectMessageDTO dto = new DirectMessageDTO();
        dto.setId(message.getId());
        dto.setSenderId(message.getSenderId());
        dto.setReceiverId(message.getReceiverId());
        dto.setContent(message.getContent());
        dto.setRead(message.getIsRead());
        dto.setCreatedAt(message.getCreatedAt());
        dto.setModerationLabel(message.getModerationLabel());
        dto.setRequest(message.isRequestMessage());

        User sender = userRepository.findById(message.getSenderId()).orElse(null);
        if (sender != null) {
            UserDTO senderDTO = new UserDTO();
            senderDTO.setId(sender.getId());
            senderDTO.setUsername(sender.getUsername());
            senderDTO.setDisplayName(sender.getDisplayName());
            senderDTO.setProfileImageUrl(sender.getProfileImageUrl());
            senderDTO.setVerified(sender.isVerified());
            dto.setSender(senderDTO);
        }

        User receiver = userRepository.findById(message.getReceiverId()).orElse(null);
        if (receiver != null) {
            UserDTO receiverDTO = new UserDTO();
            receiverDTO.setId(receiver.getId());
            receiverDTO.setUsername(receiver.getUsername());
            receiverDTO.setDisplayName(receiver.getDisplayName());
            receiverDTO.setProfileImageUrl(receiver.getProfileImageUrl());
            receiverDTO.setVerified(receiver.isVerified());
            dto.setReceiver(receiverDTO);
        }

        return dto;
    }

    @Override
    public List<DirectMessageDTO> getMessageRequests(Long userId) {
        return directMessageRepository.findMessageRequests(userId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /** İsteği kabul et: o göndericiden gelen tüm istek mesajları normal sohbete taşınır. */
    @Override
    public void acceptMessageRequest(Long userId, Long messageId) {
        DirectMessage request = findOwnRequest(userId, messageId);
        List<DirectMessage> all = directMessageRepository.findRequestsFromSender(userId, request.getSenderId());
        all.forEach(m -> m.setIsRequest(false));
        directMessageRepository.saveAll(all);
    }

    /** İsteği sil: o göndericiden gelen tüm istek mesajları silinir. */
    @Override
    public void deleteMessageRequest(Long userId, Long messageId) {
        DirectMessage request = findOwnRequest(userId, messageId);
        directMessageRepository.deleteAll(directMessageRepository.findRequestsFromSender(userId, request.getSenderId()));
    }

    private DirectMessage findOwnRequest(Long userId, Long messageId) {
        DirectMessage message = directMessageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Mesaj bulunamadı!"));
        if (!message.getReceiverId().equals(userId) || !message.isRequestMessage()) {
            throw new RuntimeException("Bu mesaj isteği size ait değil!");
        }
        return message;
    }
}
