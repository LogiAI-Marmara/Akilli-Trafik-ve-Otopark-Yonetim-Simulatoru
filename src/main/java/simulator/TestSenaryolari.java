package simulator;

import java.io.File;
import java.util.ArrayList;

import simulator.model.AdimRaporu;
import simulator.model.AkilliKontrolcu;
import simulator.model.Ambulans;
import simulator.model.Arac;
import simulator.model.Ayarlar;
import simulator.model.Kamyon;
import simulator.model.Kavsak;
import simulator.model.Motosiklet;
import simulator.model.Otomobil;
import simulator.model.Otopark;
import simulator.model.OtoparkDoluException;
import simulator.model.SabitKontrolcu;
import simulator.model.Simulasyon;
import simulator.model.SimulasyonSonucu;
import simulator.model.TrafikIsigi;
import simulator.model.Yol;
import simulator.model.YonlendirmeSistemi;
import simulator.veri.KavsakKaydi;
import simulator.veri.VeritabaniYoneticisi;

public class TestSenaryolari {

    public static void main(String[] args) {
        test1Ucretler();
        test2DoluOtopark();
        test3OtoparktanCikis();
        test4SabitIsik();
        test5KirmizidaGecisYok();
        test6GecisKapasitesi();
        test7Tekrarlanabilirlik();
        test8GecersizAyar();
        test9BitenSimulasyon();
        test10Veritabani();
        test11AkilliKontrolcu();
        test12Ambulans();
        test13Yonlendirme();
        test14UcretCarpani();
        test15KavsakEkleme();
        test16GecersizKavsakOlasiligi();
        test17CokluKavsakAkisi();
        test18KavsaklarTablosu();
    }

    private static void sonucYaz(String ad, boolean gecti) {
        if (gecti) {
            System.out.println("GEÇTİ  " + ad);
        } else {
            System.out.println("KALDI  " + ad);
        }
    }

    // Test 1: 10 adım için Otomobil 100, Motosiklet 50, Kamyon 250 TL.
    private static void test1Ucretler() {
        boolean gecti = new Otomobil(0, 10).ucretHesapla(10) == 100
                && new Motosiklet(0, 10).ucretHesapla(10) == 50
                && new Kamyon(0, 10).ucretHesapla(10) == 250;
        sonucYaz("Test 1 - Ücretler", gecti);
    }

    // Test 2: Kapasitesi 2 olan otoparka 3. araç girmeye çalışınca OtoparkDoluException.
    private static void test2DoluOtopark() {
        Otopark otopark = new Otopark("Otopark 1", 2);
        boolean gecti = false;
        try {
            otopark.aracGir(new Otomobil(0, 10), 0);
            otopark.aracGir(new Otomobil(0, 10), 0);
            otopark.aracGir(new Otomobil(0, 10), 0);
        } catch (OtoparkDoluException e) {
            gecti = !otopark.bosYerVarMi() && otopark.doluYerSayisi() == 2;
        }
        sonucYaz("Test 2 - Dolu otopark", gecti);
    }

    // Test 3: Süresi dolan araç çıkar, yeri boşalır, gelir ücret kadar artar.
    private static void test3OtoparktanCikis() {
        Otopark otopark = new Otopark("Otopark 1", 2);
        Otomobil araba = new Otomobil(0, 10);
        boolean gecti = false;
        try {
            otopark.aracGir(araba, 0);
            boolean erkenCikti = otopark.suresiDolanlariCikar(9).size() > 0;
            ArrayList<Arac> cikanlar = otopark.suresiDolanlariCikar(10);
            gecti = !erkenCikti
                    && cikanlar.size() == 1
                    && otopark.doluYerSayisi() == 0
                    && otopark.getToplamGelir() == 100
                    && araba.getOdenenUcret() == 100
                    && araba.getParkCikisAdimi() == 10;
        } catch (OtoparkDoluException e) {
            gecti = false;
        }
        sonucYaz("Test 3 - Otoparktan çıkış", gecti);
    }

