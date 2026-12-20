package org.example.twittermedia.dto;

/** Şikayet isteği. category: yok | hedefsiz_kufur | tck125_sovme | tck106_tehdit | tck216_asagilama | diger */
public class ReportRequestDTO {

    private String category;
    private String note;

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
