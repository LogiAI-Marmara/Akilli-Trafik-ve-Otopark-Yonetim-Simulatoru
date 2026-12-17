package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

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
}