    // Test 4: Yeşil süresi 5 iken ışık tam 5 adımda bir yön değiştirir.
    private static void test4SabitIsik() {
        TrafikIsigi isik = new TrafikIsigi(new SabitKontrolcu(5));
        boolean gecti = isik.kuzeyGuneyYesilMi() && isik.getKalanSure() == 5;

        for (int i = 0; i < 4; i++) {
            isik.adimIlerle(0, 0);
            if (!isik.kuzeyGuneyYesilMi()) {
                gecti = false;
            }
        }

        isik.adimIlerle(0, 0);
        if (isik.kuzeyGuneyYesilMi() || isik.getKalanSure() != 5) {
            gecti = false;
        }

        for (int i = 0; i < 4; i++) {
            isik.adimIlerle(0, 0);
            if (isik.kuzeyGuneyYesilMi()) {
                gecti = false;
            }
        }

        isik.adimIlerle(0, 0);
        if (!isik.kuzeyGuneyYesilMi() || isik.getKalanSure() != 5) {
            gecti = false;
        }

        sonucYaz("Test 4 - Sabit ışık", gecti);
    }

    // Test 5: Kırmızı yöndeki kuyruk o adımda kısalmaz.
    private static void test5KirmizidaGecisYok() {
        Kavsak kavsak = new Kavsak("Kavşak 1", new SabitKontrolcu(5), 2, 0.4);
        kavsak.getKuzeyGuney().aracEkle(new Otomobil(0, 10));
        kavsak.getDoguBati().aracEkle(new Otomobil(0, 10));
        kavsak.getDoguBati().aracEkle(new Otomobil(0, 10));
        kavsak.getDoguBati().aracEkle(new Otomobil(0, 10));

        ArrayList<Arac> gecenler = kavsak.adim(1);
        boolean gecti = gecenler.size() == 1
                && kavsak.getKuzeyGuney().kuyrukUzunlugu() == 0
                && kavsak.getDoguBati().kuyrukUzunlugu() == 3;
        sonucYaz("Test 5 - Kırmızıda geçiş yok", gecti);
    }

    // Test 6: Yeşil yönden bir adımda en fazla gecisKapasitesi kadar araç geçer.
    private static void test6GecisKapasitesi() {
        Kavsak kavsak = new Kavsak("Kavşak 1", new SabitKontrolcu(5), 2, 0.4);
        for (int i = 0; i < 5; i++) {
            kavsak.getKuzeyGuney().aracEkle(new Otomobil(0, 10));
        }

        ArrayList<Arac> gecenler = kavsak.adim(1);
        boolean gecti = gecenler.size() == 2
                && kavsak.getKuzeyGuney().kuyrukUzunlugu() == 3
                && gecenler.get(0).getGecisAdimi() == 1
                && gecenler.get(1).getGecisAdimi() == 1;
        sonucYaz("Test 6 - Geçiş kapasitesi", gecti);
    }

    // Varsayılan ayarlarla simülasyonu sonuna kadar çalıştırıp sonucu döndürür.
    private static SimulasyonSonucu sonucuHesapla() {
        Simulasyon sim = new Simulasyon(new Ayarlar());
        sim.adim(1000);
        return sim.sonucuAl();
    }

    // Test 7: Aynı ayarlarla iki simülasyonun sonuçları aynıdır.
    private static void test7Tekrarlanabilirlik() {
        SimulasyonSonucu a = sonucuHesapla();
        SimulasyonSonucu b = sonucuHesapla();
        boolean gecti = a.getGelenArac() > 0
                && a.getGelenArac() == b.getGelenArac()
                && a.getParkEden() == b.getParkEden()
                && a.getGeriCevrilen() == b.getGeriCevrilen()
                && a.getToplamGelir() == b.getToplamGelir()
                && a.getOrtalamaBekleme() == b.getOrtalamaBekleme()
                && a.getOrtalamaDoluluk() == b.getOrtalamaDoluluk();
        sonucYaz("Test 7 - Tekrarlanabilirlik", gecti);
    }

