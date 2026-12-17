package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Bir kavşağın düğmeli yaya geçidi. Yayalar iki kaldırımda birikir; yeterince kalabalık olunca ya da ilk gelen uzun
 * bekleyince ışığa istek gider. Işık izin verince bekleyenlerin hepsi birlikte karşıya geçer.
 */
public class YayaGecidi {
    /** Bu kadar yaya birikince ışığa istek gider. */
    public static final int ISTEK_SAYISI = 4;
    /** Daha az yaya varsa da ilk gelen bu kadar bekleyince istek gider (sn). */
    public static final double ISTEK_SURESI = 20;
    /** Yayaların karşıya geçme süresi (sn). */
    public static final double GECIS_SURESI = 5;
    /** Yayalar yolun ortasından bu kadar uzakta, kaldırımda bekler. */
    public static final double KALDIRIM_UZAKLIGI = 27;
    /** Geçidin ortası kolun başından bu kadar geride, kavşak tarafındadır. */
    public static final double KAVSAK_ICI_UZAKLIGI = 4.5;

    /** Bekleyenler kaldırımda yan yana bu kadar kişi, aralarında bu kadar boşlukla durur. */
    private static final int SIRA_BOYU = 4;
    private static final double BEKLEME_ARALIGI = 5;
    /** Karşıya geçerken birbirlerine daha yakın yürürler. */
    private static final double YURUME_ARALIGI = 1.6;

    private final Serit kol;          // geçit, kavşaktan çıkan bu şeridin yolunu keser
    private final List<Insan> bekleyenler = new ArrayList<>();
    private final List<Insan> gecenler = new ArrayList<>();
    private double enUzunBekleme = 0;   // ilk gelen yayanın beklediği süre
    private double gecisSuresi = 0;     // yayalar yola ineli kaç saniye oldu

    YayaGecidi(Serit kol) {
        this.kol = kol;
    }

    public void yayaGeldi(Insan i) {
        bekleyenler.add(i);
        yerlestir();
    }

    /** Bekleme süresini ve başlamış geçişi ilerletir. */
    void guncelle(double dt) {
        enUzunBekleme = bekleyenler.isEmpty() ? 0 : enUzunBekleme + dt;
        if (gecisVarMi()) {
            gecisSuresi += dt;
            if (gecisSuresi >= GECIS_SURESI) {
                for (Insan i : gecenler) {
                    i.setKonum(null);        // karşıya vardı
                }
                gecenler.clear();
            }
            yerlestir();
        }
    }

    /** Düğmeye basıldı mı: yayalar ışıktan geçiş istiyor mu? */
    public boolean istekVarMi() {
        return bekleyenler.size() >= ISTEK_SAYISI || enUzunBekleme >= ISTEK_SURESI;
    }

    /** Bekleyenlerin hepsi yola iner. Sonradan gelenler bir sonraki geçişi bekler. */
    void gecisiBaslat() {
        gecenler.addAll(bekleyenler);
        bekleyenler.clear();
        gecisSuresi = 0;
        yerlestir();
    }

    /** Şu anda yolda yaya var mı? Varken bütün araçlara kırmızı yanar. */
    public boolean gecisVarMi() {
        return !gecenler.isEmpty();
    }

    // ---- Yayaların yeri: sırayla bir sol, bir sağ kaldırımdadırlar ----

    private void yerlestir() {
        for (int i = 0; i < bekleyenler.size(); i++) {
            bekleyenler.get(i).setKonum(bekleyenKonumu(i));
        }
        for (int i = 0; i < gecenler.size(); i++) {
            gecenler.get(i).setKonum(gecenKonumu(i));
        }
    }

    /** i. bekleyen yayanın haritadaki yeri. */
    private Nokta bekleyenKonumu(int i) {
        int sira = i / 2;
        double yan = KALDIRIM_UZAKLIGI + (sira / SIRA_BOYU) * BEKLEME_ARALIGI;
        return nokta((sira % SIRA_BOYU) * BEKLEME_ARALIGI, i % 2 == 0 ? -yan : yan);
    }

    /** i. geçen yayanın haritadaki yeri: kendi kaldırımından karşıya doğru yürür. */
    private Nokta gecenKonumu(int i) {
        double yan = KALDIRIM_UZAKLIGI * (1 - 2 * gecisSuresi / GECIS_SURESI);
        return nokta((i / 2 % SIRA_BOYU - 1) * YURUME_ARALIGI, i % 2 == 0 ? -yan : yan);
    }

    /** Geçidin yol üzerindeki ortası. */
    public Nokta getOrta() {
        return nokta(0, 0);
    }

    /** Geçidin ortasından, kol boyunca ileri kadar ve yolun ortasından sağa doğru yan kadar uzaktaki nokta. */
    public Nokta nokta(double ileri, double yan) {
        return kol.kenarNoktasi(ileri - KAVSAK_ICI_UZAKLIGI, yan - Serit.YOL_ORTASINA_UZAKLIK);
    }

    public Serit getKol() { return kol; }
    public List<Insan> getBekleyenler() { return bekleyenler; }
    public List<Insan> getGecenler() { return gecenler; }
    public double getEnUzunBekleme() { return enUzunBekleme; }
}
