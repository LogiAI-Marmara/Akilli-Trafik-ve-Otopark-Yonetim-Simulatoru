package trafik.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

/** Rapor dönemi: bugün saat saat, bu hafta ve bu ay gün gün. Her dilim (saat ya da gün) grafikte bir çubuktur. */
public enum Donem {
    GUNLUK("Günlük"), HAFTALIK("Haftalık"), AYLIK("Aylık");

    private static final int GUNDEKI_SAAT = 24;
    private static final String[] GUN_ADLARI = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};

    private final String ad;

    Donem(String ad) {
        this.ad = ad;
    }

    /** an, simdi'nin içinde olduğu günde (haftada, ayda) mı? */
    public boolean icindeMi(LocalDateTime an, LocalDateTime simdi) {
        return switch (this) {
            case GUNLUK -> an.toLocalDate().equals(simdi.toLocalDate());
            case HAFTALIK -> haftaninBasi(an).equals(haftaninBasi(simdi));
            case AYLIK -> an.getYear() == simdi.getYear() && an.getMonth() == simdi.getMonth();
        };
    }

    private static LocalDate haftaninBasi(LocalDateTime an) {
        return an.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** an'ın dönem içindeki dilimi (0'dan başlar): günde saat, haftada ve ayda gün. */
    public int dilim(LocalDateTime an) {
        return switch (this) {
            case GUNLUK -> an.getHour();
            case HAFTALIK -> an.getDayOfWeek().getValue() - 1;
            case AYLIK -> an.getDayOfMonth() - 1;
        };
    }

    public int dilimSayisi(LocalDateTime simdi) {
        return switch (this) {
            case GUNLUK -> GUNDEKI_SAAT;
            case HAFTALIK -> GUN_ADLARI.length;
            case AYLIK -> simdi.toLocalDate().lengthOfMonth();
        };
    }

    /** Dilimin grafikteki adı. */
    public String dilimAdi(int dilim) {
        return switch (this) {
            case GUNLUK -> String.valueOf(dilim);
            case HAFTALIK -> GUN_ADLARI[dilim];
            case AYLIK -> String.valueOf(dilim + 1);
        };
    }

    public String getAd() { return ad; }
}
