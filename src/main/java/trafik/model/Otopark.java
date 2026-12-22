package trafik.model;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Bir şeridin sağ kenarındaki otopark. Bir ya da birkaç katlıdır; her katta ortada araç yolu (koridor), iki yanında karşılıklı iki
 * sıra yer vardır. Girişin hizasında yer yoktur: araçlar buradan koridora girer, insanlar karşıdan yürüyüp çıkar.
 * Katlar koridorun iki ucundaki rampalarla bağlıdır: ilerideki uçtan yukarı çıkılır, gerideki uçtan aşağı inilir.
 * Yerler zemin kattan başlayarak numaralanır, araçlar alttan doldurur. Önce şarj yerleri, sonra engelli yerleri, sonra normal yerler gelir. Yerlerdeki araçlara yalnızca bu sınıfın metotları dokunur; böylece kapasite hiçbir zaman aşılamaz.
 */
public class Otopark implements Hedef {
    /** Bir park yerinin şerit boyunca genişliği ve boyu; araç yere boylamasına girer. */
    public static final double YER_GENISLIGI = 14;
    public static final double YER_BOYU = 24;
    /** İki sıranın arasındaki araç yolunun genişliği. */
    public static final double KORIDOR = 20;
    /** Girişin şerit boyunca genişliği. */
    public static final double GIRIS_GENISLIGI = 22;
    /** Otopark alanı şerit ortasından bu kadar sağda başlar ve bu derinlikte uzanır. */
    public static final double YOLA_UZAKLIK = 11;
    public static final double DERINLIK = 2 * YER_BOYU + KORIDOR;
    /** Rampa koridorun ucundan bu kadar uzar; son RAMPA_DUZLUGU kadarı iki kolun birleştiği, yarım kat yüksekteki düzlüktür. */
    public static final double RAMPA_BOYU = 40;
    public static final double RAMPA_DUZLUGU = 12;
    /** Rampanın iki kolu yan yanadır; her kolun ortası koridorun ortasından bu kadar uzaktadır (eni koridorun yarısı). */
    public static final double RAMPA_KOLU = KORIDOR / 4;
    /** Girişte giren araç ortadan bu kadar geride, çıkan bu kadar ileride durur: yan yana sığarlar. */
    private static final double GIRIS_KOLU = 5;
    /** Yürüme kaldırımının ortası otoparkın arka kenarından bu kadar uzaktadır. */
    public static final double ARKA_KALDIRIM = 6;

    /** Defterde tutulan son kayıt sayısı. */
    public static final int DEFTER_BOYU = 200;
    /** Haritada aynı anda en fazla bu kadar bildirim balonu görünür. */
    public static final int BILDIRIM_SAYISI = 3;

    private final String ad;
    private final Serit serit;
    private final double konum;          // girişin şerit üzerindeki yeri (otoparkın ortası)
    private final double tabanUcret;
    private final int katKapasitesi;     // bir kattaki yer sayısı
    private final ParkYeri[] yerler;     // önce zemin katın yerleri, sonra birinci katın...
    private final LinkedList<OtoparkKaydi> defter = new LinkedList<>();   // en yenisi başta
    private final LinkedList<Bildirim> bildirimler = new LinkedList<>();   // en yenisi başta
    private Bina bina;                   // park edenlerin gittiği yandaki bina; yoksa null
    private boolean kapali = false;
    private double gelir = 0;

    /** Her katta katKapasitesi yer vardır. Toplamın sarjYeri kadarı şarj istasyonudur, engelliYer kadarı engelli araçlarına ayrılır. */
    public Otopark(String ad, Serit serit, double konum, int katKapasitesi, int katSayisi, int engelliYer, int sarjYeri, double tabanUcret) {
        int kapasite = katKapasitesi * katSayisi;
        if (katKapasitesi <= 0 || katSayisi <= 0) {
            throw new IllegalArgumentException("Kat ve yer sayısı pozitif olmalı: " + katSayisi + " x " + katKapasitesi);
        }
        this.ad = ad;
        this.serit = serit;
        this.konum = konum;
        this.tabanUcret = tabanUcret;
        this.katKapasitesi = katKapasitesi;
        this.yerler = new ParkYeri[kapasite];
        for (int i = 0; i < kapasite; i++) {
            YerTipi tip = YerTipi.NORMAL;
            if (i < sarjYeri) {
                tip = YerTipi.SARJ;
            } else if (i < sarjYeri + engelliYer) {
                tip = YerTipi.ENGELLI;
            }
            yerler[i] = new ParkYeri(tip);
        }
    }

