package trafik.model;

/**
 * Işıklı kavşak. Her an gelen şeritlerden yalnızca biri yeşildir (ya da sarıdır), diğerleri kırmızıdır;
 * böylece kavşağın içinde araçların yolları kesişmez.
 */
public class Kavsak extends Dugum {
    /** Kavşak alanının yarı genişliği: şeritler kavşak merkezinden bu kadar önce biter. */
    public static final double YARICAP = 22;
    /** Yeşilden sonra sarının yandığı süre (sn). */
    public static final double SARI_SURESI = 1.5;
    /** Sarıda fren yapmayan araç, durma mesafesi kalan yolun bu kadar katından uzunsa geçer. */
    public static final double SARIDA_GECME_KATSAYISI = 2;

    private IsikKontrolcusu kontrolcu;
    private int yesilIndeks = 0;   // gelenSeritler listesinde yeşil olan şeridin sırası
    private boolean sari = false;  // true ise yeşil şerit şu an sarı yanıyor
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
        gecenSure += dt;
        int acil = acilSeritIndeksi();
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
            // sarı bitti ve kavşak boşaldı: yeni yeşil
            yesilIndeks = (acil >= 0) ? acil : kontrolcu.sonrakiYesil(this);
            sari = false;
            gecenSure = 0;
        }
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
        if (getGelenSeritler().indexOf(gelen) != yesilIndeks) {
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
        if (renk == IsikRengi.KIRMIZI) {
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
        Serit sonraki = arac.getSonrakiSerit();
        return sonraki != null && sonraki.girilebilirMi(arac)
                && (arac.oncelikliMi() || sonraki.yerVarMi(arac.getUzunluk()));
    }

    public void setKontrolcu(IsikKontrolcusu kontrolcu) {
        this.kontrolcu = kontrolcu;
    }

    public IsikKontrolcusu getKontrolcu() { return kontrolcu; }
    public int getYesilIndeks() { return yesilIndeks; }
    public Serit getYesilSerit() { return getGelenSeritler().get(yesilIndeks); }
}
