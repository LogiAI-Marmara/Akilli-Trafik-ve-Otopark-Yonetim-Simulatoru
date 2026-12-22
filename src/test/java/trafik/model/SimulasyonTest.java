package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Simülasyon davranışı: ışıkta durma, araç takibi, otopark yönlendirme, yol kapama, uzun koşuda tutarlılık. */
class SimulasyonTest {
    private static final double DT = 1.0 / 30;
    /** Yana kaymanın (kenara ya da yol ortasına) bitmesi için yeterli süre. */
    private static final double YANA_KAYMA_SURESI = -Arac.ORTAYA_KAYMA / Arac.YAN_KAYMA_HIZI + 0.1;

    /** Hiç yeşil değiştirmeyen kontrolcü: başta yeşil olan şerit hep yeşil kalır. */
    private static final IsikKontrolcusu HEP_AYNI = new IsikKontrolcusu() {
        public boolean yesilBitsinMi(Kavsak k, double sure) { return false; }
        public int sonrakiYesil(Kavsak k) { return k.getYesilIndeks(); }
        public boolean yayalarGecsinMi(Kavsak k, YayaGecidi g) { return false; }
        public String getAd() { return "Test"; }
    };

    private static void calistir(Simulasyon sim, double saniye) {
        for (double t = 0; t < saniye; t += DT) {
            sim.adim(DT);
        }
    }

    private static Arac aracKoy(Simulasyon sim, Serit s, double konum, SehirGirisi hedef) {
        Otomobil a = new Otomobil(sim.getAraclar().size() + 1, "#fff", 60);
        a.seriteGir(s, konum);
        a.setHedef(hedef);
        sim.getAraclar().add(a);
        sim.yonSec(a);
        return a;
    }

    private static Dugum dugum(Harita h, String ad) {
        for (Kavsak k : h.getKavsaklar()) if (k.getAd().equals(ad)) return k;
        for (SehirGirisi g : h.getGirisler()) if (g.getAd().equals(ad)) return g;
        throw new IllegalArgumentException(ad);
    }

    // ---- Küçük harita: G1 -> K -> G2 ----

    private Harita hat;
    private Kavsak k;
    private SehirGirisi g2;
    private Serit g1k;

    private Simulasyon hatKur() {
        hat = new Harita();
        SehirGirisi g1 = hat.girisEkle("G1", 0, 100);
        k = hat.kavsakEkle("K", 300, 100, HEP_AYNI);
        g2 = hat.girisEkle("G2", 600, 100);
        hat.yolEkle(k, g2);              // K'ye gelen 0. şerit: G2->K (başta yeşil)
        g1k = hat.yolEkle(g1, k).getGidis();   // K'ye gelen 1. şerit: G1->K (kırmızı)
        Simulasyon sim = new Simulasyon(hat, 1);
        sim.setYogunluk(0);
        k.setKontrolcu(HEP_AYNI);
        return sim;
    }

    @Test
    void kirmizidaDurmaCizgisindeDurur_arkadakiGuvenliMesafedeBekler() {
        Simulasyon sim = hatKur();
        Arac on = aracKoy(sim, g1k, 100, g2);
        Arac arka = aracKoy(sim, g1k, 60, g2);
        calistir(sim, 20);

        assertEquals(g1k.getUzunluk(), on.getKonum(), 0.5, "öndeki araç durma çizgisinde durur");
        assertTrue(on.getKonum() <= g1k.getUzunluk());
        double beklenen = on.getKonum() - on.getUzunluk() - Serit.GUVENLI_MESAFE;
        assertEquals(beklenen, arka.getKonum(), 0.5, "arkadaki araç öndekinin arkasında güvenli mesafede durur");
        assertEquals(0, on.getHiz(), 0.01);
        assertEquals(0, arka.getHiz(), 0.01);
    }

    @Test
    void yesilOlunca_gecer_veSehirdenCikar() {
        Simulasyon sim = hatKur();
        aracKoy(sim, g1k, 100, g2);
        aracKoy(sim, g1k, 60, g2);
        calistir(sim, 10);
        k.setKontrolcu(new SabitSureliKontrol());
        calistir(sim, 30);

        assertEquals(2, sim.getIstatistik().getCikan());
        assertTrue(sim.getAraclar().isEmpty());
        assertTrue(sim.getIstatistik().ortalamaBekleme() > 5, "kırmızıda bekledikleri ortalamaya yansır");
    }

    @Test
    void yesildeGidecegiSeritDoluysa_15snSonraBaskaYoneDoner() {
        // G1 -> K1 -> K2 -> G4 ; K1 -> G3 boş. K2'de K1->K2 hep kırmızı ve şerit dolu.
        Harita h = new Harita();
        SehirGirisi g1 = h.girisEkle("G1", 0, 100);
        Kavsak k1 = h.kavsakEkle("K1", 200, 100, HEP_AYNI);
        Kavsak k2 = h.kavsakEkle("K2", 500, 100, HEP_AYNI);
        SehirGirisi g3 = h.girisEkle("G3", 200, 300);
        SehirGirisi g4 = h.girisEkle("G4", 500, 0);
        Serit g1k1 = h.yolEkle(g1, k1).getGidis();     // K1'in 0. gelen şeridi: hep yeşil
        h.yolEkle(g4, k2);                               // K2'nin 0. gelen şeridi: hep yeşil
        Serit k1k2 = h.yolEkle(k1, k2).getGidis();     // K2'de kırmızı
        Serit k1g3 = h.yolEkle(k1, g3).getGidis();
        Simulasyon sim = new Simulasyon(h, 1);
        sim.setYogunluk(0);
        k1.setKontrolcu(HEP_AYNI);
        k2.setKontrolcu(HEP_AYNI);
        for (int i = 0; i < 10; i++) {
            aracKoy(sim, k1k2, k1k2.getUzunluk() - i * 24, g4);   // 10 araç: şeritte yer kalmaz
        }
        assertFalse(k1k2.yerVarMi(18));
        Arac a = aracKoy(sim, g1k1, 150, g4);
        assertSame(k1k2, a.getSonrakiSerit());

        calistir(sim, 14);
        assertEquals(g1k1.getUzunluk(), a.getKonum(), 0.5, "yeşilde ama dolu şerit yüzünden çizgide bekler");
        assertSame(k1k2, a.getSonrakiSerit());

        calistir(sim, 8);
        assertNotSame(g1k1, a.getSerit(), "15 sn sonra boş şeride döner");
        assertTrue(a.getSerit() == k1g3 || a.getDurum() == AracDurumu.AYRILDI);
    }

