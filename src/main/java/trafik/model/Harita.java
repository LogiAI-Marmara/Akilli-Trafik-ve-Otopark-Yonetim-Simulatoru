package trafik.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Şehrin haritası: kavşaklar, kapılar, yollar ve otoparklar. En kısa rotayı da bulur. */
public class Harita {
    /** Örnek şehrin genişliği ve yüksekliği (birim); arayüz haritayı buna göre ölçekler. */
    public static final double GENISLIK = 1140;
    public static final double YUKSEKLIK = 740;
    /** Akıllı trafikte şeritteki her araç rotanın maliyetine bu kadar eklenir. */
    public static final double YOGUNLUK_CEZASI = 40;
    /** Tıklanan nokta yaya geçidinin ortasına bu kadar yakınsa o geçit seçilir. */
    public static final double GECIT_SECME_UZAKLIGI = 20;
    /** Tıklanan nokta bir yolun ortasına bu kadar yakınsa o yol seçilir. */
    public static final double YOL_SECME_UZAKLIGI = 16;

    /** Tıklanan nokta kapıya bu kadar yakınsa (kapının etiketi de bu alandadır) o kapı seçilir. */
    public static final double KAPI_SECME_UZAKLIGI = 65;

    private final List<Kavsak> kavsaklar = new ArrayList<>();
    private final List<SehirGirisi> girisler = new ArrayList<>();
    private final List<Yol> yollar = new ArrayList<>();
    private final List<Otopark> otoparklar = new ArrayList<>();
    private final List<Bina> binalar = new ArrayList<>();
    private boolean yogunlugaGoreRota = false;

    public Kavsak kavsakEkle(String ad, double x, double y, IsikKontrolcusu kontrolcu) {
        Kavsak k = new Kavsak(ad, new Nokta(x, y), kontrolcu);
        kavsaklar.add(k);
        return k;
    }

    public SehirGirisi girisEkle(String ad, double x, double y) {
        SehirGirisi g = new SehirGirisi(ad, new Nokta(x, y));
        girisler.add(g);
        return g;
    }

    public Yol yolEkle(Dugum a, Dugum b) {
        Yol y = new Yol(a, b);
        yollar.add(y);
        return y;
    }

    /** Şeridin ortasına katSayisi katlı otopark ekler; yerlerin engelliYer kadarı engelli araçlarına, sarjYeri kadarı şarja ayrılır. */
    public Otopark otoparkEkle(String ad, Serit serit, int katKapasitesi, int katSayisi, int engelliYer, int sarjYeri, double tabanUcret) {
        Otopark o = new Otopark(ad, serit, serit.getUzunluk() / 2, katKapasitesi, katSayisi, engelliYer, sarjYeri, tabanUcret);
        otoparklar.add(o);
        return o;
    }

    /** Şeridin ortasına bina ekler. */
    public Bina binaEkle(BinaTuru tur, Serit serit) {
        Bina b = new Bina(tur, serit);
        serit.setBina(b);
        binalar.add(b);
        return b;
    }

    /** Verilen türdeki bina; yoksa null. */
    public Bina binaBul(BinaTuru tur) {
        for (Bina b : binalar) {
            if (b.getTur() == tur) {
                return b;
            }
        }
        return null;
    }

