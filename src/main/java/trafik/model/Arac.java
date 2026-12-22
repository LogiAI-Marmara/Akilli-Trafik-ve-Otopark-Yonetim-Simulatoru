package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Şehirdeki bir araç. Şerit üzerindeki yerini tek bir sayıyla tutar: konum = şeridin başından ön tampona mesafe.
 * Ne kadar ilerleyebileceğini (bosluk) Simulasyon hesaplar; araç da kendi hız kuralına göre ilerler.
 */
public abstract class Arac {
    /** Hızlanma (birim/sn²). */
    public static final double IVME = 60;
    /** Kuru yolda fren gücü (birim/sn²): durma mesafesi = hız² / (2 * fren). */
    public static final double FREN_IVMESI = 120;
    /** Bu hızın altındaki araç "bekliyor" sayılır. */
    public static final double BEKLEME_HIZI = 3;
    /** Otoparkın içinde giderken hızı (birim/sn). */
    public static final double PARK_HIZI = 60;
    /** Hedefine bu kadar yaklaşan araç oraya varmış sayılır (adımlar tam yerinde bitmeyebilir). */
    public static final double VARIS_PAYI = 0.5;
    /** Araç kavşağa ya da otopark girişine bu kadar kala sinyal verir. */
    public static final double SINYAL_MESAFESI = 90;
    /** Acil araca yol verirken yana kayma hızı (birim/sn). */
    public static final double YAN_KAYMA_HIZI = 16;
    /** Kenara çekilen araç şerit ortasından bu kadar sağa, kaldırıma doğru kayar. */
    public static final double KENARA_CEKILME_PAYI = 5.5;
    /** Yol verilen acil araç şerit ortasından yolun orta çizgisine (sola, eksi yöne) kayar. */
    public static final double ORTAYA_KAYMA = -Serit.YOL_ORTASINA_UZAKLIK;

    /** Kaza yapan araç bu kadar sağa savrulur: ortası şeridin kenarına, yarısı kaldırıma gelir. */
    public static final double KAZA_SAVRULMASI = Serit.GENISLIK / 2;
    /** Kazalı aracın yanından geçen otomobil bu kadar sola kayar: sağ kenarı şerit ortasına gelir, karşı şeritten geçene değmez. */
    public static final double KAZAYI_GECME_KAYMASI = -4.5;

    private final int id;
    private final String renk;
    private final double uzunluk;
    private final List<Insan> insanlar = new ArrayList<>();   // şu anda aracın içinde olanlar

    private AracDurumu durum = AracDurumu.YOLDA;
    private Serit serit;
    private double konum;
    private double hiz;
    private boolean frenliyor;
    private HavaDurumu hava = HavaDurumu.ACIK;
    /** Şu anki şeritten sonra sırayla gidilecek şeritler; ilki kavşakta geçilecek şerittir. */
    private List<Serit> rota = new ArrayList<>();

    private Hedef hedef;              // gidilen yer; park ederken ve çıkarken içinde bulunduğu otopark
    private boolean engelli;          // engelli park yerini kullanabilir
    private boolean parkEtmekIstiyor; // park edene ya da şehirden çıkana kadar sürer
    private Eylem amac = Eylem.GEZIYOR;   // otoparka gitmiyorken içindekilerin işi
    private final List<Otopark> denenenOtoparklar = new ArrayList<>();

    private Ziyaret ziyaret;          // park etmişken inenlerin bina ziyareti; yoksa null
    private boolean kazali;           // kaza yaptı, çekici alana kadar yerinde durur
    private boolean yaniyor;          // kazada alev aldı
    private double beklemeSuresi;    // yolculuk boyunca toplam bekleme
    private double durusSuresi;      // şu anki duruşun süresi (hareket edince sıfırlanır)
    private double parkKalanSure;
    private double parkMesafesi;     // otoparka girerken ya da çıkarken park yolunda gidilen mesafe
    private double yanHedef;         // yana kayma hedefi: 0 şerit ortası, artı kenar, eksi yolun ortası
    private double yanKayma;         // şerit ortasından şu anki uzaklık (artı sağa)

