package simulator.model;

import java.util.ArrayList;

// Kesişen iki yönü (KG ve DB) ve trafik ışığını bir arada yöneten kavşak.
public class Kavsak {
    private String ad;
    private Yol kuzeyGuney;
    private Yol doguBati;
    private TrafikIsigi isik;
    private int gecisKapasitesi;
    private double gelmeOlasiligi;

    public Kavsak(String ad, IsikKontrolcusu kontrolcu, int gecisKapasitesi, double gelmeOlasiligi) {
        if (gelmeOlasiligi < 0.0 || gelmeOlasiligi > 1.0) {
            throw new IllegalArgumentException("Gelme olasılığı 0.0 ile 1.0 arasında olmalı: " + gelmeOlasiligi);
        }
        this.ad = ad;
        this.kuzeyGuney = new Yol("Kuzey-Güney");
        this.doguBati = new Yol("Doğu-Batı");
        this.isik = new TrafikIsigi(kontrolcu);
        this.gecisKapasitesi = gecisKapasitesi;
        this.gelmeOlasiligi = gelmeOlasiligi;
    }

    // Önce yeşil yöndeki araçları geçirir, sonra ışığı bir adım ilerletir.
    public ArrayList<Arac> adim(int adimNo) {
        ArrayList<Arac> gecenler;
        if (isik.kuzeyGuneyYesilMi()) {
            gecenler = kuzeyGuney.araclariGecir(gecisKapasitesi, adimNo);
        } else {
            gecenler = doguBati.araclariGecir(gecisKapasitesi, adimNo);
        }
        isik.adimIlerle(kuzeyGuney.kuyrukUzunlugu(), doguBati.kuyrukUzunlugu());
        return gecenler;
    }

    public Yol getKuzeyGuney() {
        return kuzeyGuney;
    }

    public Yol getDoguBati() {
        return doguBati;
    }

    public TrafikIsigi getIsik() {
        return isik;
    }

    public double getGelmeOlasiligi() {
        return gelmeOlasiligi;
    }

    public String getAd() {
        return ad;
    }
}
