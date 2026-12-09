package simulator;

import java.io.File;
import java.util.ArrayList;

import simulator.model.Arac;
import simulator.model.Ayarlar;
import simulator.model.Kamyon;
import simulator.model.Motosiklet;
import simulator.model.Otomobil;
import simulator.model.Otopark;
import simulator.model.OtoparkDoluException;
import simulator.model.SimulasyonSonucu;
import simulator.veri.VeritabaniYoneticisi;

public class TestSenaryolari {

    public static void main(String[] args) {
        test1Ucretler();
        test2DoluOtopark();
        test3OtoparktanCikis();
        test10Veritabani();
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
}