    // Test 8: gelmeOlasiligi 1.5 olan Ayarlar IllegalArgumentException fırlatır.
    private static void test8GecersizAyar() {
        boolean gecti = false;
        try {
            new Ayarlar(42, 1, 20, 5, 2, 1.5, 5, 30, 100);
        } catch (IllegalArgumentException e) {
            gecti = true;
        }
        sonucYaz("Test 8 - Geçersiz ayar", gecti);
    }

    // Test 9: Biten simülasyonda adim() çağrısı IllegalStateException fırlatır.
    private static void test9BitenSimulasyon() {
        Simulasyon sim = new Simulasyon(new Ayarlar());
        sim.adim(1000);
        boolean gecti = false;
        try {
            sim.adim();
        } catch (IllegalStateException e) {
            gecti = sim.bittiMi();
        }
        sonucYaz("Test 9 - Biten simülasyon", gecti);
    }

    // Test 10: Geçici dosyaya kaydedilen simülasyon geri okunduğunda değerler aynıdır.
    private static void test10Veritabani() {
        File dosya = null;
        VeritabaniYoneticisi vt = null;
        boolean gecti = false;
        try {
            dosya = File.createTempFile("simulator-test", ".db");
            vt = new VeritabaniYoneticisi(dosya.getAbsolutePath());

            Ayarlar ayarlar = new Ayarlar(7, 1, 20, 5, 2, 0.4, 5, 30, 100);
            SimulasyonSonucu yazilan = new SimulasyonSonucu(0, "2026-12-05 14:30", "Sabit", 58, 41, 3, 3210.0, 2.4, 0.85);
            Otomobil icerde = new Otomobil(1, 10);
            icerde.setOtoparkAdi("Otopark 1");
            icerde.setParkGirisAdimi(95);
            ArrayList<Arac> araclar = new ArrayList<Arac>();
            araclar.add(icerde);

            int id = vt.simulasyonKaydet(yazilan, ayarlar);
            vt.parkKayitlariniKaydet(id, araclar);
            vt.ayarlariKaydet(ayarlar);

            ArrayList<SimulasyonSonucu> gecmis = vt.gecmisiGetir();
            SimulasyonSonucu okunan = gecmis.get(0);
            gecti = gecmis.size() == 1
                    && okunan.getId() == id
                    && okunan.getTarih().equals("2026-12-05 14:30")
                    && okunan.getIsikTipi().equals("Sabit")
                    && okunan.getGelenArac() == 58
                    && okunan.getParkEden() == 41
                    && okunan.getGeriCevrilen() == 3
                    && okunan.getToplamGelir() == 3210.0
                    && okunan.getOrtalamaBekleme() == 2.4
                    && okunan.getOrtalamaDoluluk() == 0.85
                    && vt.parkKayitlariniGetir(id).size() == 1
                    && vt.parkKayitlariniGetir(id).get(0).getCikisAdimi() == null
                    && vt.parkKayitlariniGetir(id).get(0).getUcret() == null
                    && vt.sonAyarlariGetir().getSeed() == 7;
        } catch (Exception e) {
            gecti = false;
        } finally {
            if (vt != null) {
                vt.kapat();
            }
            if (dosya != null) {
                dosya.delete();
            }
        }
        sonucYaz("Test 10 - Veritabanı", gecti);
    }

    // Test 11: Akıllı kontrolcü kuyruk 10 iken 8, kuyruk 30 iken üst sınır 10 döndürür.
    private static void test11AkilliKontrolcu() {
        AkilliKontrolcu kontrolcu = new AkilliKontrolcu(3, 10);
        boolean gecti = kontrolcu.ad().equals("Akıllı")
                && kontrolcu.yesilSuresiBelirle(0, 0) == 3
                && kontrolcu.yesilSuresiBelirle(10, 5) == 8
                && kontrolcu.yesilSuresiBelirle(30, 0) == 10;
        sonucYaz("Test 11 - Akıllı kontrolcü", gecti);
    }

