package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Takvim: 1 saniye 1 dakikadır; yoğun saatte daha çok, gece daha az araç girer. */
class TakvimTest {

    @Test
    void birSaniye_birDakikadir() {
        assertEquals("06:30", Takvim.saatYazisi(0));
        assertEquals("07:15", Takvim.saatYazisi(45));
        assertEquals("06:30", Takvim.saatYazisi(24 * Takvim.BIR_SAAT), "24 saat sonra aynı saat");
        assertEquals("22 Aralık Salı", Takvim.tarihYazisi(24 * Takvim.BIR_SAAT));
    }

    @Test
    void sabahVeAksamYogun_geceSakin() {
        assertEquals(1, Takvim.yogunlukCarpani(0), "06:30 gündüz");
        assertEquals(Takvim.YOGUN_CARPAN, Takvim.yogunlukCarpani(30), "07:00 yoğun saat başlar");
        assertEquals(1, Takvim.yogunlukCarpani(150), "09:00 yoğun saat biter");
        assertEquals(Takvim.YOGUN_CARPAN, Takvim.yogunlukCarpani(11 * Takvim.BIR_SAAT), "17:30");
        assertEquals(Takvim.GECE_CARPANI, Takvim.yogunlukCarpani(17 * Takvim.BIR_SAAT), "23:30");
    }

    @Test
    void yogunSaatte_sehreDahaCokAracGirer() {
        assertTrue(ikiSaatteGiren(0.5) > 1.4 * ikiSaatteGiren(4), "07:00-09:00 ile 10:30-12:30");
    }

    /** Saat baslangic'tan sonraki iki takvim saatinde giren araç. */
    private static int ikiSaatteGiren(double baslangicSaati) {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 3);
        sim.setSure(baslangicSaati * Takvim.BIR_SAAT);
        for (int i = 0; i < 2 * Takvim.BIR_SAAT * 30; i++) {
            sim.adim(1.0 / 30);
        }
        return sim.getIstatistik().getGiren();
    }

    /** Günün verilen saatine (6.5 = 06:30) denk gelen simülasyon süresi. */
    private static double saat(double gununSaati) {
        return ((gununSaati - 6.5 + 24) % 24) * Takvim.BIR_SAAT;
    }

    @Test
    void karanlik_aksamYavasIner_sabahYavasKalkar() {
        assertEquals(0, Takvim.karanlik(saat(12)), 1e-9);
        assertEquals(0, Takvim.karanlik(saat(18)), 1e-9);
        assertEquals(0.5, Takvim.karanlik(saat(19)), 1e-9);
        assertEquals(1, Takvim.karanlik(saat(20)), 1e-9);
        assertEquals(1, Takvim.karanlik(saat(2)), 1e-9);
        assertEquals(0.5, Takvim.karanlik(saat(5.75)), 1e-9);
        assertEquals(0, Takvim.karanlik(saat(6.5)), 1e-9);
    }
}
