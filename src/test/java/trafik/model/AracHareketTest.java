package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Arac.ilerle kuralı: hedef hız = min(maxHız, kök(2 * fren * boşluk)); ivme 60; boşluktan fazla ilerlenmez. */
class AracHareketTest {

    @Test
    void serbestYoldaHizlanir_amaMaxHiziAsmaz() {
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.ilerle(0.1, Double.MAX_VALUE);
        assertEquals(6, a.getHiz(), 1e-9, "ilk adımda hız ivme * dt kadar artar");
        for (int i = 0; i < 30; i++) {
            a.ilerle(0.1, Double.MAX_VALUE);
        }
        assertEquals(60, a.getHiz(), 1e-9);
    }

    @Test
    void boslukYoksa_hareketEtmez() {
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.ilerle(0.5, 0);
        assertEquals(0, a.getKonum());
        assertEquals(0, a.getHiz());
        assertEquals(0.5, a.getBeklemeSuresi(), 1e-9, "duran araç bekliyor sayılır");
    }

    @Test
    void boslugunOtesineGecmez_veOradaDurur() {
        Otomobil a = new Otomobil(1, "#fff", 60);
        for (int i = 0; i < 50; i++) {
            a.ilerle(0.1, Double.MAX_VALUE);
        }
        double baslangic = a.getKonum();
        double hedef = baslangic + 30;   // 30 birim ileride engel
        for (int i = 0; i < 200; i++) {
            a.ilerle(1.0 / 60, hedef - a.getKonum());
            assertTrue(a.getKonum() <= hedef + 1e-9);
        }
        assertEquals(hedef, a.getKonum(), 1e-6);
        assertEquals(0, a.getHiz(), 1e-6);
    }

    @Test
    void durmaMesafesi_hizKaresiBoluIkiKatiFren() {
        Otomobil a = new Otomobil(1, "#fff", 60);
        for (int i = 0; i < 20; i++) {
            a.ilerle(0.1, Double.MAX_VALUE);
        }
        assertEquals(60.0 * 60 / (2 * 120), a.durmaMesafesi(), 1e-9);
    }

    @Test
    void kardaYavasGider_amaDurmasiDahaUzunSurer() {
        // hız 60 * 0,7 = 42; fren 120 * 0,35 = 42; durma mesafesi 42 * 42 / (2 * 42) = 21 (kuru yolda 15)
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.setHava(HavaDurumu.KARLI);
        for (int i = 0; i < 20; i++) {
            a.ilerle(0.1, Double.MAX_VALUE);
        }
        assertEquals(42, a.getHiz(), 1e-9);
        assertEquals(21, a.durmaMesafesi(), 1e-9);
    }
}