    // Test 12: Ambulans kuyruğun başına geçer, otoparka girmez ve ücret ödemez.
    private static void test12Ambulans() {
        Yol yol = new Yol("Kuzey-Güney");
        Otomobil ilkAraba = new Otomobil(0, 10);
        Otomobil ikinciAraba = new Otomobil(0, 10);
        Ambulans ambulans = new Ambulans(0, 10);

        yol.aracEkle(ilkAraba);
        yol.aracEkle(ikinciAraba);
        yol.aracEkle(ambulans);

        ArrayList<Arac> kuyruk = yol.getKuyruk();
        boolean gecti = kuyruk.size() == 3
                && kuyruk.get(0) == ambulans
                && ambulans.oncelikliMi()
                && !ambulans.otoparkaGirerMi()
                && ambulans.ucretHesapla(10) == 0
                && ambulans.tipAdi().equals("Ambulans");
        sonucYaz("Test 12 - Ambulans", gecti);
    }

    // Test 13: Doluluk oranı en düşük otopark seçilir; hepsi doluyken null döner.
    private static void test13Yonlendirme() {
        Otopark yarisiDolu = new Otopark("Otopark 1", 2);
        Otopark bos = new Otopark("Otopark 2", 4);
        ArrayList<Otopark> liste = new ArrayList<Otopark>();
        liste.add(yarisiDolu);
        liste.add(bos);
        YonlendirmeSistemi yonlendirme = new YonlendirmeSistemi();
        boolean gecti = false;
        try {
            yarisiDolu.aracGir(new Otomobil(0, 10), 0);
            boolean bosSecildi = yonlendirme.otoparkSec(liste) == bos;

            yarisiDolu.aracGir(new Otomobil(0, 10), 0);
            for (int i = 0; i < 4; i++) {
                bos.aracGir(new Otomobil(0, 10), 0);
            }
            gecti = bosSecildi && yonlendirme.otoparkSec(liste) == null;
        } catch (OtoparkDoluException e) {
            gecti = false;
        }
        sonucYaz("Test 13 - Yönlendirme sistemi", gecti);
    }

    // Test 14: 10 adımlık otomobil için çarpan 1.5 ise ücret 150 TL olur.
    private static void test14UcretCarpani() {
        Otopark otopark = new Otopark("Otopark 1", 2, 1.5);
        boolean gecti = false;
        try {
            otopark.aracGir(new Otomobil(0, 10), 0);
            otopark.suresiDolanlariCikar(10);
            gecti = otopark.getToplamGelir() == 150;
        } catch (OtoparkDoluException e) {
            gecti = false;
        }
        sonucYaz("Test 14 - Ücret çarpanı", gecti);
    }

    // Test 15: kavsakEkle ile eklenen kavşak listenin sonuna girer; ilk kavşak yerinde kalır.
    private static void test15KavsakEkleme() {
        Simulasyon sim = new Simulasyon(new Ayarlar());
        Kavsak ilk = sim.getKavsaklar().get(0);
        Kavsak yeni = new Kavsak("Kavşak 2", new SabitKontrolcu(5), 2, 0.3);
        sim.kavsakEkle(yeni);
        boolean gecti = sim.getKavsaklar().size() == 2
                && sim.getKavsaklar().get(0) == ilk
                && sim.getKavsaklar().get(1) == yeni
                && yeni.getGelmeOlasiligi() == 0.3;
        sonucYaz("Test 15 - Kavşak ekleme", gecti);
    }

    // Test 16: Gelme olasılığı 1.5 olan kavşak oluşturmak IllegalArgumentException fırlatır.
    private static void test16GecersizKavsakOlasiligi() {
        boolean gecti = false;
        try {
            new Kavsak("Kavşak 2", new SabitKontrolcu(5), 2, 1.5);
        } catch (IllegalArgumentException e) {
            gecti = true;
        }
        sonucYaz("Test 16 - Geçersiz kavşak olasılığı", gecti);
    }