    /** TASARIM.md bölüm 2'deki şehir: 4x3 ızgara kavşak, 14 kapı, 4 otopark, 5 bina. */
    public static Harita ornekSehir(IsikKontrolcusu kontrolcu) {
        Harita h = new Harita();
        double[] xler = {180, 440, 700, 960};
        double[] yler = {130, 370, 610};
        Kavsak[][] k = new Kavsak[3][4];
        int no = 1;
        for (int satir = 0; satir < 3; satir++) {
            for (int sutun = 0; sutun < 4; sutun++) {
                k[satir][sutun] = h.kavsakEkle("K" + no, xler[sutun], yler[satir], kontrolcu);
                no++;
            }
        }
        // yatay yollar, sonra dikey yollar
        for (int satir = 0; satir < 3; satir++) {
            for (int sutun = 0; sutun < 3; sutun++) {
                h.yolEkle(k[satir][sutun], k[satir][sutun + 1]);
            }
        }
        for (int satir = 0; satir < 2; satir++) {
            for (int sutun = 0; sutun < 4; sutun++) {
                h.yolEkle(k[satir][sutun], k[satir + 1][sutun]);
            }
        }
        // şehrin kenarına varan her yol bir kapıyla dışarı açılır: kuzey ve güneyde her sütun, batı ve doğuda her satır
        for (int sutun = 0; sutun < 4; sutun++) {
            h.yolEkle(h.girisEkle("Kuzey " + (sutun + 1), xler[sutun], 0), k[0][sutun]);
            h.yolEkle(h.girisEkle("Güney " + (sutun + 1), xler[sutun], YUKSEKLIK), k[2][sutun]);
        }
        for (int satir = 0; satir < 3; satir++) {
            h.yolEkle(h.girisEkle("Batı " + (satir + 1), 0, yler[satir]), k[satir][0]);
            h.yolEkle(h.girisEkle("Doğu " + (satir + 1), GENISLIK, yler[satir]), k[satir][3]);
        }

        Otopark merkez = h.otoparkEkle("Merkez", h.seritBul(k[1][2], k[1][1]), 8, 3, 2, 3, 20);   // K7 -> K6
        Otopark carsi = h.otoparkEkle("Çarşı", h.seritBul(k[1][0], k[1][1]), 6, 2, 1, 0, 15);    // K5 -> K6
        Otopark hastane = h.otoparkEkle("Hastane", h.seritBul(k[1][3], k[2][3]), 8, 2, 3, 2, 25);  // K8 -> K12
        Otopark park = h.otoparkEkle("Park", h.seritBul(k[0][2], k[0][3]), 6, 2, 1, 2, 15);     // K3 -> K4

        // her otoparkın bloğunda, öbür yola bakan bir bina: park edenler yola çıkmadan oraya yürür
        merkez.setBina(h.binaEkle(BinaTuru.AVM, h.seritBul(k[0][1], k[0][2])));    // K2 -> K3
        carsi.setBina(h.binaEkle(BinaTuru.KARAKOL, h.seritBul(k[2][1], k[2][0])));         // K10 -> K9
        hastane.setBina(h.binaEkle(BinaTuru.HASTANE, h.seritBul(k[2][3], k[2][2])));   // K12 -> K11
        park.setBina(h.binaEkle(BinaTuru.OKUL, h.seritBul(k[1][3], k[1][2])));         // K8 -> K7
        h.binaEkle(BinaTuru.ITFAIYE, h.seritBul(k[1][3], k[0][3]));                    // K8 -> K4

        // yaya geçitleri: otoparkların yanındaki, insanların çok olduğu dört kavşakta
        k[0][3].yayaGecidiKur(h.seritBul(k[0][3], k[0][2]));   // K4, Park
        k[1][0].yayaGecidiKur(h.seritBul(k[1][0], k[1][1]));   // K5, Çarşı
        k[1][1].yayaGecidiKur(h.seritBul(k[1][1], k[2][1]));   // K6, Şehir Parkı
        k[2][3].yayaGecidiKur(h.seritBul(k[2][3], k[2][2]));   // K12, Hastane
        return h;
    }

    /** a'dan b'ye giden şerit; yoksa null. */
    public Serit seritBul(Dugum a, Dugum b) {
        for (Serit s : a.getCikanSeritler()) {
            if (s.getBitis() == b) {
                return s;
            }
        }
        return null;
    }

    /** s şeridinin sonundan devam edilebilecek şeritler (U dönüşü hariç). Kapıda biten şeritten devam yoktur. */
    public List<Serit> devamSeritleri(Serit s) {
        List<Serit> sonuc = new ArrayList<>();
        if (s.getBitis() instanceof SehirGirisi) {
            return sonuc;
        }
        for (Serit d : s.getBitis().getCikanSeritler()) {
            if (d.getBitis() != s.getBaslangic()) {
                sonuc.add(d);
            }
        }
        return sonuc;
    }