    // kavşak geçişi: konum negatifken araç, geldiği şeridin sonundan başlayan bu eğri üzerinde çizilir
    private Serit gecisEskiSerit;
    private Arac kavsaktakiOncu;     // aynı şeritten kavşağa benden hemen önce giren araç
    private Nokta gecisKontrol;
    private double gecisUzunlugu;

    protected Arac(int id, String renk, double uzunluk) {
        this.id = id;
        this.renk = renk;
        this.uzunluk = uzunluk;
    }

    /** Bu aracın kuru yolda çıkabileceği en yüksek hız (birim/sn). */
    public abstract double getMaxHiz();

    /** Ekranda görünen tür adı. */
    public abstract String getTurAdi();

    /** Şarj yeri arıyor mu? Yalnızca bataryası azalan elektrikli araç ister. */
    public boolean sarjIstiyorMu() {
        return false;
    }

    /** Araçtakilerin şu anki işi; hedefe ve duruma bağlıdır. */
    public Eylem getEylem() {
        if (kazali) {
            return Eylem.KAZA_YAPTI;
        }
        if (durum == AracDurumu.PARKA_GIRIYOR) {
            return Eylem.PARK_EDIYOR;
        }
        if (durum == AracDurumu.YOLDA && parkEtmekIstiyor) {
            Otopark o = getHedefOtopark();
            return o == null ? Eylem.YER_ARIYOR : o.getBina() == null ? Eylem.PARK_EDIYOR : o.getBina().getTur().getZiyaret();
        }
        return amac;
    }

    /** Kavşaklar öncelikli araca yeşil yakar. Normal araçlar öncelikli değildir. */
    public boolean oncelikliMi() {
        return false;
    }

    /**
     * Aracı dt saniye ilerletir. bosluk: ön tamponun en fazla gidebileceği mesafe.
     * Hedef hız, bu boşlukta durabileceği en yüksek hızdır (durma mesafesi formülünden: v = kök(2 * fren * boşluk)).
     */
    public void ilerle(double dt, double bosluk) {
        bosluk = Math.max(0, bosluk);
        double hedefHiz = Math.min(getMaxHiz() * hava.getHizKatsayisi(), Math.sqrt(2 * frenIvmesi() * bosluk));
        frenliyor = hedefHiz < hiz || hiz < BEKLEME_HIZI;
        if (hiz < hedefHiz) {
            hiz = Math.min(hedefHiz, hiz + IVME * dt);
        } else {
            hiz = hedefHiz;
        }
        konum += Math.min(hiz * dt, bosluk);
        if (hiz < BEKLEME_HIZI) {
            beklemeSuresi += dt;
            durusSuresi += dt;
        } else {
            durusSuresi = 0;
        }
    }

    /** Şu anki hızla tam fren yapınca durmak için gereken mesafe. */
    public double durmaMesafesi() {
        return hiz * hiz / (2 * frenIvmesi());
    }

    private double frenIvmesi() {
        return FREN_IVMESI * hava.getFrenKatsayisi();
    }

    // ---- Park parası: otomobilin bakiyesi vardır (Otomobil), park etmeyen araçların yoktur ----

    /** Park ücretini ödemeye parası yetiyor mu? */
    public boolean odeyebilirMi(double ucret) {
        return true;
    }

    /** Park ücretini öder. */
    void ode(double ucret) { }

    /** Yeni gün başlayınca para yenilenir. */
    void bakiyeYenile() { }

    // ---- Durum değişiklikleri: yalnızca Simulasyon (aynı paket) çağırır ----

    /** Aracı bir şeride, verilen konuma koyar (şehre girerken ya da otoparktan çıkarken). */
    void seriteGir(Serit yeni, double yeniKonum) {
        serit = yeni;
        konum = yeniKonum;
        hiz = 0;
        durum = AracDurumu.YOLDA;
        gecisEskiSerit = null;
        yeni.aracEkle(this);
    }

