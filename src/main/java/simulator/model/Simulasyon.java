package simulator.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Random;

public class Simulasyon {
    private Ayarlar ayarlar;
    private Random random;
    private int adimNo = 0;
    private ArrayList<Kavsak> kavsaklar = new ArrayList<Kavsak>();
    private ArrayList<Otopark> otoparklar = new ArrayList<Otopark>();
    private ArrayList<Arac> parkEdenler = new ArrayList<Arac>();
    private YonlendirmeSistemi yonlendirme = new YonlendirmeSistemi();

    private int gelenArac = 0;
    private int toplamGeriCevrilen = 0;
    private int gecenArac = 0;
    private int toplamBekleme = 0;
    private double dolulukToplami = 0;

    public Simulasyon(Ayarlar ayarlar) {
        this(ayarlar, new SabitKontrolcu(ayarlar.getYesilSuresi()));
    }

    public Simulasyon(Ayarlar ayarlar, IsikKontrolcusu kontrolcu) {
        this.ayarlar = ayarlar;
        Arac.sayaciSifirla();
        random = new Random(ayarlar.getSeed());
        kavsaklar.add(new Kavsak("Kavşak 1", kontrolcu,
                ayarlar.getGecisKapasitesi(), ayarlar.getGelmeOlasiligi()));
        double[] carpanlar = {1.5, 1.0, 0.8, 0.8, 0.8};
        for (int i = 1; i <= ayarlar.getOtoparkSayisi(); i++) {
            double carpan = 1.0;
            if (ayarlar.getOtoparkSayisi() > 1) {
                carpan = carpanlar[i - 1];
            }
            otoparklar.add(new Otopark("Otopark " + i, ayarlar.getParkYeriSayisi(), carpan));
        }
    }

    public AdimRaporu adim() {
        if (bittiMi()) {
            throw new IllegalStateException("Simülasyon bitti, yeni adım çalıştırılamaz.");
        }
        adimNo++;
        AdimRaporu rapor = new AdimRaporu(adimNo);

        // 2. Otoparktan çıkış
        for (int i = 0; i < otoparklar.size(); i++) {
            ArrayList<Arac> cikanlar = otoparklar.get(i).suresiDolanlariCikar(adimNo);
            for (int j = 0; j < cikanlar.size(); j++) {
                rapor.cikanEkle(cikanlar.get(j));
                rapor.gelirEkle(cikanlar.get(j).getOdenenUcret());
            }
        }

        // 3. Yeni araç gelişi: önce KG, sonra DB
        for (int i = 0; i < kavsaklar.size(); i++) {
            Kavsak kavsak = kavsaklar.get(i);
            yeniAracGelsinMi(kavsak, kavsak.getKuzeyGuney(), rapor);
            yeniAracGelsinMi(kavsak, kavsak.getDoguBati(), rapor);
        }

        // 4. Kavşak adımı
        ArrayList<Arac> gecenler = new ArrayList<Arac>();
        for (int i = 0; i < kavsaklar.size(); i++) {
            gecenler.addAll(kavsaklar.get(i).adim(adimNo));
        }

        // 5. Otoparka giriş
        for (int i = 0; i < gecenler.size(); i++) {
            Arac arac = gecenler.get(i);
            rapor.gecenEkle(arac);
            gecenArac++;
            toplamBekleme += arac.getGecisAdimi() - arac.getGelisAdimi();
            if (!arac.otoparkaGirerMi()) {
                continue;
            }
            if (otoparkaAl(arac)) {
                rapor.parkEdenEkle(arac);
                parkEdenler.add(arac);
            } else {
                rapor.geriCevrilenEkle(arac);
                toplamGeriCevrilen++;
            }
        }

        dolulukToplami += anlikDoluluk();
        return rapor;
    }

    public ArrayList<AdimRaporu> adim(int n) {
        ArrayList<AdimRaporu> raporlar = new ArrayList<AdimRaporu>();
        for (int i = 0; i < n && !bittiMi(); i++) {
            raporlar.add(adim());
        }
        return raporlar;
    }

    public boolean bittiMi() {
        return adimNo >= ayarlar.getToplamAdim();
    }

    public SimulasyonSonucu sonucuAl() {
        double gelir = 0;
        for (int i = 0; i < otoparklar.size(); i++) {
            gelir += otoparklar.get(i).getToplamGelir();
        }
        double ortalamaBekleme = 0;
        if (gecenArac > 0) {
            ortalamaBekleme = (double) toplamBekleme / gecenArac;
        }
        double ortalamaDoluluk = 0;
        if (adimNo > 0) {
            ortalamaDoluluk = dolulukToplami / adimNo;
        }
        String tarih = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String isikTipi = kavsaklar.get(0).getIsik().getKontrolcu().ad();
        return new SimulasyonSonucu(0, tarih, isikTipi, gelenArac, parkEdenler.size(),
                toplamGeriCevrilen, gelir, ortalamaBekleme, ortalamaDoluluk);
    }

    // Kavşaklar listesine yeni ve bağımsız bir kavşak ekler. Araçlar ortak otoparklara gider.
    public void kavsakEkle(Kavsak k) {
        kavsaklar.add(k);
    }

    public ArrayList<Kavsak> getKavsaklar() { return kavsaklar; }
    public ArrayList<Otopark> getOtoparklar() { return otoparklar; }
    public ArrayList<Arac> getParkEdenler() { return parkEdenler; }
    public int getAdimNo() { return adimNo; }
    public int getToplamGeriCevrilen() { return toplamGeriCevrilen; }
    public Ayarlar getAyarlar() { return ayarlar; }

    private void yeniAracGelsinMi(Kavsak kavsak, Yol yol, AdimRaporu rapor) {
        if (random.nextDouble() >= kavsak.getGelmeOlasiligi()) {
            return;
        }
        double tipSecimi = random.nextDouble();
        int parkSuresi = ayarlar.getMinParkSuresi()
                + random.nextInt(ayarlar.getMaxParkSuresi() - ayarlar.getMinParkSuresi() + 1);
        Arac arac;
        if (tipSecimi < 0.03) {
            arac = new Ambulans(adimNo, parkSuresi);
        } else if (tipSecimi < 0.60) {
            arac = new Otomobil(adimNo, parkSuresi);
        } else if (tipSecimi < 0.85) {
            arac = new Motosiklet(adimNo, parkSuresi);
        } else {
            arac = new Kamyon(adimNo, parkSuresi);
        }
        yol.aracEkle(arac);
        rapor.gelenEkle(arac);
        gelenArac++;
    }

    // YonlendirmeSistemi'nin seçtiği otoparka alır; yer yoksa false döner.
    private boolean otoparkaAl(Arac arac) {
        Otopark otopark = yonlendirme.otoparkSec(otoparklar);
        if (otopark == null) {
            return false;
        }
        try {
            otopark.aracGir(arac, adimNo);
            return true;
        } catch (OtoparkDoluException e) {
            return false;
        }
    }

    private double anlikDoluluk() {
        int dolu = 0;
        int kapasite = 0;
        for (int i = 0; i < otoparklar.size(); i++) {
            dolu += otoparklar.get(i).doluYerSayisi();
            kapasite += otoparklar.get(i).getKapasite();
        }
        return (double) dolu / kapasite;
    }
}
