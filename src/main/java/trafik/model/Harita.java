package trafik.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Şehrin haritası: kavşaklar, kapılar, yollar ve otoparklar. En kısa rotayı da bulur. */
public class Harita {
    /** Komşu kavşakların yatay ve dikey arası (birim). */
    public static final double SUTUN_ARASI = 260;
    public static final double SATIR_ARASI = 240;
    /** İlk kavşak haritanın sol ve üst kenarından bu kadar içeridedir; son kavşaktan sonra da aynı boşluk kalır. */
    public static final double YAN_BOSLUK = 180;
    public static final double UST_BOSLUK = 130;
    /** Akıllı trafikte şeritteki her araç rotanın maliyetine bu kadar eklenir. */
    public static final double YOGUNLUK_CEZASI = 40;
    /** Tıklanan nokta yaya geçidinin ortasına bu kadar yakınsa o geçit seçilir. */
    public static final double GECIT_SECME_UZAKLIGI = 20;
    /** Tıklanan nokta bir yolun ortasına bu kadar yakınsa o yol seçilir. */
    public static final double YOL_SECME_UZAKLIGI = 16;

    /** Tıklanan nokta kapıya bu kadar yakınsa (kapının etiketi de bu alandadır) o kapı seçilir. */
    public static final double KAPI_SECME_UZAKLIGI = 65;

    private double genislik;
    private double yukseklik;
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

    /** Verilen türdeki ilk bina; yoksa null. */
    public Bina binaBul(BinaTuru tur) {
        for (Bina b : binalar) {
            if (b.getTur() == tur) {
                return b;
            }
        }
        return null;
    }

    /** Verilen türdeki binalardan p noktasına en yakın olanı; yoksa null. */
    public Bina binaBul(BinaTuru tur, Nokta p) {
        Bina enYakin = null;
        for (Bina b : binalar) {
            if (b.getTur() == tur && (enYakin == null || b.getOrta().uzaklik(p) < enYakin.getOrta().uzaklik(p))) {
                enYakin = b;
            }
        }
        return enYakin;
    }

    /**
     * satir x sutun kavşaklı ızgara şehir: komşu kavşaklar yolla bağlıdır, kenara varan her yol bir kapıyla dışarı açılır.
     * Kavşaklar soldan sağa, yukarıdan aşağıya numaralanır (K1, K2...).
     */
    private static Kavsak[][] izgaraKur(Harita h, int satir, int sutun, IsikKontrolcusu kontrolcu) {
        h.genislik = 2 * YAN_BOSLUK + (sutun - 1) * SUTUN_ARASI;
        h.yukseklik = 2 * UST_BOSLUK + (satir - 1) * SATIR_ARASI;
        Kavsak[][] k = new Kavsak[satir][sutun];
        for (int i = 0; i < satir; i++) {
            for (int j = 0; j < sutun; j++) {
                k[i][j] = h.kavsakEkle("K" + (i * sutun + j + 1), YAN_BOSLUK + j * SUTUN_ARASI, UST_BOSLUK + i * SATIR_ARASI, kontrolcu);
            }
        }
        // yatay yollar, sonra dikey yollar
        for (int i = 0; i < satir; i++) {
            for (int j = 0; j + 1 < sutun; j++) {
                h.yolEkle(k[i][j], k[i][j + 1]);
            }
        }
        for (int i = 0; i + 1 < satir; i++) {
            for (int j = 0; j < sutun; j++) {
                h.yolEkle(k[i][j], k[i + 1][j]);
            }
        }
        // kapılar: kuzey ve güneyde her sütun, batı ve doğuda her satır
        for (int j = 0; j < sutun; j++) {
            double x = k[0][j].getKonum().getX();
            h.yolEkle(h.girisEkle("Kuzey " + (j + 1), x, 0), k[0][j]);
            h.yolEkle(h.girisEkle("Güney " + (j + 1), x, h.yukseklik), k[satir - 1][j]);
        }
        for (int i = 0; i < satir; i++) {
            double y = k[i][0].getKonum().getY();
            h.yolEkle(h.girisEkle("Batı " + (i + 1), 0, y), k[i][0]);
            h.yolEkle(h.girisEkle("Doğu " + (i + 1), h.genislik, y), k[i][sutun - 1]);
        }
        return k;
    }

    // Bir bloğu çevreleyen, sağ tarafı bloğa bakan dört şerit. (i, j): bloğun sol üst köşesindeki kavşak.
    private Serit ustKenar(Kavsak[][] k, int i, int j) { return seritBul(k[i][j], k[i][j + 1]); }
    private Serit altKenar(Kavsak[][] k, int i, int j) { return seritBul(k[i + 1][j + 1], k[i + 1][j]); }
    private Serit solKenar(Kavsak[][] k, int i, int j) { return seritBul(k[i + 1][j], k[i][j]); }
    private Serit sagKenar(Kavsak[][] k, int i, int j) { return seritBul(k[i][j + 1], k[i + 1][j + 1]); }

