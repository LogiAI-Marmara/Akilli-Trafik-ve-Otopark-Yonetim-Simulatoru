package trafik.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Simülasyon süresini takvime çevirir: 1 simülasyon saniyesi takvimde 1 dakikadır (bir gün 24 dakika sürer).
 * Araçların hareketi simülasyon saniyesiyle, yoğun saatler ve raporlar takvimle ölçülür.
 */
public class Takvim {
    /** Simülasyonun başladığı an: pazartesi sabahı, yoğun saatten biraz önce. */
    public static final LocalDateTime BASLANGIC = LocalDateTime.of(2026, 12, 21, 6, 30);
    /** Bir simülasyon saniyesinin takvimdeki karşılığı (takvim saniyesi). */
    public static final double HIZLANMA = 60;
    /** Takvimde bir saatin simülasyon saniyesi olarak süresi. */
    public static final double BIR_SAAT = 3600 / HIZLANMA;

    /** İşe gidiş ve işten dönüş saatleri (başlangıç dahil, bitiş hariç). */
    public static final int SABAH_BASI = 7;
    public static final int SABAH_SONU = 9;
    public static final int AKSAM_BASI = 17;
    public static final int AKSAM_SONU = 19;
    /** Gece saatleri: GECE_BASI'ndan ertesi sabah GECE_SONU'na kadar. */
    public static final int GECE_BASI = 23;
    public static final int GECE_SONU = 6;
    /** Araç üretim hızı bu saatlerde bu katsayıyla çarpılır. */
    public static final double YOGUN_CARPAN = 1.6;
    public static final double GECE_CARPANI = 0.4;

    /** Hava bu saatler arasında yavaşça aydınlanır ve kararır (ondalık saat: 6.5 = 06:30). */
    public static final double AYDINLANMA_BASI = 5;
    public static final double AYDINLANMA_SONU = 6.5;
    public static final double KARARMA_BASI = 18;
    public static final double KARARMA_SONU = 20;

    private static final Locale TURKCE = Locale.forLanguageTag("tr");
    private static final DateTimeFormatter SAAT_BICIMI = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter KISA_BICIM = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter.ofPattern("d MMMM EEEE", TURKCE);

    /** Simülasyon başladıktan sure saniye sonraki takvim anı. */
    public static LocalDateTime an(double sure) {
        return BASLANGIC.plusSeconds((long) (sure * HIZLANMA));
    }

    public static String saatYazisi(double sure) {
        return an(sure).format(SAAT_BICIMI);
    }

    /** Ör. "21.12 07:15": günü de gösteren kısa yazı. */
    public static String kisaYazi(double sure) {
        return an(sure).format(KISA_BICIM);
    }

    /** Ör. "21 Aralık Pazartesi". */
    public static String tarihYazisi(double sure) {
        return an(sure).format(TARIH_BICIMI);
    }

    /** Hava ne kadar karanlık: gündüz 0, gece 1, sabah ve akşam arada. */
    public static double karanlik(double sure) {
        double saat = an(sure).toLocalTime().toSecondOfDay() / 3600.0;
        if (saat < AYDINLANMA_BASI || saat >= KARARMA_SONU) {
            return 1;
        }
        if (saat < AYDINLANMA_SONU) {
            return (AYDINLANMA_SONU - saat) / (AYDINLANMA_SONU - AYDINLANMA_BASI);
        }
        if (saat < KARARMA_BASI) {
            return 0;
        }
        return (saat - KARARMA_BASI) / (KARARMA_SONU - KARARMA_BASI);
    }

    /** Günün saatine göre trafiğin kaç katına çıkacağı. */
    public static double yogunlukCarpani(double sure) {
        int saat = an(sure).getHour();
        if (saat >= SABAH_BASI && saat < SABAH_SONU || saat >= AKSAM_BASI && saat < AKSAM_SONU) {
            return YOGUN_CARPAN;
        }
        if (saat >= GECE_BASI || saat < GECE_SONU) {
            return GECE_CARPANI;
        }
        return 1;
    }
}
