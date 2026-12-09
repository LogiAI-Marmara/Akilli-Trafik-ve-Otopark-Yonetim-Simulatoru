package simulator;

import java.util.ArrayList;

import simulator.model.Arac;
import simulator.model.Kavsak;
import simulator.model.Otomobil;
import simulator.model.SabitKontrolcu;
import simulator.model.TrafikIsigi;

public class TestSenaryolari {

    public static void main(String[] args) {
        test4SabitIsik();
        test5KirmizidaGecisYok();
        test6GecisKapasitesi();
    }

    private static void sonucYaz(String ad, boolean gecti) {
        if (gecti) {
            System.out.println("GEÇTİ  " + ad);
        } else {
            System.out.println("KALDI  " + ad);
        }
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
}