    // Test 17: Kavşak 1'e araç gelmez (olasılık 0), Kavşak 2'ye her yönden her adımda bir araç gelir (olasılık 1).
    // 10 adımda: 20 araç gelir; KG 1-5. adımlarda 1'er, DB 6-10. adımlarda 2'şer geçer, toplam 15.
    // Sonda Kavşak 2'de KG kuyruğu 5, DB kuyruğu 0'dır. Geçenler ortak otoparka girer, yer yettiği için geri çevrilen yoktur.
    private static void test17CokluKavsakAkisi() {
        Ayarlar ayarlar = new Ayarlar(42, 1, 20, 5, 2, 0.0, 5, 30, 100);
        Simulasyon sim = new Simulasyon(ayarlar);
        Kavsak ikinci = new Kavsak("Kavşak 2", new SabitKontrolcu(5), 2, 1.0);
        sim.kavsakEkle(ikinci);
        Kavsak ilk = sim.getKavsaklar().get(0);

        int gecen = 0;
        int ambulans = 0;
        boolean ilkKavsakBos = true;
        ArrayList<AdimRaporu> raporlar = sim.adim(10);
        for (int i = 0; i < raporlar.size(); i++) {
            ArrayList<Arac> gecenler = raporlar.get(i).getGecenler();
            gecen += gecenler.size();
            for (int j = 0; j < gecenler.size(); j++) {
                if (!gecenler.get(j).otoparkaGirerMi()) {
                    ambulans++;
                }
            }
        }
        if (ilk.getKuzeyGuney().kuyrukUzunlugu() != 0 || ilk.getDoguBati().kuyrukUzunlugu() != 0) {
            ilkKavsakBos = false;
        }

        boolean ortakOtopark = true;
        for (int i = 0; i < sim.getParkEdenler().size(); i++) {
            if (!"Otopark 1".equals(sim.getParkEdenler().get(i).getOtoparkAdi())) {
                ortakOtopark = false;
            }
        }

        boolean gecti = ilkKavsakBos
                && sim.sonucuAl().getGelenArac() == 20
                && gecen == 15
                && ikinci.getKuzeyGuney().kuyrukUzunlugu() == 5
                && ikinci.getDoguBati().kuyrukUzunlugu() == 0
                && sim.getToplamGeriCevrilen() == 0
                && sim.getParkEdenler().size() + ambulans == 15
                && ortakOtopark;
        sonucYaz("Test 17 - Çoklu kavşakta araç akışı", gecti);
    }

    // Test 18: kavsaklar tablosuna yazılan düzen aynı sırayla geri okunur; yeniden yazınca eski düzen silinir.
    private static void test18KavsaklarTablosu() {
        File dosya = null;
        VeritabaniYoneticisi vt = null;
        boolean gecti = false;
        try {
            dosya = File.createTempFile("simulator-test", ".db");
            vt = new VeritabaniYoneticisi(dosya.getAbsolutePath());

            ArrayList<Kavsak> kavsaklar = new ArrayList<Kavsak>();
            kavsaklar.add(new Kavsak("Kavşak 2", new SabitKontrolcu(5), 2, 0.3));
            kavsaklar.add(new Kavsak("Kavşak 3", new SabitKontrolcu(5), 2, 0.6));
            vt.kavsaklariKaydet(kavsaklar);

            ArrayList<KavsakKaydi> okunan = vt.kavsaklariGetir();
            boolean ilkOkuma = okunan.size() == 2
                    && okunan.get(0).getAd().equals("Kavşak 2")
                    && okunan.get(0).getGelmeOlasiligi() == 0.3
                    && okunan.get(0).getSira() == 1
                    && okunan.get(1).getAd().equals("Kavşak 3")
                    && okunan.get(1).getGelmeOlasiligi() == 0.6
                    && okunan.get(1).getSira() == 2;

            kavsaklar.remove(1);
            vt.kavsaklariKaydet(kavsaklar);
            boolean ikinciOkuma = vt.kavsaklariGetir().size() == 1;

            vt.kavsaklariKaydet(new ArrayList<Kavsak>());
            gecti = ilkOkuma && ikinciOkuma && vt.kavsaklariGetir().isEmpty();
        } catch (Exception e) {
            gecti = false;
        } finally {
            if (vt != null) {
                vt.kapat();
            }
            if (dosya != null) {
                dosya.delete();
            }
        }
        sonucYaz("Test 18 - Kavşaklar tablosu", gecti);
    }
}
