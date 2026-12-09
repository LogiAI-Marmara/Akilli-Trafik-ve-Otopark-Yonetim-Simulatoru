package simulator.model;

import java.util.ArrayList;

public class Otopark {
    private String ad;
    private ArrayList<ParkYeri> yerler;
    private double toplamGelir;
    private double ucretCarpani;

    public Otopark(String ad, int kapasite) {
        this(ad, kapasite, 1.0);
    }

    public Otopark(String ad, int kapasite, double ucretCarpani) {
        this.ad = ad;
        this.ucretCarpani = ucretCarpani;
        this.toplamGelir = 0;
        this.yerler = new ArrayList<ParkYeri>();
        for (int i = 0; i < kapasite; i++) {
            yerler.add(new ParkYeri(i + 1));
        }
    }

    // Aracı ilk boş yere koyar; boş yer yoksa exception fırlatır.
    public void aracGir(Arac a, int adim) throws OtoparkDoluException {
        for (int i = 0; i < yerler.size(); i++) {
            ParkYeri yer = yerler.get(i);
            if (yer.bosMu()) {
                yer.aracYerlestir(a);
                a.setParkGirisAdimi(adim);
                a.setOtoparkAdi(ad);
                return;
            }
        }
        throw new OtoparkDoluException(ad + " dolu, araç alınamadı: " + a);
    }

    // Süresi dolan araçları çıkarır, ücretlerini hesaplayıp gelire ekler.
    public ArrayList<Arac> suresiDolanlariCikar(int adim) {
        ArrayList<Arac> cikanlar = new ArrayList<Arac>();
        for (int i = 0; i < yerler.size(); i++) {
            ParkYeri yer = yerler.get(i);
            Arac a = yer.getArac();
            if (a != null && adim >= a.getParkGirisAdimi() + a.getParkSuresi()) {
                yer.aracCikar();
                double ucret = a.ucretHesapla(a.getParkSuresi()) * ucretCarpani;
                a.setParkCikisAdimi(adim);
                a.setOdenenUcret(ucret);
                toplamGelir = toplamGelir + ucret;
                cikanlar.add(a);
            }
        }
        return cikanlar;
    }

    public boolean bosYerVarMi() {
        return doluYerSayisi() < yerler.size();
    }

    public int doluYerSayisi() {
        int dolu = 0;
        for (int i = 0; i < yerler.size(); i++) {
            if (!yerler.get(i).bosMu()) {
                dolu++;
            }
        }
        return dolu;
    }

    public int getKapasite() {
        return yerler.size();
    }

    public ParkYeri getYer(int i) {
        return yerler.get(i);
    }

    public double getToplamGelir() {
        return toplamGelir;
    }

    public String getAd() {
        return ad;
    }
}
