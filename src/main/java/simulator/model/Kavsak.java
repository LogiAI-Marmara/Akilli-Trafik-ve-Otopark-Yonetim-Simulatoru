package simulator.model;

import java.util.ArrayList;

// ISKELET (Kisi 1)
public class Kavsak {
    private String ad;
    private double gelmeOlasiligi;
    private Yol kuzeyGuney = new Yol("Kuzey-Güney");
    private Yol doguBati = new Yol("Doğu-Batı");
    private TrafikIsigi isik;

    public Kavsak(String ad, IsikKontrolcusu kontrolcu, int gecisKapasitesi, double gelmeOlasiligi) {
        this.ad = ad;
        this.gelmeOlasiligi = gelmeOlasiligi;
        this.isik = new TrafikIsigi(kontrolcu);
    }

    public ArrayList<Arac> adim(int adimNo) {
        return new ArrayList<Arac>();
    }

    public Yol getKuzeyGuney() { return kuzeyGuney; }
    public Yol getDoguBati() { return doguBati; }
    public TrafikIsigi getIsik() { return isik; }
    public double getGelmeOlasiligi() { return gelmeOlasiligi; }
    public String getAd() { return ad; }
}
