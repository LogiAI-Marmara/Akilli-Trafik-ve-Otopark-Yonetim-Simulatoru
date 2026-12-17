package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Harita.rotaBul: en kısa rota, kapalı yoldan geçmez, U dönüşü yapmaz, yol yoksa null. */
class RotaTest {
    private static final Arac OTOMOBIL = new Otomobil(0, "#fff", 60);
    private Harita harita;

    @BeforeEach
    void kur() {
        harita = Harita.ornekSehir(new SabitSureliKontrol());
    }

    private Dugum dugum(String ad) {
        for (Kavsak k : harita.getKavsaklar()) {
            if (k.getAd().equals(ad)) return k;
        }
        for (SehirGirisi g : harita.getGirisler()) {
            if (g.getAd().equals(ad)) return g;
        }
        throw new IllegalArgumentException(ad);
    }

    private SehirGirisi kapi(String ad) {
        return (SehirGirisi) dugum(ad);
    }

    @Test
    void batidanDoguya_duzSatirBoyuncaGider() {
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 2"), OTOMOBIL);
        assertEquals("[K5->K6, K6->K7, K7->K8, K8->Doğu 2]", rota.toString());
    }

    @Test
    void kapaliYoldanGecmez_amaHedefeUlasir() {
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        double eskiUzunluk = harita.rotaUzunlugu(harita.rotaBul(bas, kapi("Doğu 2"), OTOMOBIL));
        Yol kapali = harita.yolBul("K6-K7");
        kapali.setKapali(true);

        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 2"), OTOMOBIL);
        assertNotNull(rota);
        for (Serit s : rota) {
            assertNotSame(kapali, s.getYol());
        }
        assertSame(dugum("Doğu 2"), rota.get(rota.size() - 1).getBitis());
        assertTrue(harita.rotaUzunlugu(rota) > eskiUzunluk);
    }

    @Test
    void uDonusuYapmaz() {
        Serit bas = harita.seritBul(dugum("K5"), dugum("K6"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Batı 2"), OTOMOBIL);
        assertNotEquals("K6->K5", rota.get(0).toString());
        assertEquals("K5->Batı 2", rota.get(rota.size() - 1).toString());
    }

    @Test
    void yolYoksa_null() {
        harita.yolBul("Güney 3-K11").setKapali(true);
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        assertNull(harita.rotaBul(bas, kapi("Güney 3"), OTOMOBIL));
    }

    @Test
    void otoparkRotasi_otoparkSeridiyleBiter() {
        Otopark merkez = harita.otoparkBul("Merkez");
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        List<Serit> rota = harita.rotaBul(bas, merkez, OTOMOBIL);
        assertSame(merkez.getSerit(), rota.get(rota.size() - 1));
    }

    @Test
    void akilliRota_kalabalikSeritten_kacar() {
        harita.setYogunlugaGoreRota(true);
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        Serit k6k7 = harita.seritBul(dugum("K6"), dugum("K7"));
        // K6->K7 (216) yerine en kısa sapma K6->K2->K3->K7 (196+216+196 = 608): 392 daha uzun.
        // 12 araç * 40 = 480 ceza > 392, bu yüzden akıllı rota sapmayı seçmeli.
        for (int i = 0; i < 12; i++) {
            new Otomobil(i, "#fff", 60).seriteGir(k6k7, 200 - i * 15);
        }
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 2"), OTOMOBIL);
        assertFalse(rota.contains(k6k7));
    }

    @Test
    void acilArac_kapaliYoldanGecer() {
        harita.yolBul("K6-K7").setKapali(true);
        Serit bas = harita.seritBul(dugum("Batı 2"), dugum("K5"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 2"), new Ambulans(1));
        assertEquals("[K5->K6, K6->K7, K7->K8, K8->Doğu 2]", rota.toString());
    }
}
