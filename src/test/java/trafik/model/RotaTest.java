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
        harita = Harita.sehirKur(new SabitSureliKontrol());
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
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 3"), OTOMOBIL);
        assertEquals("[K17->K18, K18->K19, K19->K20, K20->K21, K21->K22, K22->K23, K23->K24, K24->Doğu 3]", rota.toString());
    }

    @Test
    void kapaliYoldanGecmez_amaHedefeUlasir() {
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        double eskiUzunluk = harita.rotaUzunlugu(harita.rotaBul(bas, kapi("Doğu 3"), OTOMOBIL));
        Yol kapali = harita.yolBul("K20-K21");
        kapali.setKapali(true);

        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 3"), OTOMOBIL);
        assertNotNull(rota);
        for (Serit s : rota) {
            assertNotSame(kapali, s.getYol());
        }
        assertSame(dugum("Doğu 3"), rota.get(rota.size() - 1).getBitis());
        assertTrue(harita.rotaUzunlugu(rota) > eskiUzunluk);
    }

    @Test
    void uDonusuYapmaz() {
        Serit bas = harita.seritBul(dugum("K17"), dugum("K18"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Batı 3"), OTOMOBIL);
        assertNotEquals("K18->K17", rota.get(0).toString());
        assertEquals("K17->Batı 3", rota.get(rota.size() - 1).toString());
    }

    @Test
    void yolYoksa_null() {
        harita.yolBul("Güney 3-K43").setKapali(true);
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        assertNull(harita.rotaBul(bas, kapi("Güney 3"), OTOMOBIL));
    }

    @Test
    void otoparkRotasi_otoparkSeridiyleBiter() {
        Otopark merkez = harita.otoparkBul("Merkez");
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        List<Serit> rota = harita.rotaBul(bas, merkez, OTOMOBIL);
        assertSame(merkez.getSerit(), rota.get(rota.size() - 1));
    }

    @Test
    void akilliRota_kalabalikSeritten_kacar() {
        harita.setYogunlugaGoreRota(true);
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        Serit k20k21 = harita.seritBul(dugum("K20"), dugum("K21"));
        // K20->K21 (216) yerine en kısa sapma K20->K12->K13->K21 (196+216+196 = 608): 392 daha uzun.
        // 12 araç * 40 = 480 ceza > 392, bu yüzden akıllı rota sapmayı seçmeli.
        for (int i = 0; i < 12; i++) {
            new Otomobil(i, "#fff", 60).seriteGir(k20k21, 200 - i * 15);
        }
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 3"), OTOMOBIL);
        assertFalse(rota.contains(k20k21));
    }

    @Test
    void acilArac_kapaliYoldanGecer() {
        harita.yolBul("K20-K21").setKapali(true);
        Serit bas = harita.seritBul(dugum("Batı 3"), dugum("K17"));
        List<Serit> rota = harita.rotaBul(bas, kapi("Doğu 3"), new Ambulans(1));
        assertEquals("[K17->K18, K18->K19, K19->K20, K20->K21, K21->K22, K22->K23, K23->K24, K24->Doğu 3]", rota.toString());
    }
}
