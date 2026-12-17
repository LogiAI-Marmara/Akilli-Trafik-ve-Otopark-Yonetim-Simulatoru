package trafik.model;

/**
 * Işıklı kavşak. Her an gelen şeritlerden yalnızca biri yeşildir (ya da sarıdır), diğerleri kırmızıdır;
 * böylece kavşağın içinde araçların yolları kesişmez. Elektrik kesilince ışıklar söner; o zaman her araç çizgide
 * durur ve ilk duran ilk geçer, kavşağa aynı anda tek araç girer.
 * Yaya geçidi varsa iki yeşilin arasında yayalar geçebilir; o sırada bütün yönler kırmızıdır.
 */
public class Kavsak extends Dugum {
    /** Kavşak alanının yarı genişliği: şeritler kavşak merkezinden bu kadar önce biter. */
    public static final double YARICAP = 22;
    /** Yeşilden sonra sarının yandığı süre (sn). */
    public static final double SARI_SURESI = 1.5;
    /** Sarıda fren yapmayan araç, durma mesafesi kalan yolun bu kadar katından uzunsa geçer. */
    public static final double SARIDA_GECME_KATSAYISI = 2;

    /** Işıklar sönükken araç çizgide en az bu kadar durup bakar (sn). */
    public static final double DUR_BAK_SURESI = 1;
    /** Işıklar sönükken kavşak boşalınca sürücüler sıranın kimde olduğunu anlayana kadar geçen süre (sn). */
    public static final double SIRA_ANLASMA_SURESI = 2;

    private IsikKontrolcusu kontrolcu;
    private boolean elektrikKesik = false;
    private double bosSure = 0;    // kavşağın içi ne zamandır boş
    private int yesilIndeks = 0;   // gelenSeritler listesinde yeşil olan şeridin sırası
    private boolean sari = false;  // true ise yeşil şerit şu an sarı yanıyor
    private YayaGecidi yayaGecidi; // yoksa null
    private boolean yayalarGecti = false;   // son yeşilden sonra yayalara sıra verildi mi
    private double gecenSure = 0;  // şu anki fazın (yeşil ya da sarı) süresi

    public Kavsak(String ad, Nokta konum, IsikKontrolcusu kontrolcu) {
        super(ad, konum);
        this.kontrolcu = kontrolcu;
    }

    @Override
    public double getYaricap() {
        return YARICAP;
    }

    /** Işıkları dt saniye ilerletir. */
    public void guncelle(double dt) {
        bosSure = icerideAracYok() ? bosSure + dt : 0;
        if (yayaGecidi != null) {
            yayaGecidi.guncelle(dt);
        }
        if (yayalarGeciyorMu()) {
            return;                    // başlayan geçiş bitene kadar ışık değişmez
        }
        int acil = acilSeritIndeksi();
        if (elektrikKesik) {
            // ışık yok: istek varsa yayalar kavşağın ilk boş anında geçer
            if (yayaGecidi != null && yayaGecidi.istekVarMi() && acil < 0 && bosSure >= SIRA_ANLASMA_SURESI) {
                yayaGecidi.gecisiBaslat();
            }
            return;
        }
        gecenSure += dt;
        if (!sari) {
            boolean bitir;
            if (acil >= 0) {
                bitir = acil != yesilIndeks;          // acil araç başka yönde bekliyor: yeşili ona ver
            } else {
                bitir = kontrolcu.yesilBitsinMi(this, gecenSure);
            }
            if (bitir) {
                sari = true;
                gecenSure = 0;
            }
        } else if (gecenSure >= SARI_SURESI && icerideAracYok()) {
            // sarı bitti ve kavşak boşaldı: sıra yayalarda mı, yoksa yeni yeşil mi?
            if (yayaGecidi != null && acil < 0 && !yayalarGecti && kontrolcu.yayalarGecsinMi(this, yayaGecidi)) {
                yayaGecidi.gecisiBaslat();
                yayalarGecti = true;
                return;
            }
            yesilIndeks = (acil >= 0) ? acil : kontrolcu.sonrakiYesil(this);
            sari = false;
            yayalarGecti = false;
            gecenSure = 0;
        }
    }

    private boolean yayalarGeciyorMu() {
        return yayaGecidi != null && yayaGecidi.gecisVarMi();
    }

    /** Kavşaktan çıkan kol şeridinin yoluna düğmeli yaya geçidi koyar. */
    void yayaGecidiKur(Serit kol) {
        yayaGecidi = new YayaGecidi(kol);
    }

