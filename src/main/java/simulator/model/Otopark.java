package simulator.model;

import java.util.ArrayList;

// ISKELET (Kisi 2)
public class Otopark {
    private String ad;
    private int kapasite;

    public Otopark(String ad, int kapasite) {
        this.ad = ad;
        this.kapasite = kapasite;
    }

    public void aracGir(Arac a, int adim) throws OtoparkDoluException {
    }

    public ArrayList<Arac> suresiDolanlariCikar(int adim) {
        return new ArrayList<Arac>();
    }

    public boolean bosYerVarMi() {
        return false;
    }

    public int doluYerSayisi() {
        return 0;
    }

    public int getKapasite() {
        return kapasite;
    }

    public ParkYeri getYer(int i) {
        return new ParkYeri(i);
    }

    public double getToplamGelir() {
        return 0;
    }

    public String getAd() {
        return ad;
    }
}