    public int getKapasite() {
        return yerler.length;
    }

    public int getKatKapasitesi() {
        return katKapasitesi;
    }

    public int getKatSayisi() {
        return yerler.length / katKapasitesi;
    }

    /** i. yerin katı; zemin kat 0'dır. */
    public int katNo(int i) {
        return i / katKapasitesi;
    }

    /** Katın ekranda görünen adı. */
    public static String katAdi(int kat) {
        return kat == 0 ? "Zemin kat" : kat + ". kat";
    }

    /** Dolu + rezerve yer sayısı. */
    public int doluYerSayisi() {
        int sayi = 0;
        for (ParkYeri y : yerler) {
            if (y.getArac() != null) {
                sayi++;
            }
        }
        return sayi;
    }

    /** Park etmiş (ya da giren/çıkan) araçlar; rezervasyonlar hariç. */
    public List<Arac> iceridekiAraclar() {
        List<Arac> iceridekiler = new ArrayList<>();
        for (ParkYeri y : yerler) {
            if (y.getArac() != null && !y.rezerveMi()) {
                iceridekiler.add(y.getArac());
            }
        }
        return iceridekiler;
    }

    public int bosYerSayisi() {
        return yerler.length - doluYerSayisi();
    }

    public double doluluk() {
        return (double) doluYerSayisi() / yerler.length;
    }

    /** Dinamik ücret: otopark doldukça artar (boşken taban ücret, tam doluyken iki katı). */
    public double guncelUcret() {
        return Math.round(tabanUcret * (1 + doluluk()));
    }

    /** Bu aracın girişte ödeyeceği ücret: yer ayırdıysa o günkü fiyat, ayırmadıysa güncel fiyat. */
    public double ucretFor(Arac a) {
        int yer = yerIndeksi(a);
        return yer >= 0 ? yerler[yer].getAyrilanUcret() : guncelUcret();
    }

    /** Bu aracın park edebileceği boş bir yer var mı? */
    public boolean uygunYerVarMi(Arac a) {
        return bosYerIndeksi(a) >= 0;
    }

    /** Otoparkta şarj yeri var mı? bosOlsun true ise yalnızca boş olanlara bakılır. */
    public boolean sarjYeriVarMi(boolean bosOlsun) {
        for (ParkYeri y : yerler) {
            if (y.getTip() == YerTipi.SARJ && (!bosOlsun || y.getArac() == null)) {
                return true;
            }
        }
        return false;
    }

    /** Araca uygun bir yer ayırır. Yer yoksa ya da otopark kapalıysa false. */
    public boolean rezerveEt(Arac a) {
        if (kapali) {
            return false;
        }
        if (yerIndeksi(a) >= 0) {
            return true;            // zaten bir yeri var
        }
        int bos = bosYerIndeksi(a);
        if (bos < 0) {
            return false;
        }
        yerler[bos].setAyrilanUcret(guncelUcret());
        yerler[bos].setArac(a);
        return true;
    }

    /** Aracın rezervasyonunu (park etmediyse) kaldırır. */
    public void rezervasyonIptal(Arac a) {
        int i = yerIndeksi(a);
        if (i >= 0 && yerler[i].rezerveMi()) {
            yerler[i].setArac(null);
        }
    }

