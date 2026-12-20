package org.example.twittermedia.enums;

/** Tweet'in yayın durumu. Eski kayıtlarda null = APPROVED. */
public enum ModerationStatus {
    APPROVED,   // herkese görünür
    PENDING,    // admin onayı bekliyor; yalnızca sahibi ve admin görür
    HIDDEN      // admin kaldırdı; yalnızca sahibi ve admin görür
}