    /** Şeridin sonundan sonraki şeride geçer; kavşak içindeki eğriyi hatırlar. */
    void kavsaktanGec() {
        Serit eski = serit;
        Serit yeni = rota.remove(0);
        gecisEskiSerit = eski;
        kavsaktakiOncu = eski.getKavsagaSonGiren();
        eski.setKavsagaSonGiren(this);
        gecisKontrol = eski.gecisKontrolNoktasi(yeni);
        gecisUzunlugu = eski.gecisUzunlugu(yeni);
        double fazla = konum - eski.getUzunluk();
        eski.aracCikar(this);
        serit = yeni;
        konum = fazla - gecisUzunlugu;
        yeni.aracEkle(this);
    }

    /** Otopark girişinde şeritten ayrılıp park yerine kaymaya başlar. */
    void parkaGir() {
        serit.aracCikar(this);
        parkEtmekIstiyor = false;
        durum = AracDurumu.PARKA_GIRIYOR;
        parkMesafesi = 0;
        hiz = 0;
    }

    /** İnsan araca biner: artık haritada görünmez ama aynı nesne olarak aracın listesinde durur. */
    void bindir(Insan i) {
        insanlar.add(i);
    }

    /** Olduğu yerde, kaldırıma doğru savrulmuş durur; kaldırılana kadar hareket etmez. Kenarda sayılır: acil araçlar yanından geçer. */
    void kazaYap() {
        kazali = true;
        hiz = 0;
        yanHedef = KAZA_SAVRULMASI;
        yanKayma = KAZA_SAVRULMASI;
    }

    /** Kazada alev alır; müdahale bitince söner. */
    void setYaniyor(boolean y) { yaniyor = y; }

    void parkEt(double sure) {
        durum = AracDurumu.PARKTA;
        parkKalanSure = sure;
    }

    void parktanCikmayaBasla() {
        durum = AracDurumu.PARKTAN_CIKIYOR;
        amac = Eylem.EVE_DONUYOR;
        parkMesafesi = 0;
    }

    /** Aracı, şerit ortasından hedef kadar uzağa doğru YAN_KAYMA_HIZI ile yana kaydırır. */
    void yanaKay(double dt, double hedef) {
        yanHedef = hedef;
        double adim = YAN_KAYMA_HIZI * dt;
        if (yanKayma < hedef) {
            yanKayma = Math.min(hedef, yanKayma + adim);
        } else {
            yanKayma = Math.max(hedef, yanKayma - adim);
        }
    }

    /** Otoparkın içindeki yolunda (girerken yerine, çıkarken şeride doğru) ilerler; sonuna vardıysa true. */
    boolean parkYolundaIlerle(double dt) {
        double boy = Nokta.yolUzunlugu(parkYolu());
        parkMesafesi = Math.min(boy, parkMesafesi + PARK_HIZI * dt);
        return parkMesafesi >= boy;
    }

    /** Park yolunun sonuna kalan mesafe. */
    double parkYolundaKalan() {
        return Nokta.yolUzunlugu(parkYolu()) - parkMesafesi;
    }

    /** Park süresini azaltır; süre bittiyse true. */
    boolean parkSuresiniAzalt(double dt) {
        parkKalanSure -= dt;
        return parkKalanSure <= 0;
    }

    void sehirdenAyril() {
        if (serit != null) {
            serit.aracCikar(this);
        }
        durum = AracDurumu.AYRILDI;
    }

    /** Aracın izleyeceği rotayı (şu anki şeritten sonraki şeritler) verir. */
    void setRota(List<Serit> yeniRota) { rota = new ArrayList<>(yeniRota); }
    void setHava(HavaDurumu h) { hava = h; }
    void setAmac(Eylem e) { amac = e; }
    void setZiyaret(Ziyaret z) { ziyaret = z; }
    void setHedef(Hedef h) { hedef = h; }
    public void setEngelli(boolean e) { engelli = e; }
    void setParkEtmekIstiyor(boolean istiyor) { parkEtmekIstiyor = istiyor; }
    void otoparkDenendi(Otopark o) { denenenOtoparklar.add(o); }