    /**
     * Aracı park ettirir, ücretini alır ve deftere yazar. Rezervasyonu varsa o yere, yoksa ona uygun boş yere.
     * @param zaman giriş anı (simülasyon süresi)
     * @return alınan ücret
     * @throws OtoparkDoluHatasi otopark kapalıysa ya da araca uygun boş yer yoksa
     */
    public double parkEt(Arac a, double zaman) throws OtoparkDoluHatasi {
        if (kapali) {
            throw new OtoparkDoluHatasi(this, ad + " kapalı");
        }
        int yer = yerIndeksi(a);
        if (yer < 0) {
            yer = bosYerIndeksi(a);
        }
        if (yer < 0) {
            throw new OtoparkDoluHatasi(this, ad + " dolu");
        }
        double ucret = ucretFor(a);
        yerler[yer].setArac(a);
        a.ode(ucret);
        gelir += ucret;
        deftereYaz(new OtoparkKaydi(a.toString(), zaman, ucret));
        return ucret;
    }

    /** Araç otoparktan ayrıldı: yeri boşalır, defterdeki kaydına çıkış zamanı yazılır. */
    public void cik(Arac a, double zaman) {
        yerler[yerIndeksi(a)].setArac(null);
        kaydiBul(a).cikti(zaman);
    }

    /** İçerideki aracın defterdeki satırı. Defter kapasiteden çok uzun olduğu için içerideki aracın satırı hep vardır. */
    public OtoparkKaydi kaydiBul(Arac a) {
        for (OtoparkKaydi k : defter) {
            if (k.isIceride() && k.getArac().equals(a.toString())) {
                return k;
            }
        }
        return null;
    }

    /** Satırı giriş zamanına göre yerine koyar (en yenisi başta); defter dolduysa en eski satır silinir. */
    private void deftereYaz(OtoparkKaydi k) {
        int i = 0;
        while (i < defter.size() && defter.get(i).getGiris() > k.getGiris()) {
            i++;
        }
        defter.add(i, k);
        if (defter.size() > DEFTER_BOYU) {
            defter.removeLast();
        }
    }

    /** Kayıttan okunan, çıkmış bir aracın satırını deftere ekler. */
    public void kaydiYukle(OtoparkKaydi k, double cikis) {
        k.cikti(cikis);
        deftereYaz(k);
    }

    /** Kayıttan okunan, hâlâ içeride olan aracı kendi yerine koyar; ücretini girerken ödemişti. */
    void parktakiniYukle(Arac a, int yer, double giris, double ucret) {
        yerler[yer].setArac(a);
        deftereYaz(new OtoparkKaydi(a.toString(), giris, ucret));
    }

