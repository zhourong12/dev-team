package com.screencontract.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "family_contracts")
public class FamilyContract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "family_id", unique = true)
    private Family family;

    @Column(nullable = false)
    private int dailyLimitMinutes = 60;

    @Column(nullable = false)
    private int stickerThemeId = 1;

    public Long getId() {
        return id;
    }

    public Family getFamily() {
        return family;
    }

    public void setFamily(Family family) {
        this.family = family;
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
}