    // ---- Çizim için konum ve açı ----

    /** Aracın gövde ortasının haritadaki yeri. */
    public Nokta getMerkez() {
        if (durum == AracDurumu.YOLDA) {
            Nokta orta = yoldakiNokta(konum).arasinda(yoldakiNokta(konum - uzunluk), 0.5);
            // aracın baktığı yöne dik, sağa doğru kayar (kavşakta dönerken de gövdeyle birlikte döner)
            double aci = getAci();
            return new Nokta(orta.getX() - Math.sin(aci) * yanKayma, orta.getY() + Math.cos(aci) * yanKayma);
        }
        return Nokta.yolUzerinde(parkYolu(), gidilenParkYolu());
    }

    /** Otoparkta bulunduğu yerle şerit arasındaki yol: girerken şeritten yere, çıkarken yerden şeride doğru. */
    private List<Nokta> parkYolu() {
        Otopark otopark = getHedefOtopark();
        int yer = otopark.yerIndeksi(this);
        return durum == AracDurumu.PARKTAN_CIKIYOR ? otopark.cikisYolu(yer) : otopark.girisYolu(yer, uzunluk);
    }

    /** Park yolunda gidilen mesafe; park etmiş araç yolun sonundadır (kayıttan yüklenen araç bu yolu hiç gitmemiştir). */
    private double gidilenParkYolu() {
        return durum == AracDurumu.PARKTA ? Nokta.yolUzunlugu(parkYolu()) : parkMesafesi;
    }

    /** Otoparkın üst katında mı park etti? Haritada yalnızca zemin kat görünür, bu araç görünmez. */
    public boolean ustKattaMi() {
        Otopark otopark = getHedefOtopark();
        return durum == AracDurumu.PARKTA && otopark.katNo(otopark.yerIndeksi(this)) > 0;
    }

    /** Aracın burnunun baktığı yön (radyan). Yolda arka tampondan ön tampona doğru; otoparkta gittiği yöne, park edince yerine göre. */
    public double getAci() {
        if (durum == AracDurumu.YOLDA) {
            Nokta on = yoldakiNokta(konum);
            Nokta arka = yoldakiNokta(konum - uzunluk);
            return Math.atan2(on.getY() - arka.getY(), on.getX() - arka.getX());
        }
        List<Nokta> yol = parkYolu();
        double mesafe = gidilenParkYolu();
        Otopark otopark = getHedefOtopark();
        int yer = otopark.yerIndeksi(this);
        boolean yerinde = durum == AracDurumu.PARKTA
                || durum == AracDurumu.PARKTAN_CIKIYOR && otopark.katNo(yer) == 0 && mesafe < yol.get(0).uzaklik(yol.get(1));
        if (yerinde) {
            return otopark.parkAcisi(yer);     // yerinden geri geri çıkar
        }
        Nokta on = Nokta.yolUzerinde(yol, Math.min(mesafe + 1, Nokta.yolUzunlugu(yol)));
        Nokta arka = Nokta.yolUzerinde(yol, Math.max(0, mesafe - 1));
        return Math.atan2(on.getY() - arka.getY(), on.getX() - arka.getX());
    }

    /** Şerit üzerindeki k konumunun haritadaki yeri; k negatifse kavşak içindeki eğri ya da eski şerit. */
    private Nokta yoldakiNokta(double k) {
        if (k >= 0 || gecisEskiSerit == null) {
            return serit.konumHesapla(k);
        }
        if (k >= -gecisUzunlugu) {
            return Nokta.egri(gecisEskiSerit.getBitisNoktasi(), gecisKontrol, serit.getBaslangicNoktasi(), 1 + k / gecisUzunlugu);
        }
        // eğrinin de gerisi: geldiği şeridin üzerinde, şerit sonundan geriye doğru
        double geri = -gecisUzunlugu - k;
        return gecisEskiSerit.konumHesapla(gecisEskiSerit.getUzunluk() - geri);
    }