    /** Küçük şehir (TASARIM.md bölüm 2): 12 kavşak, 14 kapı, 4 otopark, 5 bina. Kuralların denendiği şehirdir. */
    public static Harita ornekSehir(IsikKontrolcusu kontrolcu) {
        Harita h = new Harita();
        Kavsak[][] k = izgaraKur(h, 3, 4, kontrolcu);
        h.otoparkEkle("Merkez", h.altKenar(k, 0, 1), 8, 3, 2, 3, 20).setBina(h.binaEkle(BinaTuru.AVM, h.ustKenar(k, 0, 1)));
        h.otoparkEkle("Çarşı", h.ustKenar(k, 1, 0), 6, 2, 1, 0, 15).setBina(h.binaEkle(BinaTuru.KARAKOL, h.altKenar(k, 1, 0)));
        h.otoparkEkle("Hastane", h.sagKenar(k, 1, 2), 8, 2, 3, 2, 25).setBina(h.binaEkle(BinaTuru.HASTANE, h.altKenar(k, 1, 2)));
        h.otoparkEkle("Park", h.ustKenar(k, 0, 2), 6, 2, 1, 2, 15).setBina(h.binaEkle(BinaTuru.OKUL, h.altKenar(k, 0, 2)));
        h.binaEkle(BinaTuru.ITFAIYE, h.seritBul(k[1][3], k[0][3]));

        k[0][3].yayaGecidiKur(h.seritBul(k[0][3], k[0][2]));
        k[1][0].yayaGecidiKur(h.seritBul(k[1][0], k[1][1]));
        k[1][1].yayaGecidiKur(h.seritBul(k[1][1], k[2][1]));
        k[2][3].yayaGecidiKur(h.seritBul(k[2][3], k[2][2]));
        return h;
    }

    /** Uygulamada açılan büyük şehir (TASARIM.md bölüm 2): 48 kavşak, 28 kapı, 8 otopark, 10 bina, 8 yaya geçidi. */
    public static Harita buyukSehir(IsikKontrolcusu kontrolcu) {
        Harita h = new Harita();
        Kavsak[][] k = izgaraKur(h, 6, 8, kontrolcu);
        // her otoparkın bloğunda, öbür yola bakan bir bina: park edenler yola çıkmadan oraya yürür
        h.otoparkEkle("Merkez", h.altKenar(k, 1, 3), 12, 3, 3, 4, 20).setBina(h.binaEkle(BinaTuru.AVM, h.ustKenar(k, 1, 3)));
        h.otoparkEkle("Çarşı", h.ustKenar(k, 2, 2), 10, 2, 2, 2, 15).setBina(h.binaEkle(BinaTuru.KARAKOL, h.altKenar(k, 2, 2)));
        h.otoparkEkle("Hastane", h.sagKenar(k, 3, 5), 12, 2, 4, 2, 25).setBina(h.binaEkle(BinaTuru.HASTANE, h.altKenar(k, 3, 5)));
        h.otoparkEkle("Park", h.altKenar(k, 2, 4), 10, 2, 2, 2, 15).setBina(h.binaEkle(BinaTuru.OKUL, h.ustKenar(k, 2, 4)));
        h.otoparkEkle("Plaza", h.ustKenar(k, 0, 5), 10, 3, 2, 3, 20).setBina(h.binaEkle(BinaTuru.AVM, h.altKenar(k, 0, 5)));
        h.otoparkEkle("Kampüs", h.ustKenar(k, 4, 2), 10, 2, 2, 2, 10).setBina(h.binaEkle(BinaTuru.OKUL, h.altKenar(k, 4, 2)));
        h.otoparkEkle("İstasyon", h.altKenar(k, 0, 1), 10, 2, 2, 2, 15).setBina(h.binaEkle(BinaTuru.KARAKOL, h.ustKenar(k, 0, 1)));
        h.otoparkEkle("Sahil", h.solKenar(k, 3, 0), 10, 2, 3, 2, 15).setBina(h.binaEkle(BinaTuru.HASTANE, h.ustKenar(k, 3, 0)));
        h.binaEkle(BinaTuru.ITFAIYE, h.sagKenar(k, 1, 6));
        h.binaEkle(BinaTuru.ITFAIYE, h.altKenar(k, 4, 4));

        // düğmeli yaya geçitleri: otoparkların yanındaki, insanların çok olduğu kavşaklarda
        k[2][3].yayaGecidiKur(h.seritBul(k[2][3], k[2][4]));
        k[2][4].yayaGecidiKur(h.seritBul(k[2][4], k[3][4]));
        k[3][3].yayaGecidiKur(h.seritBul(k[3][3], k[3][4]));
        k[2][2].yayaGecidiKur(h.seritBul(k[2][2], k[2][3]));
        k[0][5].yayaGecidiKur(h.seritBul(k[0][5], k[0][6]));
        k[1][1].yayaGecidiKur(h.seritBul(k[1][1], k[1][2]));
        k[4][6].yayaGecidiKur(h.seritBul(k[4][6], k[4][5]));
        k[4][2].yayaGecidiKur(h.seritBul(k[4][2], k[4][3]));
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

    public double getGenislik() { return genislik; }
    public double getYukseklik() { return yukseklik; }
    public void setYogunlugaGoreRota(boolean b) { yogunlugaGoreRota = b; }
    public boolean isYogunlugaGoreRota() { return yogunlugaGoreRota; }
    public List<Kavsak> getKavsaklar() { return kavsaklar; }
    public List<SehirGirisi> getGirisler() { return girisler; }
    public List<Yol> getYollar() { return yollar; }
    public List<Bina> getBinalar() { return binalar; }
    public List<Otopark> getOtoparklar() { return otoparklar; }
}
