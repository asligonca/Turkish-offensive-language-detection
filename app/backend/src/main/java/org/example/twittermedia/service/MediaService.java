package org.example.twittermedia.service;

import org.example.twittermedia.entity.Media;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface MediaService {

    Media saveMedia(MultipartFile file, Long postId);

    /** İçeriği (ilk baytları) doğrulayarak kaydeder. imagesOnly: profil/kapak fotoğrafı için video kabul edilmez. */
    Media saveUpload(MultipartFile file, Long ownerId, Long postId, boolean imagesOnly);

    /** Tweet/yanıt için: medya bu kullanıcıya ait ve henüz kullanılmamış olmalı; sonra tweete bağlanır. */
    void attachToPost(List<Long> mediaIds, Long ownerId, Long postId);

    List<Media> getMediaByPostId(Long postId);

    void deleteMedia(Long mediaId);

    boolean isValidMediaType(String fileName);
}