package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Tek yönlü şerit: bir düğümden diğerine giden düz çizgi.
 * Üzerindeki araçlar öndekinden arkadakine sıralı tutulur; araçlar birbirini geçmediği için sıra bozulmaz.
 */
public class Serit {
    /** Araçlar arasında bırakılan boşluk. */
    public static final double GUVENLI_MESAFE = 6;
    /** Bir şeridin genişliği. Yol iki şeritten oluşur. */
    public static final double GENISLIK = 14;
    /** Şerit ortası, yol ortasından bu kadar sağdadır (şeridin yarısı). */
    public static final double YOL_ORTASINA_UZAKLIK = GENISLIK / 2;
    /** İki şeridin yön çarpımı bundan büyükse geçiş dönüş sayılır (yaklaşık 30 dereceden keskin). */
    public static final double DONUS_ESIGI = 0.5;

    private final Yol yol;
    private final Dugum baslangic;
    private final Dugum bitis;
    private final Nokta baslangicNoktasi;
    private final Nokta bitisNoktasi;
    private final double yonX;   // ilerleme yönü (birim vektör)
    private final double yonY;
    private final double uzunluk;
    private final List<Arac> araclar = new ArrayList<>();
    private Bina bina;              // sağ kenarında bina yoksa null
    private Kaza kaza;              // şeritte kaza yoksa null
    private boolean acilYolu;       // görevdeki bir acil araç bu şeritte ya da buradan geçecek
    private Arac kavsagaSonGiren;   // bu şeritten kavşağa en son giren araç

    /** Şeridin geometrisini hesaplar ve kendini iki düğüme tanıtır. */
    Serit(Yol yol, Dugum baslangic, Dugum bitis) {
        this.yol = yol;
        this.baslangic = baslangic;
        this.bitis = bitis;
        Nokta a = baslangic.getKonum();
        Nokta b = bitis.getKonum();
        double boy = a.uzaklik(b);
        yonX = (b.getX() - a.getX()) / boy;
        yonY = (b.getY() - a.getY()) / boy;
        // sağ taraf (-yonY, yonX) yönündedir; düğüm tarafında yarıçap kadar kısaltılır
        double sagX = -yonY * YOL_ORTASINA_UZAKLIK;
        double sagY = yonX * YOL_ORTASINA_UZAKLIK;
        double r1 = baslangic.getYaricap();
        double r2 = bitis.getYaricap();
        baslangicNoktasi = new Nokta(a.getX() + yonX * r1 + sagX, a.getY() + yonY * r1 + sagY);
        bitisNoktasi = new Nokta(b.getX() - yonX * r2 + sagX, b.getY() - yonY * r2 + sagY);
        uzunluk = boy - r1 - r2;
        baslangic.cikanSeritEkle(this);
        bitis.gelenSeritEkle(this);
    }

    /** Şeridin başından mesafe kadar ilerideki nokta. */
    public Nokta konumHesapla(double mesafe) {
        return kenarNoktasi(mesafe, 0);
    }

    /** Şeridin başından mesafe kadar ileride, şeridin sagaUzaklik kadar sağındaki nokta. */
    public Nokta kenarNoktasi(double mesafe, double sagaUzaklik) {
        return new Nokta(baslangicNoktasi.getX() + yonX * mesafe - yonY * sagaUzaklik,
                         baslangicNoktasi.getY() + yonY * mesafe + yonX * sagaUzaklik);
    }

    /** Aracı konumuna göre doğru sıraya yerleştirir. */
    void aracEkle(Arac a) {
        int i = 0;
        while (i < araclar.size() && araclar.get(i).getKonum() >= a.getKonum()) {
            i++;
        }
        araclar.add(i, a);
    }

    void setKavsagaSonGiren(Arac a) {
        kavsagaSonGiren = a;
    }

    Arac getKavsagaSonGiren() {
        return kavsagaSonGiren;
    }

    void aracCikar(Arac a) {
        araclar.remove(a);
    }

    /** a'nın hemen önündeki araç; a en öndeyse null. */
    public Arac ondekiArac(Arac a) {
        int i = araclar.indexOf(a);
        return (i > 0) ? araclar.get(i - 1) : null;
    }

    /** Kavşağa en yakın araç; şerit boşsa null. */
    public Arac ilkArac() {
        return araclar.isEmpty() ? null : araclar.get(0);
    }

    /** Şeridin en arkasındaki (girişe en yakın) araç; şerit boşsa null. */
    public Arac sonArac() {
        return araclar.isEmpty() ? null : araclar.get(araclar.size() - 1);
    }

