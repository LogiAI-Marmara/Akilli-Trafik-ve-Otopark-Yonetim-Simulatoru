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
        Otopark o = new Otopark("Test", serit, 200, 2, 1, 0, 0, 10);
        o.parkEt(arac(1), 0);
        o.parkEt(arac(2), 0);
        assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(3), 0));
        assertEquals(2, o.doluYerSayisi());
        assertEquals(1.0, o.doluluk());
    }

    @Test
    void kapaliOtoparka_parkEdilemez() {
        Otopark o = new Otopark("Test", serit, 200, 4, 1, 0, 0, 10);
        o.setKapali(true);
        OtoparkDoluHatasi hata = assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(1), 0));
        assertTrue(hata.getMessage().contains("kapalı"));
        assertEquals(0, o.doluYerSayisi());
    }

    @Test
    void rezervasyon_yerTutar_veSahibiAyniYerePark_eder() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 2, 1, 0, 0, 10);
        Otomobil a = arac(1);
        Otomobil b = arac(2);
        assertTrue(o.rezerveEt(a));
        int ayrilanYer = o.yerIndeksi(a);
        assertEquals(1, o.bosYerSayisi());
        assertTrue(o.rezerveEt(b));
        assertFalse(o.rezerveEt(arac(3)), "yer kalmadıysa rezervasyon yapılamaz");
        assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(4), 0), "rezerve yerlere başkası park edemez");

        o.parkEt(a, 0);
        assertEquals(ayrilanYer, o.yerIndeksi(a));
    }

    @Test
    void rezervasyonIptal_yeriBosaltir() {
        Otopark o = new Otopark("Test", serit, 200, 2, 1, 0, 0, 10);
        Otomobil a = arac(1);
        o.rezerveEt(a);
        o.rezervasyonIptal(a);
        assertEquals(2, o.bosYerSayisi());
    }

    @Test
    void ucret_dolulukArttikcaArtar() throws OtoparkDoluHatasi {
        // taban 20, kapasite 4: ücret = 20 * (1 + doluluk) -> 20, 25, 30
        Otopark o = new Otopark("Test", serit, 200, 4, 1, 0, 0, 20);
        assertEquals(20, o.guncelUcret());
        assertEquals(20, o.parkEt(arac(1), 0));
        assertEquals(25, o.parkEt(arac(2), 0));
        assertEquals(30, o.parkEt(arac(3), 0));
        assertEquals(75, o.getGelir());
    }

    @Test
    void cikanAracinYeriBosalir() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 1, 1, 0, 0, 10);
        Otomobil a = arac(1);
        o.parkEt(a, 0);
        o.cik(a, 5);
        assertEquals(0, o.doluYerSayisi());
        o.parkEt(arac(2), 0);
    }

    @Test
    void defter_girisVeCikisiYazar_enYenisiBasta() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 4, 1, 0, 0, 20);
        Otomobil ilk = arac(1);
        o.parkEt(ilk, 100);
        o.parkEt(arac(2), 130);
        o.cik(ilk, 160);

        assertEquals(2, o.getDefter().size());
        OtoparkKaydi yeni = o.getDefter().get(0);
        OtoparkKaydi eski = o.getDefter().get(1);
        assertEquals("Otomobil #2", yeni.getArac());
        assertTrue(yeni.isIceride());
        assertEquals("Otomobil #1", eski.getArac());
        assertFalse(eski.isIceride());
        assertEquals(100, eski.getGiris());
        assertEquals(160, eski.getCikis());
        assertEquals(20, eski.getUcret(), "boş otoparkta taban ücret");
    }

    @Test
    void engelliYeri_yalnizcaEngelliAracina() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 3, 1, 1, 0, 10);
        Otomobil engelli = arac(1);
        engelli.setEngelli(true);
        Otomobil engelli2 = arac(2);
        engelli2.setEngelli(true);

        o.parkEt(arac(3), 0);
        o.parkEt(arac(4), 0);
        assertEquals(1, o.bosYerSayisi());
        assertFalse(o.uygunYerVarMi(arac(5)), "boş kalan tek yer engelli yeri");
        assertThrows(OtoparkDoluHatasi.class, () -> o.parkEt(arac(5), 0));

        o.parkEt(engelli, 0);
        assertEquals(YerTipi.ENGELLI, o.getYer(o.yerIndeksi(engelli)).getTip());
        assertFalse(o.uygunYerVarMi(engelli2));
    }

    @Test
    void engelliAraci_onceEngelliYerine_doluysaNormalYere() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 3, 1, 1, 0, 10);
        Otomobil ilk = arac(1);
        ilk.setEngelli(true);
        Otomobil ikinci = arac(2);
        ikinci.setEngelli(true);
        o.parkEt(ilk, 0);
        o.parkEt(ikinci, 0);
        assertEquals(YerTipi.ENGELLI, o.getYer(o.yerIndeksi(ilk)).getTip());
        assertEquals(YerTipi.NORMAL, o.getYer(o.yerIndeksi(ikinci)).getTip());
    }

    @Test
    void katliOtopark_alttanDolar_ustKataRampadanCikilir() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 2, 2, 0, 0, 10);
        assertEquals(4, o.getKapasite());
        Arac ucuncu = null;
        for (int i = 1; i <= 3; i++) {
            ucuncu = new Otomobil(i, "#ffffff", 60);
            ucuncu.setHedef(o);
            o.parkEt(ucuncu, 0);
            ucuncu.parkEt(10);
            assertEquals(i == 3, ucuncu.ustKattaMi(), "zemin kat dolunca üst kata çıkılır");
        }
        // üst kata çıkan, ilerideki rampanın üst kolunun sonunda (koridorun ucunda) haritadan kaybolur
        Nokta rampaSonu = serit.kenarNoktasi(o.alanBaslangici() + o.alanUzunlugu(),
                Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2 - Otopark.RAMPA_KOLU);
        assertEquals(0, ucuncu.getMerkez().uzaklik(rampaSonu), 1e-9);
        assertTrue(o.icindeMi(serit.kenarNoktasi(o.tamBaslangic() + 1, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2)), "rampa da otoparktır");
    }

    /** Yer sayısı ne olursa olsun: yerler alanın içinde, birbirine ve girişe değmeden iki sıraya dizilir. */
    @Test
    void yerlesim_herYerSayisinda_sigarVeCakismaz() {
        for (int yerSayisi = 1; yerSayisi <= 21; yerSayisi++) {
            Otopark o = new Otopark("Test", serit, 200, yerSayisi, 1, 0, 0, 10);
            for (int i = 0; i < yerSayisi; i++) {
                assertTrue(o.icindeMi(o.yerKonumu(i)), yerSayisi + " yerlik otoparkta " + i + ". yer dışarıda");
                assertTrue(Math.abs(o.yerIleri(i)) >= (Otopark.GIRIS_GENISLIGI + Otopark.YER_GENISLIGI) / 2, "giriş açık kalır");
                for (int j = 0; j < i; j++) {
                    boolean ayniSira = o.uzakSiradaMi(i) == o.uzakSiradaMi(j);
                    assertTrue(!ayniSira || Math.abs(o.yerIleri(i) - o.yerIleri(j)) >= Otopark.YER_GENISLIGI - 1e-9);
                }
            }
        }
    }

    @Test
    void bakiyesiYetmeyen_uzaktakiUcuzOtoparkaGider() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 1);
        Otomobil a = arac(1);
        a.seriteGir(sim.getHarita().otoparkBul("Merkez").getSerit(), 0);   // Merkez hemen önünde ama 30 ₺
        a.setBakiye(15);
        Otopark secilen = sim.getOtoparkYonetimi().otoparkSec(a);
        assertNotEquals("Merkez", secilen.getAd());
        assertTrue(secilen.guncelUcret() <= 15, "parasının yettiği otopark");

        a.setBakiye(5);
        assertNull(sim.getOtoparkYonetimi().otoparkSec(a), "hiçbirine parası yetmiyor");
    }

    @Test
    void parkUcreti_bakiyedenDuser() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 4, 1, 0, 0, 20);
        Otomobil a = arac(1);
        o.parkEt(a, 0);
        assertEquals(Otomobil.GUNLUK_BAKIYE - 20, a.getBakiye());
    }

    @Test
    void ayrilanYerinUcreti_yoldaDolulukArtsaDaDegismez() throws OtoparkDoluHatasi {
        Otopark o = new Otopark("Test", serit, 200, 4, 1, 0, 0, 20);
        Otomobil a = arac(1);
        o.rezerveEt(a);                                      // boşken: 20 ₺
        o.parkEt(arac(2), 0);
        o.parkEt(arac(3), 0);
        assertTrue(o.guncelUcret() > 20);
        assertEquals(20, o.parkEt(a, 0));
        assertEquals(Otomobil.GUNLUK_BAKIYE - 20, a.getBakiye());
    }
}
