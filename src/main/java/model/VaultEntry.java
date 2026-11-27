package model;

import java.sql.Timestamp;

public class VaultEntry {
    private final long entryId;
    private final long userId;
    private final String siteName;
    private final String siteUrl;
    private final String loginUsername;
    private final byte[] iv;
    private final byte[] ciphertext;
    private final String notes;
    private final Timestamp updatedAt;

    public VaultEntry(
            long entryId,
            long userId,
            String siteName,
            String siteUrl,
            String loginUsername,
            byte[] iv,
            byte[] ciphertext,
            String notes,
            Timestamp updatedAt) {
        this.entryId = entryId;
        this.userId = userId;
        this.siteName = siteName;
        this.siteUrl = siteUrl;
        this.loginUsername = loginUsername;
        this.iv = iv != null ? iv.clone() : new byte[0];
        this.ciphertext = ciphertext != null ? ciphertext.clone() : new byte[0];
        this.notes = notes;
        this.updatedAt = updatedAt;
    }

    public long getEntryId() { return entryId; }
    public long getUserId() { return userId; }
    public String getSiteName() { return siteName; }
    public String getSiteUrl() { return siteUrl; }
    public String getLoginUsername() { return loginUsername; }
    public byte[] getIv() { return iv.clone(); }
    public byte[] getCiphertext() { return ciphertext.clone(); }
    public String getNotes() { return notes; }
    public Timestamp getUpdatedAt() { return updatedAt; }
}