    // ---- Şehir: Çarşı otoparkı K19->K20 şeridindedir; araçlar bir önceki şeritten (K18->K19) gelir ----

    private Simulasyon sehirKur(boolean akilliOtopark) {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 1);
        sim.setYogunluk(0);
        sim.setAkilliOtopark(akilliOtopark);
        return sim;
    }

    /** Çarşı otoparkını hiç gelmeyecek araçların rezervasyonlarıyla doldurur. */
    private Otopark istasyonuDoldur(Simulasyon sim) {
        Otopark istasyon = sim.getHarita().otoparkBul("İstasyon");
        doldur(istasyon);
        assertEquals(0, istasyon.bosYerSayisi());
        return istasyon;
    }

    private Arac parkEtmekIsteyenArac(Simulasyon sim) {
        Harita h = sim.getHarita();
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.seriteGir(h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0);
        sim.getAraclar().add(a);
        a.setParkEtmekIstiyor(true);
        Otopark o = sim.getOtoparkYonetimi().otoparkSec(a);
        a.setHedef(o != null ? o : (SehirGirisi) dugum(h, "Doğu 3"));
        sim.yonSec(a);
        return a;
    }

    /** Otoparkı hiç gelmeyecek araçların rezervasyonlarıyla doldurur; ilk rezervasyonun (normal yerin) sahibini döndürür. */
    private static Arac doldur(Otopark o) {
        Arac ilk = null;
        for (int i = 0; o.bosYerSayisi() > 0; i++) {
            Arac sahte = new Otomobil(1000 + i, "#000", 60);
            if (!o.rezerveEt(sahte)) {
                sahte = new ElektrikliOtomobil(1000 + i, new Random(1), 0, 0);
                sahte.setEngelli(true);      // normal yer kalmadı: özel yerleri de doldur
                o.rezerveEt(sahte);
            }
            if (ilk == null) {
                ilk = sahte;
            }
        }
        return ilk;
    }

    private static void parkEdeneKadarCalistir(Simulasyon sim, Arac a, double enFazla) {
        for (double t = 0; t < enFazla && a.getDurum() == AracDurumu.YOLDA; t += DT) {
            sim.adim(DT);
        }
    }

    @Test
    void klasikOtopark_puaniEnIyiyeGider_doluysaBaskasinaYonlenir() {
        Simulasyon sim = sehirKur(false);
        Otopark istasyon = istasyonuDoldur(sim);
        Arac a = parkEtmekIsteyenArac(sim);
        assertSame(istasyon, a.getHedefOtopark(), "klasik modda doluluğa bakılmaz, yol ve ücret puanı en iyi otopark seçilir");

        for (double t = 0; t < 60 && sim.getIstatistik().getYenidenYonlendirme() == 0; t += DT) {
            sim.adim(DT);
        }
        assertEquals(1, sim.getIstatistik().getYenidenYonlendirme());
        assertNotNull(a.getHedefOtopark());
        assertNotSame(istasyon, a.getHedefOtopark());
        assertTrue(a.getDenenenOtoparklar().contains(istasyon));
        assertTrue(istasyon.getBildirimler().get(0).isUyari(), "geri çevirdiği aracı haritada bildirir");

        parkEdeneKadarCalistir(sim, a, 120);
        assertNotEquals(AracDurumu.YOLDA, a.getDurum(), "sonunda başka otoparka park eder");
    }

    @Test
    void akilliOtopark_doluyuAtlar_yerAyirir_boşunaDolasmaz() {
        Simulasyon sim = sehirKur(true);
        Otopark istasyon = istasyonuDoldur(sim);
        Arac a = parkEtmekIsteyenArac(sim);
        Otopark secilen = a.getHedefOtopark();
        assertNotNull(secilen);
        assertNotSame(istasyon, secilen);
        int ayrilanYer = secilen.yerIndeksi(a);
        assertTrue(ayrilanYer >= 0, "akıllı modda araca yer rezerve edilir");

        parkEdeneKadarCalistir(sim, a, 120);
        assertNotEquals(AracDurumu.YOLDA, a.getDurum());
        assertEquals(ayrilanYer, secilen.yerIndeksi(a), "ayrılan yere park eder");
        assertEquals(0, sim.getIstatistik().getYenidenYonlendirme());
    }

    @Test
    void otoparkKapaninca_rezervasyonIptal_veAracBaskaOtoparkaYonlenir() {
        Simulasyon sim = sehirKur(true);
        Otopark istasyon = sim.getHarita().otoparkBul("İstasyon");
        Arac a = parkEtmekIsteyenArac(sim);
        assertSame(istasyon, a.getHedefOtopark());

        sim.otoparkDurumDegistir(istasyon);
        assertTrue(istasyon.isKapali());
        assertEquals(0, istasyon.doluYerSayisi());
        assertNotNull(a.getHedefOtopark());
        assertNotSame(istasyon, a.getHedefOtopark());
        assertTrue(a.getHedefOtopark().yerIndeksi(a) >= 0);
    }

    @Test
    void akilliOtopark_yerYoksaParkIstegiKalir_kavsakta_yenidenSorar() {
        Simulasyon sim = sehirKur(true);
        Arac istasyondakiSahte = null;
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            Arac sahte = doldur(o);
            if (o.getAd().equals("Çarşı")) {
                istasyondakiSahte = sahte;
            }
        }
        Arac a = parkEtmekIsteyenArac(sim);
        assertNull(a.getHedefOtopark(), "bütün otoparklar dolu");
        assertTrue(a.isParkEtmekIstiyor(), "park isteği kalır");
        assertEquals(0, sim.getIstatistik().getParkBulamayan(), "araç hâlâ şehirde, bulamadı sayılmaz");

        Otopark istasyon = sim.getHarita().otoparkBul("Çarşı");
        istasyon.rezervasyonIptal(istasyondakiSahte);   // araç yoldayken bir yer boşalır
        Serit ilkSerit = a.getSerit();
        for (double t = 0; t < 60 && a.getSerit() == ilkSerit; t += DT) {
            assertNull(a.getHedefOtopark(), "kavşağa gelene kadar yeniden sormaz");
            sim.adim(DT);
        }
        assertSame(istasyon, a.getHedefOtopark(), "ilk kavşakta yeniden sorar ve boşalan yeri bulur");
        assertTrue(istasyon.yerIndeksi(a) >= 0, "yer ona ayrılır");

        parkEdeneKadarCalistir(sim, a, 120);
        assertNotEquals(AracDurumu.YOLDA, a.getDurum());
        assertFalse(a.isParkEtmekIstiyor(), "park edince istek biter");
    }

    @Test
    void akilliOtopark_hedefiOlanArac_dahaYakinYerBosalsaDaHedefDegistirmez() {
        Simulasyon sim = sehirKur(true);
        Otopark istasyon = sim.getHarita().otoparkBul("İstasyon");
        Arac sahte = doldur(istasyon);
        Arac a = parkEtmekIsteyenArac(sim);
        Otopark secilen = a.getHedefOtopark();
        assertNotSame(istasyon, secilen);

        istasyon.rezervasyonIptal(sahte);            // en yakın otoparkta yer açıldı
        for (double t = 0; t < 120 && a.getDurum() == AracDurumu.YOLDA; t += DT) {
            sim.adim(DT);
            assertSame(secilen, a.getHedefOtopark(), "hedefi varken kavşaklarda hedef değiştirmez");
        }
        assertNotEquals(AracDurumu.YOLDA, a.getDurum());
        assertTrue(secilen.yerIndeksi(a) >= 0, "seçtiği otoparka park eder");
    }

    @Test
    void yoldaArama_yalnizcaYakinOtoparkiAlir() {
        // Kural: yolda arayan araç yol boyunca YOLDA_ARAMA_MESAFESI'nden uzaktaki otoparkı almaz.
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Otopark istasyon = h.otoparkBul("Çarşı");      // K19->K20: bir şerit ötede
        Otopark park = h.otoparkBul("Park");        // K30->K29: 400 birimden uzakta
        Arac istasyondakiSahte = null;
        for (Otopark o : h.getOtoparklar()) {
            if (o == istasyon) {
                istasyondakiSahte = doldur(o);
            } else if (o != park) {
                doldur(o);
            }
        }
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.seriteGir(h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0);
        OtoparkYonetimi yonetim = sim.getOtoparkYonetimi();
        assertNull(yonetim.otoparkSec(a, Simulasyon.YOLDA_ARAMA_MESAFESI), "boş yer yalnızca uzakta");
        assertTrue(park.yerIndeksi(a) < 0, "uzaktaki yer ayrılmaz");
        assertSame(park, yonetim.otoparkSec(a), "sınırsız aramada uzaktaki otopark bulunur");
        park.rezervasyonIptal(a);

        istasyon.rezervasyonIptal(istasyondakiSahte);
        assertSame(istasyon, yonetim.otoparkSec(a, Simulasyon.YOLDA_ARAMA_MESAFESI), "yakında yer açılınca onu alır");
    }

    @Test
    void parkEtmekIsteyenArac_yerBulamadanCikinca_bulamayanSayilir() {
        Simulasyon sim = sehirKur(true);
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            doldur(o);
        }
        Arac a = parkEtmekIsteyenArac(sim);
        for (double t = 0; t < 300 && a.getDurum() != AracDurumu.AYRILDI; t += DT) {
            sim.adim(DT);
        }
        assertEquals(AracDurumu.AYRILDI, a.getDurum());
        assertEquals(1, sim.getIstatistik().getParkBulamayan(), "şehirden çıkarken bir kez sayılır");
    }

    @Test
    void yolKapaninca_aracYonunuYeniler() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Arac a = aracKoy(sim, h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0, (SehirGirisi) dugum(h, "Doğu 3"));
        assertEquals("K19->K20", a.getSonrakiSerit().toString());

        sim.yolDurumDegistir(h.yolBul("K19-K20"));
        assertNotNull(a.getSonrakiSerit());
        assertNotEquals("K19->K20", a.getSonrakiSerit().toString());
    }

    @Test
    void yolCalismasi_yoluKapatir_suresiBitinceKendiligindenAcilir() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Arac a = aracKoy(sim, h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0, (SehirGirisi) dugum(h, "Doğu 3"));
        Yol yol = h.yolBul("K19-K20");
        sim.yolCalismasiBaslat(yol, 2);
        assertTrue(yol.isKapali());
        assertNotEquals("K19->K20", a.getSonrakiSerit().toString(), "araç çalışma olan yoldan geçmez");

        calistir(sim, 2.1);
        assertFalse(yol.isKapali(), "süre bitince yol açılır");
        assertEquals("K19->K20", a.getSonrakiSerit().toString(), "araç yine kısa yola döner");
    }

    @Test
    void onunde_yalnizcaAyniSerittVeOnundeyken() {
        Simulasyon sim = sehirKur(false);
        Harita h = sim.getHarita();
        Otopark istasyon = h.otoparkBul("Çarşı");                  // K19 -> K20 şeridinin ortasında
        Serit k19k20 = istasyon.getSerit();
        Arac a = aracKoy(sim, k19k20, 0, (SehirGirisi) dugum(h, "Doğu 3"));
        assertTrue(a.onunde(istasyon));
        assertFalse(a.onunde(h.otoparkBul("Merkez")), "başka şeritteki otopark önünde değil");

        Arac gecmis = aracKoy(sim, k19k20, istasyon.getSeritKonumu() + 20, (SehirGirisi) dugum(h, "Doğu 3"));
        assertFalse(gecmis.onunde(istasyon), "otoparkı geçmiş araç için otopark önünde değil");
    }

    @Test
    void aracRotasiniSaklar_kavsaktaRotaninIlkSeridineGecer() {
        Simulasyon sim = sehirKur(false);
        Harita h = sim.getHarita();
        Serit bas = h.seritBul(dugum(h, "K18"), dugum(h, "K19"));
        SehirGirisi dogu = (SehirGirisi) dugum(h, "Doğu 3");
        Arac a = aracKoy(sim, bas, 0, dogu);
        assertEquals(h.rotaBul(bas, dogu, a), a.getRota(), "araç hesaplanan en kısa rotayı saklar");
        assertSame(a.getRota().get(0), a.getSonrakiSerit());

        Serit beklenen = a.getRota().get(0);
        for (double t = 0; t < 30 && a.getSerit() == bas; t += DT) {
            sim.adim(DT);
        }
        assertSame(beklenen, a.getSerit(), "kavşakta rotanın ilk şeridine geçer");
        assertEquals(h.rotaBul(beklenen, dogu, a), a.getRota(), "yeni şeritte rota kalan yol olur");
    }

    @Test
    void yolKapaninca_saklananRotadaKapaliSeritKalmaz() {
        Simulasyon sim = sehirKur(false);
        Harita h = sim.getHarita();
        Arac a = aracKoy(sim, h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0, (SehirGirisi) dugum(h, "Doğu 3"));
        Yol kapanan = a.getRota().get(1).getYol();
        sim.yolDurumDegistir(kapanan);
        assertFalse(a.getRota().isEmpty());
        for (Serit s : a.getRota()) {
            assertFalse(s.isKapali(), s + " kapalı yoldan geçiyor");
        }
    }

    @Test
    void otoparkiGecmisArac_oraParkEtmez_yoluDevamEder() {
        Simulasyon sim = sehirKur(false);
        Otopark istasyon = sim.getHarita().otoparkBul("İstasyon");
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.seriteGir(istasyon.getSerit(), istasyon.getSeritKonumu() + 20);
        a.setHedef(istasyon);
        sim.getAraclar().add(a);
        sim.yonSec(a);
        sim.adim(DT);

        assertEquals(AracDurumu.YOLDA, a.getDurum(), "geride kalan otoparka park etmez");
        assertEquals(-1, istasyon.yerIndeksi(a));
        assertFalse(a.getRota().isEmpty(), "yoluna devam eder");
    }

    @Test
    void ambulans_hastanedenCikar_hedefKapiyaUlasir() {
        Simulasyon sim = sehirKur(true);
        Arac ambulans = new Ambulans(sim.yeniId());
        sim.acilAracGonder((AcilArac) ambulans);
        sim.adim(DT);
        assertSame(sim.getHarita().binaBul(BinaTuru.HASTANE).getSerit(), ambulans.getSerit(), "hastaneden çıkar");
        assertTrue(ambulans.oncelikliMi());
        calistir(sim, 60);
        assertEquals(AracDurumu.AYRILDI, ambulans.getDurum());
    }

    // ---- Ambulansa yol verme (TASARIM.md bölüm 4) ----

    private static Ambulans ambulansKoy(Simulasyon sim, Serit s, double konum, SehirGirisi hedef) {
        Ambulans a = new Ambulans(900);
        a.seriteGir(s, konum);
        a.setHedef(hedef);
        sim.getAraclar().add(a);
        sim.yonSec(a);
        return a;
    }

    @Test
    void arkadanAmbulansGelince_aracKenaraCekilipDurur_ambulansGecer() {
        Simulasyon sim = hatKur();
        Arac araba = aracKoy(sim, g1k, 150, g2);
        Arac ambulans = ambulansKoy(sim, g1k, 50, g2);   // 100 birim arkada: KENARA_CEKILME_MESAFESI içinde

        calistir(sim, YANA_KAYMA_SURESI);
        assertTrue(araba.isKenarda(), "arkadan ambulans geliyor");
        assertTrue(araba.tamKenarda());
        assertEquals(150, araba.getKonum(), 1e-9, "kenarda durur");

        boolean gecti = false;
        for (double t = 0; t < 30 && ambulans.getDurum() == AracDurumu.YOLDA; t += DT) {
            sim.adim(DT);
            boolean yaninda = ambulans.getSerit() == g1k && ambulans.getKonum() > araba.getKonum()
                    && ambulans.getKonum() - ambulans.getUzunluk() < araba.getKonum();
            if (yaninda) {
                gecti = true;
                assertEquals(150, araba.getKonum(), 1e-9, "ambulansın arkası aracın önünü geçene kadar araç durur");
            }
        }
        assertTrue(gecti, "ambulans kenardaki aracın yanından geçer");
        assertEquals(AracDurumu.AYRILDI, ambulans.getDurum());

        calistir(sim, 30);
        assertFalse(araba.isKenarda());
        assertEquals(0, araba.getYanKayma(), 1e-9, "ambulans geçince şeridine döner");
        assertEquals(AracDurumu.AYRILDI, araba.getDurum(), "sonra yoluna devam eder");
    }

    @Test
    void ambulans_bosYoldaKendiSeridindenGider() {
        // Adım 3: yolda ona yol veren araç yoksa ambulans normal bir araç gibi kendi şeridinden gider.
        Simulasyon sim = hatKur();
        Arac ambulans = ambulansKoy(sim, g1k, 20, g2);
        calistir(sim, 1);
        assertEquals(0, ambulans.getYanKayma(), 1e-9);
    }

    @Test
    void ambulans_kenardakiAraciGecince_ayniYoldaSeridineDoner() {
        // Kural: ambulans yalnızca yolunda kenara çekilmiş araç varken ortadadır; araç geri dönünce o da şeridine döner.
        Simulasyon sim = hatKur();
        Arac araba = aracKoy(sim, g1k, 100, g2);
        Arac ambulans = ambulansKoy(sim, g1k, 20, g2);
        for (double t = 0; t < 10 && !araba.tamKenarda(); t += DT) {
            sim.adim(DT);
        }
        for (double t = 0; t < 10 && araba.isKenarda(); t += DT) {
            sim.adim(DT);
        }
        assertFalse(araba.isKenarda(), "ambulans aracı geçti");
        calistir(sim, YANA_KAYMA_SURESI);
        assertSame(g1k, ambulans.getSerit(), "hâlâ aynı yolda");
        assertEquals(0, ambulans.getYanKayma(), 1e-9, "boş yolda ortada kalmaz, şeridine döner");
    }

    @Test
    void karsidanAmbulansGelince_aracKenaraKayar_amaDurmaz() {
        Simulasyon sim = hatKur();
        Serit kg1 = g1k.getYol().getDonus();               // aynı yolun öbür yönü: K -> G1
        SehirGirisi g1 = (SehirGirisi) g1k.getBaslangic();
        Arac araba = aracKoy(sim, kg1, 50, g1);
        ambulansKoy(sim, g1k, 150, g2);                    // karşıdan, aradaki mesafe 120'den az

        calistir(sim, YANA_KAYMA_SURESI);
        assertTrue(araba.isKenarda(), "karşıdan ambulans geliyor");
        assertTrue(araba.tamKenarda(), "kenara kayar");
        assertTrue(araba.getKonum() > 50, "durmaz, kenardan yoluna devam eder");
    }

    @Test
    void karsilasanIkiAcilArac_biriKenaraKayar_ikisiDeGecer() {
        // Kural: önce yola çıkan (numarası küçük) ortadan gider, öteki kenara kayar; gövdeleri üst üste binmez.
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Serit giden = h.seritBul(dugum(h, "K19"), dugum(h, "K20"));
        Serit gelen = giden.karsiSerit();
        Arac polis = new Polis(901);
        polis.seriteGir(gelen, 10);
        polis.setHedef((SehirGirisi) dugum(h, "Batı 3"));
        sim.getAraclar().add(polis);
        sim.yonSec(polis);
        Arac ambulans = ambulansKoy(sim, giden, 10, (SehirGirisi) dugum(h, "Doğu 3"));   // numarası 900
        aracKoy(sim, giden, 110, (SehirGirisi) dugum(h, "Doğu 3"));                  // yol veren araç: ambulans ortaya kayar

        boolean polisKenara = false;
        for (double t = 0; t < 20 && polis.getSerit() == gelen; t += DT) {
            sim.adim(DT);
            polisKenara = polisKenara || polis.tamKenarda();
            double boyuna = Math.abs(polis.getMerkez().getX() - ambulans.getMerkez().getX());
            double yana = Math.abs(polis.getMerkez().getY() - ambulans.getMerkez().getY());
            boolean yanYana = boyuna < (polis.getUzunluk() + ambulans.getUzunluk()) / 2;
            assertFalse(yanYana && yana < 10, "t=" + t + ": gövdeler (10 birim geniş) üst üste");
        }
        assertTrue(polisKenara);
        calistir(sim, 40);
        assertEquals(AracDurumu.AYRILDI, polis.getDurum());
        assertEquals(AracDurumu.AYRILDI, ambulans.getDurum());
    }

    @Test
    void uDonusundeArac_heryerdeCizilebilir() {
        // U dönüşünde eğrinin köşesi başlangıç noktasıyla aynıdır; aracın arkası eski şeritte doğru çizilmeli (NaN değil)
        Simulasyon sim = hatKur();
        Serit g2k = k.getGelenSeritler().get(0);           // başta yeşil
        Serit kg2 = g2k.getYol().getGidis() == g2k ? g2k.getYol().getDonus() : g2k.getYol().getGidis();
        Arac a = aracKoy(sim, g2k, g2k.getUzunluk() - 1, g2);
        a.setRota(List.of(kg2));
        for (double t = 0; t < 3; t += DT) {
            sim.adim(DT);
            Nokta m = a.getMerkez();
            assertFalse(Double.isNaN(m.getX()) || Double.isNaN(m.getY()) || Double.isNaN(a.getAci()), "t=" + t);
        }
        assertSame(kg2, a.getSerit(), "U dönüşünü yaptı");
    }

    @Test
    void kavsaktaBaskaYoneDonenOncuye_arkadakiCarpmaz() {
        // Kural: aynı şeritten önce giren araç başka yöne dönse de, arka tamponu kavşaktan çıkana kadar arkadaki onu takip eder.
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Serit giris = h.seritBul(dugum(h, "K18"), dugum(h, "K19"));
        Arac oncu = aracKoy(sim, giris, giris.getUzunluk() - 1, (SehirGirisi) dugum(h, "Kuzey 3"));
        Arac arkadaki = aracKoy(sim, giris, giris.getUzunluk() - 1 - oncu.getUzunluk() - Serit.GUVENLI_MESAFE,
                (SehirGirisi) dugum(h, "Doğu 3"));
        assertNotSame(oncu.getSonrakiSerit(), arkadaki.getSonrakiSerit(), "farklı yönlere dönerler");
        for (double t = 0; t < 10; t += DT) {
            sim.adim(DT);
            boolean oncuKavsakta = oncu.getDurum() == AracDurumu.YOLDA && oncu.getKonum() - oncu.getUzunluk() < 0;
            if (oncuKavsakta) {
                double arasi = oncu.getMerkez().uzaklik(arkadaki.getMerkez());
                assertTrue(arasi >= oncu.getUzunluk(), "t=" + t + " merkezler arası " + arasi);
            }
        }
    }

    @Test
    void kullaniciHedefDegistirir_eskiYerBosalir_yeniYerAyrilir() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Arac a = parkEtmekIsteyenArac(sim);
        Otopark eski = a.getHedefOtopark();
        Otopark park = h.otoparkBul("Park");
        assertNotSame(park, eski);

        assertTrue(sim.hedefDegistir(a, park));
        assertEquals(-1, eski.yerIndeksi(a), "eski yeri bırakır");
        assertTrue(park.yerIndeksi(a) >= 0, "yeni yer ayrılır");
        assertSame(park.getSerit(), a.getRota().get(a.getRota().size() - 1), "rota yeni hedefe gider");

        Hedef kapi = (SehirGirisi) dugum(h, "Güney 4");
        assertTrue(sim.hedefDegistir(a, kapi));
        assertEquals(-1, park.yerIndeksi(a));
        assertFalse(a.isParkEtmekIstiyor(), "kapıya gönderilen araç yolda park yeri aramaz");

        doldur(park);
        assertFalse(sim.hedefDegistir(a, park), "dolu otopark seçilemez");
        assertSame(kapi, a.getHedef(), "araç eski hedefine gider");
    }

    @Test
    void bataryasiAzalanArac_sarjYeriOlanOtoparkaGider_sarjiGunlugeYazilir() {
        // Çarşı en yakın otoparktır ama şarj yerleri doludur; araç şarj yeri boş olan bir otoparka gitmeli.
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        for (int i = 0; i < 2; i++) {
            assertTrue(h.otoparkBul("Çarşı").rezerveEt(new ElektrikliOtomobil(1000 + i, new Random(1), 0, 0)));
        }
        assertFalse(h.otoparkBul("Çarşı").sarjYeriVarMi(true));
        ElektrikliOtomobil a = new ElektrikliOtomobil(1, new Random(1), 10, 0);      // %20 dolu
        a.seriteGir(h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0);
        sim.getAraclar().add(a);
        a.setParkEtmekIstiyor(true);
        Otopark secilen = sim.getOtoparkYonetimi().otoparkSec(a);
        assertNotSame(h.otoparkBul("Çarşı"), secilen);
        assertEquals(YerTipi.SARJ, secilen.getYer(secilen.yerIndeksi(a)).getTip());
        a.setHedef(secilen);
        sim.yonSec(a);

        parkEdeneKadarCalistir(sim, a, 120);
        double parktakiBatarya = a.getBatarya();
        assertTrue(parktakiBatarya < 10, "yolda batarya harcar");
        for (double t = 0; t < 120 && a.getDurum() != AracDurumu.YOLDA; t += DT) {
            sim.adim(DT);
        }
        List<SarjKaydi> kayitlar = sim.getSarjGunlugu().getKayitlar();
        assertEquals(1, kayitlar.size());
        assertEquals(a.getBatarya() - parktakiBatarya, kayitlar.get(0).getEnerji(), 0.1);
        assertEquals(kayitlar.get(0).getEnerji() * SarjKaydi.BIRIM_UCRET, kayitlar.get(0).getTutar(), 1e-9);
    }

    @Test
    void parkEdenAractakiInsanlar_binayaGider_ayniAracaGeriBiner() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Arac a = aracKoy(sim, h.seritBul(dugum(h, "K19"), dugum(h, "K20")), 20, (SehirGirisi) dugum(h, "Doğu 3"));
        Insan ayse = new Insan(new Random(1), Eylem.GEZIYOR);
        Insan ali = new Insan(new Random(2), Eylem.GEZIYOR);
        a.bindir(ayse);
        a.bindir(ali);
        assertTrue(sim.hedefDegistir(a, h.otoparkBul("Çarşı")));
        parkEdeneKadarCalistir(sim, a, 30);
        while (a.getDurum() != AracDurumu.PARKTA) {
            sim.adim(DT);
        }
        Bina karakol = h.binaBul(BinaTuru.KARAKOL);
        assertTrue(a.getInsanlar().isEmpty(), "park edince inerler");
        assertEquals(Eylem.KARAKOLA_GIDIYOR, ayse.getEylem(), "işleri otoparkın yanındaki binadır");

        sim.adim(DT);
        assertTrue(sim.gorunenInsanlar().contains(ayse), "yürürken haritada görünür");
        assertSame(ayse, sim.insanBul(ayse.getKonum()), "ve tıklanabilir");
        calistir(sim, 25);
        assertEquals(List.of(ayse, ali), karakol.getIceridekiler());
        assertNull(ayse.getKonum(), "binadayken görünmez");
        assertEquals(AracDurumu.PARKTA, a.getDurum());
        for (double t = 0; t < 150 && a.getDurum() != AracDurumu.YOLDA; t += DT) {
            sim.adim(DT);
        }
        assertTrue(karakol.getIceridekiler().isEmpty());
        assertEquals(List.of(ayse, ali), a.getInsanlar(), "aynı insanlar aynı araçla çıkar");
        assertEquals(Eylem.EVE_DONUYOR, ayse.getEylem());
    }

    @Test
    void acilAracCikarken_arkadanGelenArac_binaninOnunuBosBirakir() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Bina karakol = h.binaBul(BinaTuru.KARAKOL);
        Arac a = aracKoy(sim, karakol.getSerit(), karakol.getSeritKonumu() - 5, (SehirGirisi) dugum(h, "Batı 4"));
        Arac arkadaki = aracKoy(sim, karakol.getSerit(), 20, (SehirGirisi) dugum(h, "Batı 4"));
        Polis polis = new Polis(50);
        sim.acilAracGonder(polis);
        sim.adim(DT);
        assertNull(polis.getSerit(), "önünde araç varken çıkmaz");
        for (double t = 0; t < 10 && polis.getSerit() == null; t += DT) {
            sim.adim(DT);
        }
        assertSame(karakol.getSerit(), polis.getSerit(), "öndeki geçince çıkar");
        assertTrue(a.getKonum() - a.getUzunluk() > polis.getKonum());
        assertTrue(polis.getKonum() - polis.getUzunluk() - arkadaki.getKonum() >= Simulasyon.CIKIS_PAYI, "arkadaki yer bıraktı");
    }

    @Test
    void kaza_seritKapanir_ekipGelir_sonraSeritAcilir() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        SehirGirisi dogu = (SehirGirisi) dugum(h, "Doğu 3");
        Serit k20k21 = h.seritBul(dugum(h, "K20"), dugum(h, "K21"));
        Arac kazali = aracKoy(sim, k20k21, 150, dogu);
        Arac uzaktaki = aracKoy(sim, h.seritBul(dugum(h, "K19"), dugum(h, "K20")), 20, dogu);
        assertSame(k20k21, uzaktaki.getSonrakiSerit());

        sim.kazaYaptir(kazali, true, false);
        Kaza kaza = k20k21.getKaza();
        assertEquals(2, kaza.getEkip().size(), "yanmayan kazaya yalnızca polis ve ambulans gelir");
        assertTrue(k20k21.isKapali());
        assertFalse(k20k21.karsiSerit().isKapali(), "yalnızca kazanın olduğu şerit kapanır");
        assertNotSame(k20k21, uzaktaki.getSonrakiSerit(), "diğer araçlar başka yoldan gider");

        for (double t = 0; t < 60 && !kaza.ekipVardiMi(); t += DT) {
            sim.adim(DT);
            assertEquals(150, kazali.getKonum(), "kazalı araç yerinde durur");
        }
        assertTrue(kaza.ekipVardiMi(), "polis ve ambulans kaza yerine varır");
        assertTrue(k20k21.isKapali(), "müdahale bitene kadar şerit kapalı");

        calistir(sim, Kaza.MUDAHALE_SURESI + 0.1);
        assertTrue(k20k21.isKapali(), "çekici gelene kadar şerit kapalı");
        Cekici cekici = kaza.getCekici();
        cekiciAlanaKadarCalistir(sim, kaza);
        assertFalse(k20k21.isKapali(), "çekici aracı alınca şerit açılır");
        assertSame(kazali, cekici.getYuk());
        assertEquals(AracDurumu.AYRILDI, kazali.getDurum());
        assertFalse(sim.getAraclar().contains(kazali), "kazalı araç haritadan kalkar");
        assertTrue(cekici.getHedef() instanceof SehirGirisi, "çekici bir kapıya gider");
        assertFalse(cekici.oncelikliMi());
        calistir(sim, 10);
        for (AcilArac e : kaza.getEkip()) {
            assertFalse(e.oncelikliMi(), "görevden dönen araç siren çalmaz");
        }
        calistir(sim, 90);
        assertTrue(sim.getAraclar().isEmpty(), "ekip üssüne döner");
    }

    private static void cekiciAlanaKadarCalistir(Simulasyon sim, Kaza kaza) {
        for (double t = 0; t < 90 && kaza.getSerit().getKaza() == kaza; t += DT) {
            sim.adim(DT);
        }
    }

    @Test
    void yaraliYoksa_yalnizcaPolis_yaraliVarsaAmbulansDaGelir() {
        for (boolean yarali : new boolean[] {false, true}) {
            Simulasyon sim = sehirKur(true);
            Harita h = sim.getHarita();
            Serit s = h.seritBul(dugum(h, "K20"), dugum(h, "K21"));
            sim.kazaYaptir(aracKoy(sim, s, 150, (SehirGirisi) dugum(h, "Doğu 3")), yarali, false);
            List<AcilArac> ekip = s.getKaza().getEkip();
            assertEquals(yarali ? 2 : 1, ekip.size());
            assertTrue(ekip.get(0) instanceof Polis);
            assertEquals(yarali, ekip.get(ekip.size() - 1) instanceof Ambulans);
        }
    }

    /** Kazalı araç, kaza olabilecek en yakın yerde yanıyor; ekip hangi sırayla dizilirse dizilsin sığar ve varmış sayılır. */
    @Test
    void yananKaza_itfaiyeDeGelir_ekipHerSiradaVarmisSayilir() {
        int[][] siralar = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
        for (int[] sira : siralar) {
            Simulasyon sim = sehirKur(true);
            Harita h = sim.getHarita();
            Serit s = h.seritBul(dugum(h, "K20"), dugum(h, "K21"));
            Arac kazali = aracKoy(sim, s, Simulasyon.KAZA_EN_AZ_KONUM, (SehirGirisi) dugum(h, "Doğu 3"));
            sim.kazaYaptir(kazali, true, true);
            Kaza kaza = s.getKaza();
            assertTrue(kazali.isYaniyor());
            assertEquals(3, kaza.getEkip().size());
            assertTrue(kaza.getEkip().get(2) instanceof Itfaiye, "polis ve ambulansın yanında itfaiye");

            double on = kaza.getSeritKonumu();
            for (int i : sira) {
                assertFalse(kaza.ekipVardiMi(), "ekip tamamlanmadan müdahale başlamaz");
                AcilArac e = kaza.getEkip().get(i);
                e.seriteGir(s, on);
                on -= e.getUzunluk() + Serit.GUVENLI_MESAFE;
            }
            assertTrue(on + Serit.GUVENLI_MESAFE >= 0, "ekibin kuyruğu kavşağa taşmaz");
            assertTrue(kaza.ekipVardiMi(), "en arkadaki de varmış sayılır");
        }
    }

    /** Yanan kaza baştan sona: üç araç da üssünden gelir, müdahale biter, şerit açılır, ekip döner. */
    @Test
    void yananKaza_ekipTamamlanincaKalkar_seritAcilir() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Serit s = h.seritBul(dugum(h, "K20"), dugum(h, "K21"));
        Arac kazali = aracKoy(sim, s, 150, (SehirGirisi) dugum(h, "Doğu 3"));
        sim.kazaYaptir(kazali, true, true);
        Kaza kaza = s.getKaza();

        for (double t = 0; t < 90 && !kaza.ekipVardiMi(); t += DT) {
            sim.adim(DT);
        }
        assertTrue(kaza.ekipVardiMi(), "polis, ambulans ve itfaiye varır");
        assertTrue(s.isKapali());
        calistir(sim, Kaza.MUDAHALE_SURESI + 0.1);
        assertFalse(kazali.isYaniyor(), "müdahale alevi söndürür");
        cekiciAlanaKadarCalistir(sim, kaza);
        assertFalse(s.isKapali(), "çekici aracı alınca şerit açılır");
        assertEquals(AracDurumu.AYRILDI, kazali.getDurum());
        calistir(sim, 100);
        assertTrue(sim.getAraclar().isEmpty(), "itfaiye dahil ekip üssüne döner");
    }

    /** Arka arkaya kazalarda ekipler birbirini kilitlemez, hiçbir ekip aracı şehirden çıkıp kazayı bekletmez. */
    @Test
    void sikKazalarda_herKazaKisaSuredeKaldirilir() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 6);
        double enUzun = 240;          // çekici de şehrin kenarından normal trafikte gelir
        Map<Kaza, Double> baslangic = new HashMap<>();
        for (int adim = 1; adim < 400 * 30; adim++) {
            sim.adim(DT);
            if (adim % (15 * 30) == 0) {
                sim.kazaOlustur();
            }
            for (Yol y : sim.getHarita().getYollar()) {
                for (Serit s : List.of(y.getGidis(), y.getDonus())) {
                    if (s.getKaza() != null) {
                        baslangic.putIfAbsent(s.getKaza(), sim.getSure());
                        assertTrue(sim.getSure() - baslangic.get(s.getKaza()) < enUzun, s + " kazası kaldırılamadı");
                    }
                }
            }
        }
    }

    /** Uzun koşu: aynı şeritte araçlar üst üste binmez, otopark kapasitesi aşılmaz, trafik akar. */
    @Test
    void uzunSimulasyon_carpismaYok_trafikAkar() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 42);
        int cikan300 = 0;
        for (int adim = 0; adim < 600 * 30; adim++) {
            sim.adim(DT);
            if (adim == 300 * 30) {
                cikan300 = sim.getIstatistik().getCikan();
            }
            for (Yol y : sim.getHarita().getYollar()) {
                ustUsteBinmeYok(y.getGidis());
                ustUsteBinmeYok(y.getDonus());
            }
        }
        Istatistik ist = sim.getIstatistik();
        assertTrue(ist.getCikan() > cikan300 + 50, "son 5 dakikada da araçlar şehirden çıkıyor (kilitlenme yok)");
        assertTrue(ist.getParkEden() > 20);
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            assertTrue(o.doluYerSayisi() <= o.getKapasite());
        }
    }

    /**
     * Acil araçlar, yol verenlerin arasından geçerken, kavşakta dönerken ve birbirleriyle karşılaşırken kimseye değmez;
     * otoparka giren ve çıkan araçlar da buna dahildir.
     */
    @Test
    void acilAraclar_baskaAracaDegmez() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 4);
        for (int adim = 1; adim < 240 * 30; adim++) {
            sim.adim(DT);
            if (adim % (8 * 30) == 0) {
                int id = sim.yeniId();
                sim.acilAracGonder(id % 3 == 0 ? new Polis(id) : id % 3 == 1 ? new Ambulans(id) : new Itfaiye(id));
            }
            if (adim % (25 * 30) == 0) {
                sim.kazaOlustur();
            }
            for (Arac a : sim.getAraclar()) {
                for (Arac b : sim.getAraclar()) {
                    if (a instanceof AcilArac && a != b && b.getDurum() != AracDurumu.PARKTA) {
                        assertFalse(degiyorMu(a, b), "t=" + adim * DT + " " + a + " " + a.getMerkez() + " ile " + b + " " + b.getMerkez());
                    }
                }
            }
        }
    }

    /** Dönük iki gövde kesişiyor mu? Birinin bir kenarı boyunca bakınca gövdelerin izleri ayrıysa kesişmezler. */
    private static boolean degiyorMu(Arac a, Arac b) {
        if (a.getMerkez().uzaklik(b.getMerkez()) > 40) {
            return false;
        }
        for (double aci : new double[] {a.getAci(), a.getAci() + Math.PI / 2, b.getAci(), b.getAci() + Math.PI / 2}) {
            double ara = Math.abs((b.getMerkez().getX() - a.getMerkez().getX()) * Math.cos(aci)
                    + (b.getMerkez().getY() - a.getMerkez().getY()) * Math.sin(aci));
            if (ara >= yariIz(a, aci) + yariIz(b, aci)) {
                return false;
            }
        }
        return true;
    }

    /** Gövdenin, aci yönündeki izinin yarısı (acil araç 10, otomobil 9 birim geniştir; kenarda 0,3 birim pay). */
    private static double yariIz(Arac a, double aci) {
        double genislik = a instanceof AcilArac ? 10 : 9;
        return (a.getUzunluk() / 2 - 0.3) * Math.abs(Math.cos(a.getAci() - aci))
                + (genislik / 2 - 0.3) * Math.abs(Math.sin(a.getAci() - aci));
    }

    private static void ustUsteBinmeYok(Serit s) {
        List<Arac> araclar = s.getAraclar();
        for (int i = 1; i < araclar.size(); i++) {
            Arac on = araclar.get(i - 1);
            Arac arka = araclar.get(i);
            assertTrue(arka.getKonum() <= on.getKonum() - on.getUzunluk() + 1e-6,
                    s + " şeridinde " + arka + " " + on + " ile üst üste bindi");
        }
    }

    @Test
    void akilliIsiklar_ortalamaBeklemeyiAzaltir() {
        double akilli = ortalamaBekleme(true);
        double sabit = ortalamaBekleme(false);
        assertTrue(akilli < sabit, "akıllı: " + akilli + " sn, sabit: " + sabit + " sn");
    }

    private static double ortalamaBekleme(boolean akilliTrafik) {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 7);
        sim.setAkilliTrafik(akilliTrafik);
        calistir(sim, 600);
        return sim.getIstatistik().ortalamaBekleme();
    }

    @Test
    void elektrikKesikken_sarjDurur() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 1);
        Otopark o = sim.getHarita().otoparkBul("Merkez");
        ElektrikliOtomobil e = new ElektrikliOtomobil(1, new Random(1), 5, 0);
        assertTrue(sim.parktakiAraciYukle(o, 0, e, 0, 30));      // 0. yer şarj yeridir
        sim.setElektrikKesik(true);
        calistir(sim, 3);
        assertEquals(5, e.getBatarya());
        sim.setElektrikKesik(false);
        calistir(sim, 3);
        assertTrue(e.getBatarya() > 5);
    }

    @Test
    void geceYarisi_bakiyeYenilenir_oncesindeYenilenmez() {
        Simulasyon sim = sehirKur(true);
        double geceYarisi = 17.5 * Takvim.BIR_SAAT;          // simülasyon 06:30'da başlar
        sim.setSure(geceYarisi - 2);
        Otomobil a = new Otomobil(1, "#fff", 60);
        assertTrue(sim.parktakiAraciYukle(sim.getHarita().otoparkBul("Sahil"), 5, a, sim.getSure(), 10));
        a.setBakiye(7);
        calistir(sim, 1);
        assertEquals(7, a.getBakiye(), "gün değişmeden para yenilenmez");
        calistir(sim, 2);
        assertEquals(Otomobil.GUNLUK_BAKIYE, a.getBakiye());
    }

    @Test
    void klasikModda_kapidaParasiYetmeyenArac_donerVeYonlendirmeSayilir() {
        Simulasyon sim = sehirKur(false);
        Otopark istasyon = sim.getHarita().otoparkBul("İstasyon");
        for (int i = 0; i < 10; i++) {                       // yarısı dolu: ücret 10 ₺ değil 15 ₺
            istasyon.rezerveEt(new Otomobil(1000 + i, "#000", 60));
        }
        Otomobil a = (Otomobil) parkEtmekIsteyenArac(sim);
        a.setBakiye(12);                                     // tabeladaki 10 ₺'ye yeter, güncel ücrete yetmez
        a.setHedef(istasyon);
        sim.yonSec(a);
        for (double t = 0; t < 60 && sim.getIstatistik().getYenidenYonlendirme() == 0; t += DT) {
            sim.adim(DT);
        }
        assertEquals(1, sim.getIstatistik().getYenidenYonlendirme());
        assertTrue(a.getDenenenOtoparklar().contains(istasyon));
        assertEquals(12, a.getBakiye(), "park etmediği için para ödemez");
        assertEquals(0, sim.getIstatistik().getParkEden());
    }

    @Test
    void parasiYetmeyenOtopark_secilmez_hedefOlarakDaKabulEdilmez() {
        Simulasyon sim = sehirKur(true);
        Otomobil a = (Otomobil) parkEtmekIsteyenArac(sim);
        Otopark merkez = sim.getHarita().otoparkBul("Merkez");
        Otopark eski = a.getHedefOtopark();
        a.setBakiye(20);                                     // Merkez 30 ₺
        assertFalse(sim.hedefDegistir(a, merkez));
        assertSame(eski, a.getHedefOtopark());
        assertTrue(merkez.yerIndeksi(a) < 0, "yer de ayrılmaz");

        Otomobil parasiz = new Otomobil(2, "#fff", 60);
        parasiz.setBakiye(5);                                // en ucuz otopark 10 ₺
        parasiz.seriteGir(a.getSerit(), 0);
        assertNull(sim.getOtoparkYonetimi().otoparkSec(parasiz));
    }

    @Test
    void seridinSonunaCokYakinAracta_kazaOlmaz() {
        Simulasyon sim = sehirKur(true);
        Harita h = sim.getHarita();
        Serit s = h.seritBul(dugum(h, "K20"), dugum(h, "K21"));
        double sinir = s.getUzunluk() - Simulasyon.KAZA_SON_PAYI;
        aracKoy(sim, s, sinir + 1, (SehirGirisi) dugum(h, "Doğu 3"));
        assertFalse(sim.kazaOlustur());

        sim.getAraclar().get(0).seriteGir(h.seritBul(dugum(h, "K18"), dugum(h, "K19")), 0);   // ilk aracı uzaklaştır
        s.getAraclar().clear();
        aracKoy(sim, s, sinir - 1, (SehirGirisi) dugum(h, "Doğu 3"));
        assertTrue(sim.kazaOlustur());
    }
}
