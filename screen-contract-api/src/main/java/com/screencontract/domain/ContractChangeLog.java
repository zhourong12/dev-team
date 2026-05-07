package com.screencontract.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "contract_change_logs")
public class ContractChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "family_id")
    private Family family;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by_member_id")
    private Member changedBy;

    @Column(nullable = false)
    private int dailyLimitMinutes;

    @Column(nullable = false)
    private int stickerThemeId;

    @Column(nullable = false, length = 128)
    private String reason;

    @Column(nullable = false)
    private Instant changedAt = Instant.now();

    public Long getId() {
        return id;
    }

    public Family getFamily() {
        return family;
    }

    public void setFamily(Family family) {
        this.family = family;
    }

    public Member getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(Member changedBy) {
        this.changedBy = changedBy;
    }

    public int getDailyLimitMinutes() {
        return dailyLimitMinutes;
    }

    public void setDailyLimitMinutes(int dailyLimitMinutes) {
        this.dailyLimitMinutes = dailyLimitMinutes;
    }

    public int getStickerThemeId() {
        return stickerThemeId;
    }

    public void setStickerThemeId(int stickerThemeId) {
        this.stickerThemeId = stickerThemeId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
