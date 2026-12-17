package trafik.model;

import java.util.List;
import java.util.Random;

/**
 * Şehirdeki bir insan: sürücü, yolcu, yaya ya da parkta gezen; hepsi bu sınıftandır. Profilini (adı, görünüşü, sözü)
 * ve haritadaki yerini kendisi tutar. Araçta ya da binadayken haritada görünmez, o zaman konumu null'dur.
 */
public class Insan {
    private static final String[] KADIN_ADLARI = {
        "Ayşe", "Zeynep", "Elif", "Fatma", "Merve", "Selin", "Hatice", "Esra", "Defne", "Gamze", "Derya", "Nermin",
        "Büşra", "İrem", "Sevgi", "Melike", "Ceren", "Pınar", "Gül", "Nazlı"
    };
    private static final String[] ERKEK_ADLARI = {
        "Mehmet", "Ali", "Mustafa", "Emre", "Burak", "Hasan", "Kerem", "Yusuf", "Murat", "Onur", "Serkan", "Tolga",
        "İbrahim", "Can", "Oğuz", "Cemal", "Deniz", "Barış", "Halil", "Umut"
    };
    private static final String[] SOYADLAR = {
        "Yılmaz", "Kaya", "Demir", "Çelik", "Şahin", "Yıldız", "Öztürk", "Aydın", "Arslan", "Doğan", "Koç", "Kurt",
        "Özdemir", "Polat", "Aksoy", "Güneş", "Tekin", "Bulut", "Erdem", "Toprak"
    };
    private static final String[] TENLER = {"#f6d3b3", "#f0c9a4", "#e3b088", "#c98f66", "#a06a45", "#7a4c30"};
    private static final String[] SAC_RENKLERI = {"#1c1714", "#3a2618", "#5b3a21", "#8a5a2b", "#c99a4b", "#a33b1f", "#b9bcc0"};
    private static final String[] GOZ_RENKLERI = {"#3b2415", "#3b2415", "#2f5d3a", "#2f5f95"};
    private static final String[] KIYAFET_RENKLERI = {
        "#e8b34a", "#4f8fd6", "#e05a47", "#5fb08a", "#c8ccd2", "#d98ac0", "#6a55b0", "#2f3d52", "#d9742b", "#2c8c8c"
    };
    private static final SacSekli[] KADIN_SACLARI = {
        SacSekli.UZUN, SacSekli.UZUN, SacSekli.TOPUZ, SacSekli.KIVIRCIK, SacSekli.KISA, SacSekli.BASORTULU
    };
    private static final SacSekli[] ERKEK_SACLARI = {SacSekli.KISA, SacSekli.KISA, SacSekli.KIVIRCIK, SacSekli.KEL};
    private static final double GOZLUK_ORANI = 0.25;
    private static final double SAKAL_ORANI = 0.4;

    // ---- Profil: doğarken rastgele seçilir, değişmez ----
    private final String ad;
    private final String ten;
    private final SacSekli sacSekli;
    private final String sacRengi;       // başörtülüyse örtünün rengi
    private final String gozRengi;
    private final String kiyafetRengi;
    private final boolean gozluklu;
    private final boolean sakalli;
    private final int sozSirasi;         // yaptığı işin sözlerinden hangisini söylediği

    private Eylem eylem;
    private Nokta konum;                 // haritadaki yeri; görünmüyorsa null

    // ---- Kendi başına gezen insanın (parkta yürüyenler) dönüp durduğu yol; gezmiyorsa null ----
    private List<Nokta> geziYolu;
    private double geziHizi;
    private double yurunen;

    /** Rastgele bir insan; sözü de rastgeledir. */
    public Insan(Random rastgele, Eylem eylem) {
        this(rastgele, eylem, rastgele.nextInt(Eylem.SOZ_SAYISI));
    }

    /** Söz sırası belli insan: aynı araçtakilere farklı sıralar verilir ki birbirinin sözünü söylemesinler. */
    public Insan(Random rastgele, Eylem eylem, int sozSirasi) {
        boolean kadin = rastgele.nextBoolean();
        this.ad = sec(kadin ? KADIN_ADLARI : ERKEK_ADLARI, rastgele) + " " + sec(SOYADLAR, rastgele);
        this.ten = sec(TENLER, rastgele);
        SacSekli[] saclar = kadin ? KADIN_SACLARI : ERKEK_SACLARI;
        this.sacSekli = saclar[rastgele.nextInt(saclar.length)];
        this.sacRengi = sec(sacSekli == SacSekli.BASORTULU ? KIYAFET_RENKLERI : SAC_RENKLERI, rastgele);
        this.gozRengi = sec(GOZ_RENKLERI, rastgele);
        this.kiyafetRengi = sec(KIYAFET_RENKLERI, rastgele);
        this.gozluklu = rastgele.nextDouble() < GOZLUK_ORANI;
        this.sakalli = !kadin && rastgele.nextDouble() < SAKAL_ORANI;
        this.eylem = eylem;
        this.sozSirasi = sozSirasi;
    }

    private static String sec(String[] liste, Random rastgele) {
        return liste[rastgele.nextInt(liste.length)];
    }

    /** Kapalı bir yolda (başladığı yere dönen köşeler) sabit hızla gezmeye başlar; baslangic: yolun neresinden. */
    void gez(List<Nokta> yol, double hiz, double baslangic) {
        geziYolu = yol;
        geziHizi = hiz;
        yurunen = baslangic;
        yuru(0);
    }

    /** Geziyorsa yolunda dt saniye ilerler; yol bitince baştan başlar. */
    void yuru(double dt) {
        if (geziYolu != null) {
            yurunen = (yurunen + geziHizi * dt) % Nokta.yolUzunlugu(geziYolu);
            konum = Nokta.yolUzerinde(geziYolu, yurunen);
        }
    }

    void setEylem(Eylem e) { eylem = e; }
    /** Haritadaki yeri; araca ya da binaya girince null verilir. */
    void setKonum(Nokta p) { konum = p; }

    public String getAd() { return ad; }
    public String getTen() { return ten; }
    public SacSekli getSacSekli() { return sacSekli; }
    public String getSacRengi() { return sacRengi; }
    public String getGozRengi() { return gozRengi; }
    public String getKiyafetRengi() { return kiyafetRengi; }
    public boolean isGozluklu() { return gozluklu; }
    public boolean isSakalli() { return sakalli; }
    public Eylem getEylem() { return eylem; }
    /** Şu an yaptığı işle ilgili sözü. */
    public String getSoz() { return eylem.soz(sozSirasi); }
    public Nokta getKonum() { return konum; }
}