    /**
     * a aracının, başlangıç şeridinin sonundan hedefin şeridine gidebileceği en kısa rota (hedefin şeridi dahil); yoksa null.
     * Dijkstra: şeritleri düğüm sayarak en ucuz yolu bulur.
     * Her turda henüz işlenmemişler içinde en düşük maliyetli şerit seçilir ve devam şeritlerinin maliyeti güncellenir.
     * Hedefin şeridine ulaşınca 'onceki' bağlantılarından rota geri çıkarılır.
     */
    public List<Serit> rotaBul(Serit baslangic, Hedef hedef, Arac a) {
        Map<Serit, Double> maliyet = new HashMap<>();
        Map<Serit, Serit> onceki = new HashMap<>();
        List<Serit> islenecek = new ArrayList<>();
        maliyet.put(baslangic, 0.0);
        islenecek.add(baslangic);

        while (!islenecek.isEmpty()) {
            Serit s = islenecek.get(0);
            for (Serit aday : islenecek) {
                if (maliyet.get(aday) < maliyet.get(s)) {
                    s = aday;
                }
            }
            islenecek.remove(s);

            if (s != baslangic && s == hedef.getSerit()) {
                List<Serit> rota = new ArrayList<>();
                for (Serit r = s; r != baslangic; r = onceki.get(r)) {
                    rota.add(0, r);
                }
                return rota;
            }
            for (Serit d : devamSeritleri(s)) {
                if (!d.girilebilirMi(a)) {
                    continue;
                }
                double yeni = maliyet.get(s) + seritMaliyeti(d);
                if (!maliyet.containsKey(d) || yeni < maliyet.get(d)) {
                    maliyet.put(d, yeni);
                    onceki.put(d, s);
                    if (!islenecek.contains(d)) {
                        islenecek.add(d);
                    }
                }
            }
        }
        return null;
    }

    private double seritMaliyeti(Serit s) {
        double m = s.getUzunluk();
        if (yogunlugaGoreRota) {
            m += s.getAraclar().size() * YOGUNLUK_CEZASI;
        }
        return m;
    }

    /** Rotadaki şeritlerin toplam uzunluğu. */
    public double rotaUzunlugu(List<Serit> rota) {
        double toplam = 0;
        for (Serit s : rota) {
            toplam += s.getUzunluk();
        }
        return toplam;
    }

    /** Tıklanan noktaya YOL_SECME_UZAKLIGI'ndan yakın yol; yoksa null. */
    public Yol yolBul(Nokta p) {
        for (Yol y : yollar) {
            if (y.noktayaUzaklik(p) < YOL_SECME_UZAKLIGI) {
                return y;
            }
        }
        return null;
    }

    /** Adı verilen yol (kayıt dosyasından okurken); yoksa null. */
    public Yol yolBul(String ad) {
        for (Yol y : yollar) {
            if (y.getAd().equals(ad)) {
                return y;
            }
        }
        return null;
    }

    /** Tıklanan noktaya KAPI_SECME_UZAKLIGI'ndan yakın kapı; yoksa null. */
    public SehirGirisi kapiBul(Nokta p) {
        for (SehirGirisi g : girisler) {
            if (g.getKonum().uzaklik(p) < KAPI_SECME_UZAKLIGI) {
                return g;
            }
        }
        return null;
    }

    /** Tıklanan noktadaki otopark; yoksa null. */
    public Otopark otoparkBul(Nokta p) {
        for (Otopark o : otoparklar) {
            if (o.icindeMi(p)) {
                return o;
            }
        }
        return null;
    }

    /** Adı verilen otopark; yoksa null. */
    public Otopark otoparkBul(String ad) {
        for (Otopark o : otoparklar) {
            if (o.getAd().equals(ad)) {
                return o;
            }
        }
        return null;
    }

    /** Bütün yaya geçitleri. */
    public List<YayaGecidi> getYayaGecitleri() {
        List<YayaGecidi> gecitler = new ArrayList<>();
        for (Kavsak k : kavsaklar) {
            if (k.getYayaGecidi() != null) {
                gecitler.add(k.getYayaGecidi());
            }
        }
        return gecitler;
    }

    /** Tıklanan noktaya GECIT_SECME_UZAKLIGI'ndan yakın yaya geçidi; yoksa null. */
    public YayaGecidi yayaGecidiBul(Nokta p) {
        for (YayaGecidi g : getYayaGecitleri()) {
            if (g.getOrta().uzaklik(p) < GECIT_SECME_UZAKLIGI) {
                return g;
            }
        }
        return null;
    }

    public void setYogunlugaGoreRota(boolean b) { yogunlugaGoreRota = b; }
    public boolean isYogunlugaGoreRota() { return yogunlugaGoreRota; }
    public List<Kavsak> getKavsaklar() { return kavsaklar; }
    public List<SehirGirisi> getGirisler() { return girisler; }
    public List<Yol> getYollar() { return yollar; }
    public List<Bina> getBinalar() { return binalar; }
    public List<Otopark> getOtoparklar() { return otoparklar; }
}