    public int yerIndeksi(Arac a) {
        for (int i = 0; i < yerler.length; i++) {
            if (yerler[i].getArac() == a) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Araca uygun ilk boş yer; yoksa -1. Özel yerler (şarj, engelli) önce gelir: engelli aracı normal yere
     * ancak engelli yeri kalmadıysa park eder.
     */
    private int bosYerIndeksi(Arac a) {
        int normal = -1;
        for (int i = 0; i < yerler.length; i++) {
            if (yerler[i].uygunMu(a)) {
                if (yerler[i].getTip() != YerTipi.NORMAL) {
                    return i;
                }
                if (normal < 0) {
                    normal = i;
                }
            }
        }
        return normal;
    }

    public ParkYeri getYer(int i) {
        return yerler[i];
    }

    // ---- Yerleşim: yer sayısından hesaplanır ----

    /** Bir sıradaki yer sayısı. Kattaki yer sayısı tekse yola yakın sıra bir yer uzundur. */
    public int siraBoyu() {
        return (katKapasitesi + 1) / 2;
    }

    /** i. yer koridorun uzak tarafındaki sırada mı? */
    public boolean uzakSiradaMi(int i) {
        return i % katKapasitesi >= siraBoyu();
    }

    /** i. yerin ortası girişin ne kadar ilerisinde (eksi ise gerisinde); sıranın ortasında giriş boşluğu vardır. */
    public double yerIleri(int i) {
        int sutun = i % katKapasitesi % siraBoyu();
        double ileri = (sutun - giristenOnceki() + 0.5) * YER_GENISLIGI;
        return sutun < giristenOnceki() ? ileri - GIRIS_GENISLIGI / 2 : ileri + GIRIS_GENISLIGI / 2;
    }

    /** i. yerin ortası otoparkın yola bakan kenarından ne kadar içeride. */
    public double yerIceri(int i) {
        return uzakSiradaMi(i) ? DERINLIK - YER_BOYU / 2 : YER_BOYU / 2;
    }

    /** Bir sırada girişten önce gelen yer sayısı. */
    private int giristenOnceki() {
        return siraBoyu() / 2;
    }

    /** Otopark alanının şerit boyunca uzunluğu. */
    public double alanUzunlugu() {
        return siraBoyu() * YER_GENISLIGI + GIRIS_GENISLIGI;
    }

    /** Otopark alanının şerit boyunca başladığı konum. */
    public double alanBaslangici() {
        return konum - giristenOnceki() * YER_GENISLIGI - GIRIS_GENISLIGI / 2;
    }

    /** Katlar arasında rampa var mı? */
    public boolean rampaVarMi() {
        return getKatSayisi() > 1;
    }

    /** Rampalar dahil, otoparkın şerit boyunca başladığı konum ve uzunluğu. */
    public double tamBaslangic() {
        return rampaVarMi() ? alanBaslangici() - RAMPA_BOYU : alanBaslangici();
    }

    public double tamUzunluk() {
        return rampaVarMi() ? alanUzunlugu() + 2 * RAMPA_BOYU : alanUzunlugu();
    }

    /** i. park yerinin, kendi katındaki yeri (üst katlar zemin katın tam üstündedir). */
    public Nokta yerKonumu(int i) {
        return serit.kenarNoktasi(konum + yerIleri(i), YOLA_UZAKLIK + yerIceri(i));
    }

    /** Koridorda, girişin ileri kadar ilerisinde ve koridorun ortasından ice kadar içerideki nokta. */
    private Nokta koridorNoktasi(double ileri, double ice) {
        return serit.kenarNoktasi(konum + ileri, YOLA_UZAKLIK + DERINLIK / 2 + ice);
    }

    /**
     * Aracın şeritten i. yere kadar izlediği yolun köşeleri: giriş, koridor, yerin önü, yer. Üst kata giden koridorun
     * ilerideki ucundan rampaya çıkar, düzlükte döner ve üst katın koridoruna varınca haritadan kaybolur.
     */
    List<Nokta> girisYolu(int i, double aracUzunlugu) {
        List<Nokta> yol = new ArrayList<>(List.of(girisNoktasi(aracUzunlugu), serit.konumHesapla(konum - GIRIS_KOLU)));
        if (katNo(i) > 0) {
            double uc = alanBaslangici() + alanUzunlugu() - konum;
            double donus = uc + RAMPA_BOYU - RAMPA_DUZLUGU / 2;
            yol.addAll(List.of(koridorNoktasi(-GIRIS_KOLU, RAMPA_KOLU), koridorNoktasi(donus, RAMPA_KOLU),
                    koridorNoktasi(donus, -RAMPA_KOLU), koridorNoktasi(uc, -RAMPA_KOLU)));
        } else {
            yol.addAll(List.of(koridorNoktasi(-GIRIS_KOLU, 0), koridorNoktasi(yerIleri(i), 0), yerKonumu(i)));
        }
        return yol;
    }

    /** i. yerden şeride çıkan yolun köşeleri. Üst kattan gelen, koridorun gerideki ucunda rampadan inerken görünür. */
    List<Nokta> cikisYolu(int i) {
        Nokta serideCikis = serit.konumHesapla(cikisKonumu());
        if (katNo(i) > 0) {
            double uc = alanBaslangici() - konum;
            double donus = uc - RAMPA_BOYU + RAMPA_DUZLUGU / 2;
            return List.of(koridorNoktasi(uc, -RAMPA_KOLU), koridorNoktasi(donus, -RAMPA_KOLU), koridorNoktasi(donus, RAMPA_KOLU),
                    koridorNoktasi(GIRIS_KOLU, RAMPA_KOLU), serideCikis);
        }
        return List.of(yerKonumu(i), koridorNoktasi(yerIleri(i), 0), koridorNoktasi(GIRIS_KOLU, 0), serideCikis);
    }

    /** Çıkan aracın gövde ortasının şeride vardığı yer. */
    double cikisKonumu() {
        return konum + GIRIS_KOLU;
    }

    /** Otoparktan çıkmakta olan araç var mı? Çıkışta tek sıra vardır: ikincisi yerinde bekler. */
    boolean cikanVarMi() {
        for (Arac a : iceridekiAraclar()) {
            if (a.getDurum() == AracDurumu.PARKTAN_CIKIYOR) {
                return true;
            }
        }
        return false;
    }

    /** Park eden aracın burnunun baktığı yön (radyan): yakın sırada yola, uzak sırada yoldan öteye. */
    double parkAcisi(int i) {
        double sagYon = Math.atan2(serit.getYonX(), -serit.getYonY());
        return uzakSiradaMi(i) ? sagYon : sagYon + Math.PI;
    }

    /**
     * İnenlerin i. yerden otoparkın arkasına yürüdüğü yolun köşeleri: koridordan geçip giriş hizasından çıkarlar.
     * Üst kattakiler merdivenle iner, o hizada görünürler.
     */
    List<Nokta> yurumeYolu(int i) {
        if (katNo(i) > 0) {
            return List.of(koridorNoktasi(0, 0), arkaOrta());
        }
        return List.of(yerKonumu(i), koridorNoktasi(yerIleri(i), 0), koridorNoktasi(0, 0), arkaOrta());
    }

    /** Arkadaki kaldırımın ortası: binaya giden yol buradan ayrılır. */
    public Nokta arkaOrta() {
        return serit.kenarNoktasi(konum, YOLA_UZAKLIK + DERINLIK + ARKA_KALDIRIM);
    }

    /** Girişte bekleyen aracın gövde ortası (ön tamponu tam girişte). */
    public Nokta girisNoktasi(double aracUzunlugu) {
        return serit.konumHesapla(konum - aracUzunlugu / 2);
    }

    /** Nokta otopark alanının (ya da rampalarının) içinde mi? Noktayı şeridin yönüne ve sağına göre ölçeriz. */
    public boolean icindeMi(Nokta p) {
        Nokta bas = serit.getBaslangicNoktasi();
        double dx = p.getX() - bas.getX();
        double dy = p.getY() - bas.getY();
        double ileri = dx * serit.getYonX() + dy * serit.getYonY();
        double sag = -dx * serit.getYonY() + dy * serit.getYonX();
        boolean alanda = ileri >= alanBaslangici() && ileri <= alanBaslangici() + alanUzunlugu()
                && sag >= YOLA_UZAKLIK && sag <= YOLA_UZAKLIK + DERINLIK;
        boolean rampada = ileri >= tamBaslangic() && ileri <= tamBaslangic() + tamUzunluk()
                && Math.abs(sag - YOLA_UZAKLIK - DERINLIK / 2) <= KORIDOR / 2;
        return alanda || rampada;
    }

    void setBina(Bina b) { bina = b; }
    public Bina getBina() { return bina; }
    void setKapali(boolean kapali) { this.kapali = kapali; }

    /** Haritada otoparkın üstünde görünecek haber; yalnızca son BILDIRIM_SAYISI haber tutulur. */
    void bildir(Bildirim b) {
        bildirimler.addFirst(b);
        if (bildirimler.size() > BILDIRIM_SAYISI) {
            bildirimler.removeLast();
        }
    }

    public List<Bildirim> getBildirimler() { return bildirimler; }

    /** Kayıttan geri yüklerken geliri ayarlar. */
    void setGelir(double gelir) { this.gelir = gelir; }
    public List<OtoparkKaydi> getDefter() { return defter; }

    @Override
    public String getAd() { return ad; }
    @Override
    public Serit getSerit() { return serit; }
    @Override
    public double getSeritKonumu() { return konum; }
    @Override
    public boolean durulurMu() { return true; }
    public double getTabanUcret() { return tabanUcret; }
    public boolean isKapali() { return kapali; }
    public double getGelir() { return gelir; }

    @Override
    public String toString() { return ad; }
}
