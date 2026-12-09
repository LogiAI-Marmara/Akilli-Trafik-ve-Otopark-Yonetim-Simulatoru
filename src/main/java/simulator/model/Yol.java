package simulator.model;

import java.util.ArrayList;

// ISKELET (Kisi 1)
public class Yol {
    private String ad;

    public Yol(String ad) {
        this.ad = ad;
    }

    public void aracEkle(Arac a) {
    }

    public ArrayList<Arac> araclariGecir(int kapasite, int adim) {
        return new ArrayList<Arac>();
    }

    public int kuyrukUzunlugu() {
        return 0;
    }

    public ArrayList<Arac> getKuyruk() {
        return new ArrayList<Arac>();
    }

    public String getAd() {
        return ad;
    }
}
