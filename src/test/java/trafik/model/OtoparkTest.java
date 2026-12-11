package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Otopark kuralları: kapasite aşılamaz, rezervasyon yer tutar, ücret doluluğa göre artar. */
class OtoparkTest {
    private Serit serit;

    @BeforeEach
    void kur() {
        Yol yol = new Yol(new SehirGirisi("A", new Nokta(0, 100)), new SehirGirisi("B", new Nokta(400, 100)));
        serit = yol.getGidis();
    }

    private Otomobil arac(int id) {
        return new Otomobil(id, "#ffffff", 60);
    }

    @Test
    void kapasiteDolunca_parkEtHataFirlatir() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 2, 10);
        o.parkEt(arac(1));
        o.parkEt(arac(2));
        assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(3)));
        assertEquals(2, o.doluYerSayisi());
        assertEquals(1.0, o.doluluk());
    }

    @Test
    void kapaliOtoparka_parkEdilemez() {
        Otopark o = new Otopark("Test", serit, 200, 4, 10);
        o.setKapali(true);
        OtoparkDoluHatasi hata = assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(1)));
        assertTrue(hata.getMessage().contains("kapalı"));
        assertEquals(0, o.doluYerSayisi());
    }

    @Test
    void rezervasyon_yerTutar_veSahibiAyniYerePark_eder() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 2, 10);
        Otomobil a = arac(1);
        Otomobil b = arac(2);
        assertTrue(o.rezerveEt(a));
        int ayrilanYer = o.yerIndeksi(a);
        assertEquals(1, o.bosYerSayisi());
        assertTrue(o.rezerveEt(b));
        assertFalse(o.rezerveEt(arac(3)), "yer kalmadıysa rezervasyon yapılamaz");
        assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(4)), "rezerve yerlere başkası park edemez");

        o.parkEt(a);
        assertEquals(ayrilanYer, o.yerIndeksi(a));
    }

    @Test
    void rezervasyonIptal_yeriBosaltir() {
        Otopark o = new Otopark("Test", serit, 200, 2, 10);
        Otomobil a = arac(1);
        o.rezerveEt(a);
        o.rezervasyonIptal(a);
        assertEquals(2, o.bosYerSayisi());
    }

    @Test
    void ucret_dolulukArttikcaArtar() throws OtoparkDoluHatasi {
        // taban 20, kapasite 4: ücret = 20 * (1 + doluluk) -> 20, 25, 30
        Otopark o = new Otopark("Test", serit, 200, 4, 20);
        assertEquals(20, o.guncelUcret());
        assertEquals(20, o.parkEt(arac(1)));
        assertEquals(25, o.parkEt(arac(2)));
        assertEquals(30, o.parkEt(arac(3)));
        assertEquals(75, o.getGelir());
    }

    @Test
    void cikanAracinYeriBosalir() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 1, 10);
        Otomobil a = arac(1);
        o.parkEt(a);
        o.cik(a);
        assertEquals(0, o.doluYerSayisi());
        o.parkEt(arac(2));
    }
}