    /** Kavşak kutusunda araç yok mu? Kavşaktan çıkan şeritlerde arka tamponu henüz şeride girmemiş araç arar. */
    private boolean icerideAracYok() {
        for (Serit s : getCikanSeritler()) {
            for (Arac a : s.getAraclar()) {
                if (a.getKonum() - a.getUzunluk() < 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Gelen şeritlerden, içinde bu kavşaktan geçecek acil araç olanın sırası; yoksa -1. Hedefi o şeritte olan geçmez. */
    private int acilSeritIndeksi() {
        for (int i = 0; i < getGelenSeritler().size(); i++) {
            for (Arac a : getGelenSeritler().get(i).getAraclar()) {
                if (a.oncelikliMi() && a.getSonrakiSerit() != null) {
                    return i;
                }
            }
        }
        return -1;
    }

    public IsikRengi isikRengi(Serit gelen) {
        if (elektrikKesik) {
            return IsikRengi.SONUK;
        }
        if (yayalarGeciyorMu() || getGelenSeritler().indexOf(gelen) != yesilIndeks) {
            return IsikRengi.KIRMIZI;
        }
        return sari ? IsikRengi.SARI : IsikRengi.YESIL;
    }

    /**
     * Yeşilde: gideceği şerit açıksa ve orada ona yer varsa geçer. Acil araç yer aramaz: şerittekiler kenara çekilir.
     * Sarıda: yalnızca duramayacak kadar yakın ve hızlıysa geçer.
     */
    @Override
    public boolean gecisIzniVar(Serit gelen, Arac arac) {
        IsikRengi renk = isikRengi(gelen);
        if (renk == IsikRengi.KIRMIZI || renk == IsikRengi.SONUK && !sirasiGeldiMi(gelen, arac)) {
            return false;
        }
        if (renk == IsikRengi.SARI) {
            // Fren yapan araç durmaya karar vermiştir, geçmez. Fren yapmayan araç ise yalnızca açıkça
            // duramayacaksa (durma mesafesi kalan yolun SARIDA_GECME_KATSAYISI katından fazla) geçer;
            // sınırda kalan araç durur.
            double kalan = gelen.getUzunluk() - arac.getKonum();
            if (arac.isFrenliyor() || arac.durmaMesafesi() <= SARIDA_GECME_KATSAYISI * kalan) {
                return false;
            }
        }
        return onuAcikMi(arac);
    }

    /**
     * Işıklar sönükken geçiş sırası: kavşak boş olmalı, yayalar geçmiyor olmalı. Acil araç varsa önce o geçer. Yoksa
     * kavşak SIRA_ANLASMA_SURESI boş kalınca, çizgide DUR_BAK_SURESI
     * durmuş araçlardan en uzun süredir duran geçer; önü kapalı olan sırada sayılmaz, yoksa herkesi bekletirdi.
     */
    private boolean sirasiGeldiMi(Serit gelen, Arac arac) {
        if (!icerideAracYok() || yayalarGeciyorMu()) {
            return false;
        }
        int acil = acilSeritIndeksi();
        if (acil >= 0) {
            return getGelenSeritler().get(acil) == gelen;
        }
        if (bosSure < SIRA_ANLASMA_SURESI || !cizgideDurduMu(gelen, arac)) {
            return false;
        }
        for (Serit s : getGelenSeritler()) {
            Arac diger = s.ilkArac();
            if (diger != null && cizgideDurduMu(s, diger) && onuAcikMi(diger)
                    && diger.getDurusSuresi() > arac.getDurusSuresi()) {
                return false;
            }
        }
        return true;
    }

    private static boolean cizgideDurduMu(Serit s, Arac a) {
        return a.getKonum() >= s.getUzunluk() - Simulasyon.DURMA_CIZGISI_PAYI && a.getDurusSuresi() >= DUR_BAK_SURESI;
    }

    /** Aracın gideceği şerit belli, ona açık ve orada yer var mı? */
    private static boolean onuAcikMi(Arac arac) {
        Serit sonraki = arac.getSonrakiSerit();
        return sonraki != null && sonraki.girilebilirMi(arac)
                && (arac.oncelikliMi() || sonraki.yerVarMi(arac.getUzunluk()));
    }

    /** Elektrik kesilir ya da gelir. Gelince ışık sarıdan başlar: içerideki araç çıkmadan kimseye yeşil yanmaz. */
    void setElektrikKesik(boolean kesik) {
        elektrikKesik = kesik;
        sari = true;
        gecenSure = 0;
    }

    public void setKontrolcu(IsikKontrolcusu kontrolcu) {
        this.kontrolcu = kontrolcu;
    }

    public IsikKontrolcusu getKontrolcu() { return kontrolcu; }
    /** Yaya geçidi; yoksa null. */
    public YayaGecidi getYayaGecidi() { return yayaGecidi; }
    public int getYesilIndeks() { return yesilIndeks; }
    public Serit getYesilSerit() { return getGelenSeritler().get(yesilIndeks); }
}
