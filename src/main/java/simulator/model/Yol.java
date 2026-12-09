package simulator.model;

import java.util.ArrayList;

// Kavşağa gelen bir yönün araç kuyruğunu tutar.
public class Yol {
    private String ad;
    private ArrayList<Arac> kuyruk;

    public Yol(String ad) {
        this.ad = ad;
        this.kuyruk = new ArrayList<Arac>();
    }

    // Öncelikli araçları kuyruğun başına, diğerlerini sonuna ekler.
    public void aracEkle(Arac a) {
        if (a.oncelikliMi()) {
            kuyruk.add(0, a);
        } else {
            kuyruk.add(a);
        }
    }

    // Kuyruğun başından en fazla kapasite kadar aracı çıkarır ve geçiş adımını kaydeder.
    public ArrayList<Arac> araclariGecir(int kapasite, int adim) {
        ArrayList<Arac> gecenler = new ArrayList<Arac>();
        for (int i = 0; i < kapasite && !kuyruk.isEmpty(); i++) {
            Arac gecen = kuyruk.remove(0);
            gecen.setGecisAdimi(adim);
            gecenler.add(gecen);
        }
        return gecenler;
    }

    public int kuyrukUzunlugu() {
        return kuyruk.size();
    }

    // Kuyruğun kopyasını döndürür.
    public ArrayList<Arac> getKuyruk() {
        return new ArrayList<Arac>(kuyruk);
    }

    public String getAd() {
        return ad;
    }
}