    /**
     * Verilen yer bu aracın şeridinde ve önünde (ya da tam girişinde) mi?
     * Araç oraya mı gidiyor, yoksa önce kavşağa mı; bütün kararlar bu soruyla verilir.
     */
    public boolean onunde(Hedef h) {
        return h.getSerit() == serit && konum <= h.getSeritKonumu() + VARIS_PAYI;
    }

    /** Araç, bu şeritte içinde duracağı hedefine mi gidiyor (kapıya giderken durmaz)? */
    public boolean duragiOnunde() {
        return hedef.durulurMu() && onunde(hedef);
    }

    /** Sinyal: kavşağa ya da otopark girişine SINYAL_MESAFESI kala dönüş yönü (+1 sağ, -1 sol, 0 yok). */
    public int sinyal() {
        if (durum != AracDurumu.YOLDA) {
            return 0;
        }
        if (duragiOnunde() && konum > hedef.getSeritKonumu() - SINYAL_MESAFESI) {
            return 1;
        }
        Serit sonraki = getSonrakiSerit();
        if (sonraki != null && konum > serit.getUzunluk() - SINYAL_MESAFESI) {
            return serit.donusYonu(sonraki);
        }
        return 0;
    }

    public int getId() { return id; }
    public String getRenk() { return renk; }
    public double getUzunluk() { return uzunluk; }
    public AracDurumu getDurum() { return durum; }
    public Serit getSerit() { return serit; }
    public double getKonum() { return konum; }
    public double getHiz() { return hiz; }
    public boolean isFrenliyor() { return frenliyor; }
    /** Kavşakta geçilecek şerit; rota boşsa null. */
    public Serit getSonrakiSerit() { return rota.isEmpty() ? null : rota.get(0); }
    public List<Serit> getRota() { return rota; }
    public Ziyaret getZiyaret() { return ziyaret; }
    public List<Insan> getInsanlar() { return insanlar; }
    public Hedef getHedef() { return hedef; }
    /** Hedef bir otoparksa o otopark, değilse null. */
    public Otopark getHedefOtopark() { return hedef instanceof Otopark o ? o : null; }
    public boolean isKazali() { return kazali; }
    public boolean isYaniyor() { return yaniyor; }
    public boolean isEngelli() { return engelli; }
    public boolean isParkEtmekIstiyor() { return parkEtmekIstiyor; }
    public List<Otopark> getDenenenOtoparklar() { return denenenOtoparklar; }
    public double getBeklemeSuresi() { return beklemeSuresi; }
    public double getDurusSuresi() { return durusSuresi; }
    public double getParkKalanSure() { return parkKalanSure; }
    public double getYanKayma() { return yanKayma; }
    /** Acil araca yol vermek için kenara çekiliyor ya da çekilmiş mi? */
    public boolean isKenarda() { return yanHedef > 0; }
    /** Kenara çekilmesi bitti mi (yanından geçilebilir mi)? */
    boolean tamKenarda() { return yanKayma >= KENARA_CEKILME_PAYI; }
    /** Yolun tam ortasında mı (kenardakilerin yanından geçebilir mi)? */
    boolean tamOrtada() { return yanKayma <= ORTAYA_KAYMA; }
    /** Kazalı aracın yanından geçecek kadar solda mı? */
    boolean kazayiGecebilir() { return yanKayma <= KAZAYI_GECME_KAYMASI; }

    Serit getGecisEskiSerit() { return gecisEskiSerit; }
    Arac getKavsaktakiOncu() { return kavsaktakiOncu; }
    double getGecisUzunlugu() { return gecisUzunlugu; }

    @Override
    public String toString() {
        return getTurAdi() + " #" + id;
    }
}
