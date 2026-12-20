package org.example.twittermedia.enums;

import java.util.Arrays;
import java.util.List;

public enum MediaType {
    IMAGE(Arrays.asList(".jpg", ".jpeg", ".png", ".webp")),
    VIDEO(Arrays.asList(".mp4", ".mov", ".avi")),
    GIF(Arrays.asList(".gif")),
    UNKNOWN(Arrays.asList());

    private final List<String> extensions;

    MediaType(List<String> extensions) {
        this.extensions = extensions;
    }

    public List<String> getExtensions() {
        return extensions;
    }
}