    /**
     * Şeritte bir araç daha sığar mı? Şeritteki araçlar ön öne dizilse kaplayacakları yer
     * (boy + güvenlik mesafesi) ile yeni aracın yeri toplamı şerit uzunluğunu geçmemeli.
     * Kavşak buna bakar: yer yoksa araç kavşağa girmez, böylece kavşağın içinde sıkışıp kalmaz.
     */
    public boolean yerVarMi(double aracUzunlugu) {
        double dolu = 0;
        for (Arac a : araclar) {
            dolu += a.getUzunluk() + GUVENLI_MESAFE;
        }
        return dolu + aracUzunlugu <= uzunluk;
    }

    /** [bas, son] aralığında (güvenlik payıyla birlikte) hiç araç yok mu? Araç [konum - uzunluk, konum] aralığını kaplar. */
    public boolean bosMu(double bas, double son) {
        for (Arac a : araclar) {
            double arka = a.getKonum() - a.getUzunluk();
            if (a.getKonum() + GUVENLI_MESAFE > bas && arka - GUVENLI_MESAFE < son) {
                return false;
            }
        }
        return true;
    }

    /** Yerinde bekleyen (neredeyse duran) araç sayısı: akıllı ışık bunu kullanır. */
    public int bekleyenAracSayisi() {
        int sayi = 0;
        for (Arac a : araclar) {
            if (a.getHiz() < Arac.BEKLEME_HIZI) {
                sayi++;
            }
        }
        return sayi;
    }

    /** Şeridin son 'mesafe' kadarlık kısmında araç var mı? */
    public boolean kavsagaYaklasanVar(double mesafe) {
        for (Arac a : araclar) {
            if (a.getKonum() > uzunluk - mesafe) {
                return true;
            }
        }
        return false;
    }

    /** Yatay şerit mi (ızgara haritada şeritler ya yatay ya dikeydir)? */
    public boolean yatayMi() {
        return Math.abs(yonX) > Math.abs(yonY);
    }

    /**
     * Bu şeritten sonrakine geçerken çizilen eğrinin kontrol noktası:
     * iki şeridin doğrularının kesiştiği köşe. Düz gidişte köşe yoktur; iki noktanın ortası alınır ki araç hep aynı hızla
     * ilerlesin.
     */
    public Nokta gecisKontrolNoktasi(Serit sonraki) {
        Nokta a = bitisNoktasi;
        Nokta b = sonraki.baslangicNoktasi;
        if (yatayMi() == sonraki.yatayMi() && donusYonu(sonraki) == 0 && sonraki != karsiSerit()) {
            return a.arasinda(b, 0.5);
        }
        if (yatayMi()) {
            return new Nokta(b.getX(), a.getY());
        }
        return new Nokta(a.getX(), b.getY());
    }

    /** Kavşak içindeki eğrinin yaklaşık uzunluğu: köşeye kadar + köşeden sonra. */
    public double gecisUzunlugu(Serit sonraki) {
        Nokta k = gecisKontrolNoktasi(sonraki);
        return bitisNoktasi.uzaklik(k) + k.uzaklik(sonraki.baslangicNoktasi);
    }

    /** Sonraki şeride geçerken dönüş: +1 sağa, -1 sola, 0 düz. */
    public int donusYonu(Serit sonraki) {
        double carpim = yonX * sonraki.yonY - yonY * sonraki.yonX;
        if (carpim > DONUS_ESIGI) return 1;
        if (carpim < -DONUS_ESIGI) return -1;
        return 0;
    }

    /** Aynı yolun öbür yönü. */
    public Serit karsiSerit() {
        return yol.getGidis() == this ? yol.getDonus() : yol.getGidis();
    }

    /** Yol kapalıysa ya da bu şeritte kaza varsa kapalıdır. */
    public boolean isKapali() { return yol.isKapali() || kaza != null; }

    /**
     * Bu araç şeride girebilir mi? Kapalı yola yalnızca acil araç, kaza olan şeride yalnızca o kazaya giden ekip girer.
     */
    public boolean girilebilirMi(Arac a) {
        if (kaza != null) {
            return a.getHedef() == kaza;
        }
        return !yol.isKapali() || a.oncelikliMi();
    }

    void setBina(Bina b) { bina = b; }
    public Bina getBina() { return bina; }
    void setAcilYolu(boolean b) { acilYolu = b; }
    boolean isAcilYolu() { return acilYolu; }
    void setKaza(Kaza k) { kaza = k; }
    public Kaza getKaza() { return kaza; }
    public Yol getYol() { return yol; }
    public Dugum getBaslangic() { return baslangic; }
    public Dugum getBitis() { return bitis; }
    public Nokta getBaslangicNoktasi() { return baslangicNoktasi; }
    public Nokta getBitisNoktasi() { return bitisNoktasi; }
    public double getUzunluk() { return uzunluk; }
    public double getYonX() { return yonX; }
    public double getYonY() { return yonY; }
    public List<Arac> getAraclar() { return araclar; }

    @Override
    public String toString() {
        return baslangic.getAd() + "->" + bitis.getAd();
    }
}
