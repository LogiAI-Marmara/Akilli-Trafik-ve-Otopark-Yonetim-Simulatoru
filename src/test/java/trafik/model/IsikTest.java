package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Işık kararları: sabit süreli sıra, akıllı kontrolde bekleyene göre seçim, ambulans önceliği. */
class IsikTest {

    /** Ortada bir kavşak, üç kapıdan gelen üç şerit (sırası: 0 batı, 1 kuzey, 2 doğu). */
    private Kavsak kavsak;
    private Serit bati, kuzey, dogu;

    private void kur(IsikKontrolcusu kontrolcu) {
        kavsak = new Kavsak("K", new Nokta(200, 200), kontrolcu);
        bati = new Yol(new SehirGirisi("B", new Nokta(0, 200)), kavsak).getGidis();
        kuzey = new Yol(new SehirGirisi("N", new Nokta(200, 0)), kavsak).getGidis();
        dogu = new Yol(new SehirGirisi("D", new Nokta(400, 200)), kavsak).getGidis();
    }

    private void bekle(double saniye) {
        for (double t = 0; t < saniye - 1e-9; t += 0.5) {
            kavsak.guncelle(0.5);
        }
    }

    private void duranAracKoy(Serit s, double konum) {
        new Otomobil(1, "#fff", 60).seriteGir(s, konum);
    }

