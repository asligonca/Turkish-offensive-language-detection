package org.example.twittermedia.dto;

public class MediaDTO {

    private Long id;
    private String fileName;
    private String type;        // IMAGE, VIDEO, GIF
    private String url;
    private long size;


    public MediaDTO() {}

    public MediaDTO(Long id, String fileName, String type, String url, long size) {
        this.id = id;
        this.fileName = fileName;
        this.type = type;
        this.url = url;
        this.size = size;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }
}