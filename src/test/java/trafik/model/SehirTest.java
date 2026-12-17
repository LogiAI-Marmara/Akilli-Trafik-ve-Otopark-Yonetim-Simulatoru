package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Şehir: her yere yol var, araçlar her kapıdan girer, her otopark kullanılır, trafik akar. */
class SehirTest {
    private static final double DT = 1.0 / 30;
    private Harita harita;

    @BeforeEach
    void kur() {
        harita = Harita.sehirKur(new AkilliKontrol());
    }

    @Test
    void kavsakKapiOtoparkVeGecitSayisi() {
        assertEquals(48, harita.getKavsaklar().size());
        assertEquals(28, harita.getGirisler().size());
        assertEquals(8, harita.getOtoparklar().size());
        assertEquals(8, harita.getYayaGecitleri().size());
    }

    @Test
    void otoparklarRampalariylaKendiSokaklarinaSigar() {
        for (Otopark o : harita.getOtoparklar()) {
            assertTrue(o.rampaVarMi());
            assertTrue(o.tamBaslangic() >= 0, o + " rampası kavşağa taşıyor");
            assertTrue(o.tamBaslangic() + o.tamUzunluk() <= o.getSerit().getUzunluk(), o + " rampası kavşağa taşıyor");
        }
    }

    @Test
    void herKapidan_herKapiyaVeOtoparkaRotaVar() {
        Arac a = new Otomobil(1, "#ffffff", 60);
        for (SehirGirisi giris : harita.getGirisler()) {
            Serit bas = giris.getCikanSeritler().get(0);
            for (SehirGirisi cikis : harita.getGirisler()) {
                if (cikis != giris) {
                    assertNotNull(harita.rotaBul(bas, cikis, a), giris + " -> " + cikis);
                }
            }
            for (Otopark o : harita.getOtoparklar()) {
                assertNotNull(harita.rotaBul(bas, o, a), giris + " -> " + o);
                assertNotNull(o.getBina(), o + " otoparkının binası var");
            }
        }
    }

    @Test
    void kazayaEnYakinUstenGidilir() {
        for (Bina b : harita.getBinalar()) {
            assertSame(b, harita.binaBul(b.getTur(), b.getOrta()));
        }
    }

    @Test
    void araclarHerKapidanGirer_herOtoparkKullanilir_trafikAkar() {
        Simulasyon sim = new Simulasyon(harita, 5);
        sim.setYogunluk(120);
        Set<Dugum> kullanilanKapilar = new HashSet<>();
        for (double t = 0; t < 300; t += DT) {
            sim.adim(DT);
            for (Arac a : sim.getAraclar()) {
                if (a.getDurum() == AracDurumu.YOLDA && a.getSerit().getBaslangic() instanceof SehirGirisi g) {
                    kullanilanKapilar.add(g);
                }
            }
        }
        assertEquals(harita.getGirisler().size(), kullanilanKapilar.size());
        for (Otopark o : harita.getOtoparklar()) {
            assertTrue(o.getGelir() > 0, o + " otoparkına giren olmadı");
        }
        assertTrue(sim.getIstatistik().getCikan() > 100, "çıkan: " + sim.getIstatistik().getCikan());
    }
}