    @Test
    void sabitSureli_6snYesil_1buckSari_sonraSiradaki() {
        kur(new SabitSureliKontrol());
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati));
        assertEquals(IsikRengi.KIRMIZI, kavsak.isikRengi(kuzey));
        bekle(5.5);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati));
        bekle(0.5);
        assertEquals(IsikRengi.SARI, kavsak.isikRengi(bati));
        bekle(1.5);
        assertEquals(IsikRengi.KIRMIZI, kavsak.isikRengi(bati));
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(kuzey));
    }

    @Test
    void akilli_yesiliEnCokBekleyenYoneVerir() {
        kur(new AkilliKontrol());
        duranAracKoy(kuzey, 100);
        duranAracKoy(dogu, 100);
        duranAracKoy(dogu, 70);
        duranAracKoy(dogu, 40);
        // batı yeşil ama boş: en az 3 sn sonra sarıya geçer, sonra en çok bekleyen doğuya yeşil
        bekle(2.5);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati), "en az yeşil süresi dolmadan değişmez");
        bekle(0.5);
        assertEquals(IsikRengi.SARI, kavsak.isikRengi(bati));
        bekle(1.5);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(dogu));
        assertEquals(IsikRengi.KIRMIZI, kavsak.isikRengi(kuzey));
    }

    @Test
    void akilli_kimseBeklemiyorsaYesilDegismez() {
        kur(new AkilliKontrol());
        bekle(30);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati));
    }

    @Test
    void akilli_yesilYondeAracVarken_enFazla15snSonraBiter() {
        kur(new AkilliKontrol());
        duranAracKoy(bati, bati.getUzunluk() - 10);   // yeşil yönde kavşağa yaklaşan araç (hareket etmiyor)
        duranAracKoy(kuzey, 100);
        bekle(14.5);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati));
        bekle(0.5);
        assertEquals(IsikRengi.SARI, kavsak.isikRengi(bati));
    }

    @Test
    void elektrikKesikken_ilkDuranIlkGecer_veKavsagaTekAracGirer() {
        kur(new AkilliKontrol());
        kavsak.setElektrikKesik(true);
        bekle(Kavsak.SIRA_ANLASMA_SURESI);
        assertEquals(IsikRengi.SONUK, kavsak.isikRengi(bati));
        Arac ilk = cizgideDuranArac(bati, kuzey.karsiSerit(), 5);
        Arac ikinci = cizgideDuranArac(kuzey, bati.karsiSerit(), 3);
        Arac yeni = cizgideDuranArac(dogu, bati.karsiSerit(), 0.5);
        assertTrue(kavsak.gecisIzniVar(bati, ilk));
        assertFalse(kavsak.gecisIzniVar(kuzey, ikinci), "ondan uzun duran var");
        assertFalse(kavsak.gecisIzniVar(dogu, yeni), "henüz durup bakmadı");

        ilk.kavsaktanGec();
        assertFalse(kavsak.gecisIzniVar(kuzey, ikinci), "kavşakta araç varken kimse girmez");
        kavsak.guncelle(0.5);
        ilk.ilerle(100, 100);                               // kavşaktan çıktı
        assertFalse(kavsak.gecisIzniVar(kuzey, ikinci), "kavşak yeni boşaldı");
        bekle(Kavsak.SIRA_ANLASMA_SURESI);
        assertTrue(kavsak.gecisIzniVar(kuzey, ikinci));
    }

    private static Arac cizgideDuranArac(Serit s, Serit sonraki, double durus) {
        Otomobil a = new Otomobil(1, "#fff", 60);
        a.seriteGir(s, s.getUzunluk());
        a.setRota(List.of(sonraki));
        a.ilerle(durus, 0);
        return a;
    }

    @Test
    void ambulansGelenYoneHemenYesilVerilir() {
        kur(new SabitSureliKontrol());
        Ambulans ambulans = new Ambulans(9);
        ambulans.seriteGir(dogu, 20);
        ambulans.setRota(List.of(bati.karsiSerit()));
        bekle(0.5);
        assertEquals(IsikRengi.SARI, kavsak.isikRengi(bati), "yeşil ambulansın yönünde değilse hemen sarıya geçer");
        bekle(1.5);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(dogu));
        bekle(20);
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(dogu), "ambulans şeritteyken yeşil onda kalır");
    }

    /** Batı kolunda yaya geçidi olan kavşak; geçitte sayi kadar yaya bekler. */
    private YayaGecidi gecitKur(int sayi) {
        kavsak.yayaGecidiKur(bati.karsiSerit());
        for (int i = 0; i < sayi; i++) {
            kavsak.getYayaGecidi().yayaGeldi(new Insan(new Random(i), Eylem.ISE_GIDIYOR));
        }
        return kavsak.getYayaGecidi();
    }

    @Test
    void yayaIstegi_kalabalikOluncaYaDaUzunBekleyinceGider() {
        kur(new SabitSureliKontrol());
        YayaGecidi gecit = gecitKur(YayaGecidi.ISTEK_SAYISI - 1);
        assertFalse(gecit.istekVarMi());
        gecit.guncelle(YayaGecidi.ISTEK_SURESI);
        assertTrue(gecit.istekVarMi(), "az kişi ama uzun bekledi");
        assertTrue(gecitKur(YayaGecidi.ISTEK_SAYISI).istekVarMi());
    }

    @Test
    void sabitIsik_yayalariTurSonundaGecirir_butunYonlerKirmizi() {
        kur(new SabitSureliKontrol());
        YayaGecidi gecit = gecitKur(5);
        bekle(2 * 7.5 + 7);                 // batı ve kuzeyin turu, sonra doğu sarıda
        assertFalse(gecit.gecisVarMi(), "sıra son şeritten sonra gelir");
        bekle(0.5);
        assertTrue(gecit.gecisVarMi());
        for (Serit s : List.of(bati, kuzey, dogu)) {
            assertEquals(IsikRengi.KIRMIZI, kavsak.isikRengi(s));
        }
        bekle(YayaGecidi.GECIS_SURESI + 0.5);
        assertFalse(gecit.gecisVarMi());
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(bati), "yayalardan sonra tur baştan başlar");
    }

    @Test
    void akilliIsik_yayalariAracKuyruguylaTartar() {
        kur(new AkilliKontrol());
        YayaGecidi gecit = gecitKur(4);
        for (int i = 0; i < 5; i++) {
            duranAracKoy(kuzey, 130 - 25 * i);
        }
        bekle(5);
        assertFalse(gecit.gecisVarMi());
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(kuzey), "beş araç dört yayadan kalabalık");
        gecit.yayaGeldi(new Insan(new Random(9), Eylem.ISE_GIDIYOR));
        bekle(5);
        assertTrue(gecit.gecisVarMi(), "beş yaya beş aracı beklemez");
    }

    @Test
    void acilAracVarken_yayalaraSiraVerilmez() {
        kur(new AkilliKontrol());
        YayaGecidi gecit = gecitKur(8);
        Ambulans ambulans = new Ambulans(9);
        ambulans.seriteGir(dogu, 20);
        ambulans.setRota(List.of(bati.karsiSerit()));
        bekle(20);
        assertFalse(gecit.gecisVarMi());
        assertEquals(IsikRengi.YESIL, kavsak.isikRengi(dogu));
    }

    @Test
    void elektrikKesikken_yayalarBosKavsaktanGecer_araclarBekler() {
        kur(new AkilliKontrol());
        YayaGecidi gecit = gecitKur(5);
        kavsak.setElektrikKesik(true);
        bekle(Kavsak.SIRA_ANLASMA_SURESI);
        assertTrue(gecit.gecisVarMi());
        Arac a = cizgideDuranArac(dogu, bati.karsiSerit(), 5);
        assertFalse(kavsak.gecisIzniVar(dogu, a));
        bekle(YayaGecidi.GECIS_SURESI);
        assertTrue(kavsak.gecisIzniVar(dogu, a));
    }
}
