package simulator;

import simulator.model.Ayarlar;
import simulator.model.Simulasyon;
import simulator.model.SimulasyonSonucu;

public class TestSenaryolari {
    private static int kalan = 0;

    public static void main(String[] args) {
        test7Tekrarlanabilirlik();
        test8GecersizAyar();
        test9BitenSimulasyon();
        if (kalan > 0) {
            System.exit(1);
        }
    }

    private static void sonucYaz(String ad, boolean gecti) {
        System.out.println((gecti ? "GEÇTİ" : "KALDI") + " - " + ad);
        if (!gecti) {
            kalan++;
        }
    }

    private static SimulasyonSonucu sonucuHesapla() {
        Simulasyon sim = new Simulasyon(new Ayarlar());
        sim.adim(1000);
        return sim.sonucuAl();
    }

    // Aynı ayarlarla iki simülasyonun sonuçları aynı olmalı.
    private static void test7Tekrarlanabilirlik() {
        SimulasyonSonucu a = sonucuHesapla();
        SimulasyonSonucu b = sonucuHesapla();
        boolean ayni = a.getGelenArac() == b.getGelenArac()
                && a.getParkEden() == b.getParkEden()
                && a.getGeriCevrilen() == b.getGeriCevrilen()
                && a.getToplamGelir() == b.getToplamGelir()
                && a.getOrtalamaBekleme() == b.getOrtalamaBekleme()
                && a.getOrtalamaDoluluk() == b.getOrtalamaDoluluk();
        sonucYaz("Test 7: Tekrarlanabilirlik", ayni && a.getGelenArac() > 0);
    }

    // gelmeOlasiligi 1.5 olan Ayarlar oluşturulamamalı.
    private static void test8GecersizAyar() {
        boolean firlatti = false;
        try {
            new Ayarlar(42, 1, 20, 5, 2, 1.5, 5, 30, 100);
        } catch (IllegalArgumentException e) {
            firlatti = true;
        }
        sonucYaz("Test 8: Geçersiz ayar", firlatti);
    }

    // Biten simülasyonda adim() çağrısı IllegalStateException fırlatmalı.
    private static void test9BitenSimulasyon() {
        Simulasyon sim = new Simulasyon(new Ayarlar());
        sim.adim(1000);
        boolean firlatti = false;
        try {
            sim.adim();
        } catch (IllegalStateException e) {
            firlatti = true;
        }
        sonucYaz("Test 9: Biten simülasyon", sim.bittiMi() && firlatti);
    }
}
