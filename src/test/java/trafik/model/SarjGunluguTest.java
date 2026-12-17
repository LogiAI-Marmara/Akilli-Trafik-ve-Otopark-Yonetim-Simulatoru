package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Şarj raporu: kayıtlar takvime göre bugüne, bu haftaya ve bu aya ayrılır. */
class SarjGunluguTest {
    private static final double GUN = 24 * Takvim.BIR_SAAT;

    @Test
    void gunHaftaVeAy_takvimeGoreAyrilir() {
        SarjGunlugu g = new SarjGunlugu();
        g.ekle(new SarjKaydi("A", "Merkez", 0, 10));               // 21 Aralık Pazartesi 06:30
        g.ekle(new SarjKaydi("B", "Merkez", 2 * GUN, 10));         // 23 Aralık Çarşamba
        g.ekle(new SarjKaydi("C", "Merkez", 8 * GUN, 10));         // 29 Aralık Salı: sonraki hafta
        g.ekle(new SarjKaydi("D", "Merkez", 12 * GUN, 10));        // 2 Ocak Cumartesi: sonraki ay, C ile aynı hafta

        double carsamba = 2 * GUN + Takvim.BIR_SAAT;
        assertEquals(1, g.donemdekiler(Donem.GUNLUK, carsamba).size());
        assertEquals(2, g.donemdekiler(Donem.HAFTALIK, carsamba).size());
        assertEquals(3, g.donemdekiler(Donem.AYLIK, carsamba).size());
        assertEquals(2, g.donemdekiler(Donem.HAFTALIK, 12 * GUN).size());
        assertEquals(1, g.donemdekiler(Donem.AYLIK, 12 * GUN).size());
    }

    @Test
    void grafikDilimleri_dogruYereToplanir() {
        SarjGunlugu g = new SarjGunlugu();
        g.ekle(new SarjKaydi("A", "Merkez", 0, 10));                 // saat 06
        g.ekle(new SarjKaydi("B", "Park", 20, 5));                   // saat 06
        double[] saatler = g.dilimToplamlari(Donem.GUNLUK, 30);
        assertEquals(24, saatler.length);
        assertEquals(15 * SarjKaydi.BIRIM_UCRET, saatler[6]);
        double[] gunler = g.dilimToplamlari(Donem.AYLIK, 30);
        assertEquals(31, gunler.length, "aralık 31 gün");
        assertEquals(15 * SarjKaydi.BIRIM_UCRET, gunler[20]);
    }
}
