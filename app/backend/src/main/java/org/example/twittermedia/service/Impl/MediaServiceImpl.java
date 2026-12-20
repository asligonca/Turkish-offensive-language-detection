package org.example.twittermedia.service.Impl;

import org.example.twittermedia.config.FileStorageProperties;
import org.example.twittermedia.entity.Media;
import org.example.twittermedia.enums.MediaType;
import org.example.twittermedia.repository.MediaRepository;
import org.example.twittermedia.service.MediaService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class MediaServiceImpl implements MediaService {

    private final Path fileStorageLocation;
    private final MediaRepository mediaRepository;

    public MediaServiceImpl(FileStorageProperties fileStorageProperties,
                            MediaRepository mediaRepository) {
        this.mediaRepository = mediaRepository;
        this.fileStorageLocation = Paths.get(fileStorageProperties.getUploadDir())
                .toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (IOException e) {
            throw new RuntimeException("Upload klasörü oluşturulamadı!", e);
        }
    }

    /** Medya tweete bağlanmamışsa post_id boş ya da 0'dır; profil/kapak fotoğrafları -1 ile işaretlenir. */
    public static final long PROFILE_MEDIA = -1L;
    private static final long MAX_IMAGE = 5L * 1024 * 1024;
    private static final long MAX_VIDEO = 50L * 1024 * 1024;
    public static final int MAX_PER_POST = 4;

    @Override
    public Media saveMedia(MultipartFile file, Long postId) {
        return saveUpload(file, null, postId, false);
    }

    @Override
    public Media saveUpload(MultipartFile file, Long ownerId, Long postId, boolean imagesOnly) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Dosya boş.");
        }
        String originalFileName = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFileName == null ? "" : originalFileName).toLowerCase();
        MediaType byExtension = getMediaType(fileExtension);
        if (byExtension == MediaType.UNKNOWN) {
            throw new IllegalArgumentException("Desteklenmeyen dosya türü. JPG, PNG, WEBP, GIF ya da MP4/MOV yükleyin.");
        }

        // Uzantıya güvenilmez: dosyanın ilk baytları gerçek türü söyler (ör. .png adlı SVG/HTML reddedilir)
        MediaType byContent;
        try (var in = file.getInputStream()) {
            byContent = sniff(in.readNBytes(16));
        } catch (IOException e) {
            throw new IllegalArgumentException("Dosya okunamadı.");
        }
        if (byContent == null || byContent != byExtension) {
            throw new IllegalArgumentException("Dosyanın içeriği uzantısıyla uyuşmuyor ya da desteklenmiyor.");
        }
        if (imagesOnly && byContent == MediaType.VIDEO) {
            throw new IllegalArgumentException("Profil ve kapak fotoğrafı için resim yükleyin.");
        }
        long max = byContent == MediaType.VIDEO ? MAX_VIDEO : MAX_IMAGE;
        if (file.getSize() > max) {
            throw new IllegalArgumentException("Dosya çok büyük (en fazla " + (max / 1024 / 1024) + " MB).");
        }

        String newFileName = UUID.randomUUID() + fileExtension;
        try {
            Path targetLocation = this.fileStorageLocation.resolve(newFileName).normalize();
            if (!targetLocation.startsWith(this.fileStorageLocation)) {
                throw new IllegalArgumentException("Geçersiz dosya adı.");
            }
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            Media media = new Media();
            media.setFileName(newFileName);
            media.setType(byContent.name());
            media.setUrl("/uploads/" + newFileName);
            media.setSize(file.getSize());
            media.setPostId(postId);
            media.setOwnerId(ownerId);
            return mediaRepository.save(media);
        } catch (IOException ex) {
            throw new RuntimeException("Dosya kaydedilemedi.", ex);
        }
    }

    /** Sihirli baytlara göre tür: PNG, JPEG, GIF, WEBP, MP4/MOV (ftyp), AVI. */
    static MediaType sniff(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xff) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return MediaType.IMAGE;
        if (b.length >= 3 && (b[0] & 0xff) == 0xFF && (b[1] & 0xff) == 0xD8 && (b[2] & 0xff) == 0xFF) return MediaType.IMAGE;
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') return MediaType.GIF;
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') {
            String kind = new String(b, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (kind.equals("WEBP")) return MediaType.IMAGE;
            if (kind.equals("AVI ")) return MediaType.VIDEO;
        }
        if (b.length >= 8 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') return MediaType.VIDEO;
        return null;
    }

    @Override
    public void attachToPost(List<Long> mediaIds, Long ownerId, Long postId) {
        if (mediaIds == null || mediaIds.isEmpty()) return;
        if (mediaIds.size() > MAX_PER_POST) {
            throw new IllegalArgumentException("Bir tweete en fazla " + MAX_PER_POST + " medya eklenebilir.");
        }
        List<Media> list = new java.util.ArrayList<>();
        for (Long id : new java.util.LinkedHashSet<>(mediaIds)) {
            Media m = id == null ? null : mediaRepository.findById(id).orElse(null);
            boolean free = m != null && (m.getPostId() == null || m.getPostId() == 0L);
            if (m == null || !free || m.getOwnerId() == null || !m.getOwnerId().equals(ownerId)) {
                throw new IllegalArgumentException("Medya bulunamadı ya da kullanılamaz.");
            }
            list.add(m);
        }
        if (postId == null) return;   // yalnızca doğrulama
        for (Media m : list) {
            m.setPostId(postId);
            mediaRepository.save(m);
        }
    }

    @Override
    public List<Media> getMediaByPostId(Long postId) {
        return mediaRepository.findByPostId(postId);
    }

    @Override
    public void deleteMedia(Long mediaId) {
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new RuntimeException("Media bulunamadı: " + mediaId));

        try {
            Path filePath = this.fileStorageLocation.resolve(media.getFileName()).normalize();
            Files.deleteIfExists(filePath);

            mediaRepository.delete(media);

        } catch (IOException ex) {
            throw new RuntimeException("Dosya silinemedi: " + media.getFileName(), ex);
        }
    }

    @Override
    public boolean isValidMediaType(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();

        for (MediaType mediaType : MediaType.values()) {
            if (mediaType.getExtensions().contains(extension)) {
                return true;
            }
        }

        return false;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }


    private MediaType getMediaType(String extension) {
        extension = extension.toLowerCase();

        for (MediaType type : MediaType.values()) {
            if (type.getExtensions().contains(extension)) {
                return type;
            }
        }

        return MediaType.UNKNOWN;
    }
}