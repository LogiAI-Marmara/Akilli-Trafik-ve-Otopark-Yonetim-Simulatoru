package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import trafik.model.Arac;
import trafik.model.AracDurumu;
import trafik.model.Bina;
import trafik.model.Harita;
import trafik.model.Insan;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.SehirGirisi;
import trafik.model.Serit;
import trafik.model.Simulasyon;
import trafik.model.Takvim;
import trafik.model.YayaGecidi;

/**
 * Simülasyonu üst üste duran katmanlara çizer. En altta yerinde duranlar (binalar, yollar, otoparklar) vardır; binlerce
 * parça olduğu için yalnızca görünüm değişince yeniden çizilir. Üstüne gecenin ve elektrik kesintisinin karanlığı iner; ışıklı
 * pencereler karanlığın üstündedir. En üstte hareket edenler ve yazılar vardır, her karede çizilir.
 * Çizim sırasını yönetir; her parçayı kendi sınıfı çizer (SehirSusleri, YolCizici,
 * OtoparkCizici, BinaCizici, AracCizici, EtiketCizici, HavaCizici). Seçili aracın rotası ve hedef işaretleri buradadır.
 */
public class HaritaCizici {
    private static final Color ARKA = Color.web("#0d1116");
    private static final Color ZEMIN = Color.web("#7d8a70");
    private static final Color KARANLIK = Color.web("#070b14");
    /** Gece ve elektrik kesintisi, her biri ışığın bu kadarını keser. */
    private static final double KARANLIK_PAYI = 0.5;
    private static final Color FREN_SERIDI = Cizim.KIRMIZI.deriveColor(0, 1, 1, 0.6);

    private static final double SECIM_HALKASI_YARICAPI = 15;
    private static final double INSAN_HALKASI_YARICAPI = 6;
    private static final double SECIM_HALKASI_KALINLIGI = 2;
    private static final double ROTA_KALINLIGI = 3;
    private static final double ROTA_KESIGI = 7;
    private static final double ROTA_BOSLUGU = 6;
    /** Rota çizgisinin akma hızı (birim/sn). */
    private static final double ROTA_AKIS_HIZI = 24;
    /** Hedefteki halka saniyede bu kadar kez büyüyüp söner. */
    private static final double NABIZ_HIZI = 1.5;
    private static final double NABIZ_EN_KUCUK = 6;
    private static final double NABIZ_BUYUMESI = 5;
    private static final double NABIZ_KALINLIGI = 2.5;
    private static final double HEDEF_NOKTASI_YARICAPI = 3.5;
    /** Hedef seçerken seçeneklerin halkası rotanın ucundakinden bu kadar büyüktür. */
    private static final double SECENEK_HALKASI_KATI = 2.5;
    private static final double FREN_SERIDI_YARI_ENI = 4.5;

    private final Canvas sehirTuvali;
    private final Rectangle karanlik;
    private final Canvas isikTuvali;
    private final Canvas hareketTuvali;
    private final Gorunum gorunum = new Gorunum();
    private final YolCizici yolCizici = new YolCizici();
    private final AracCizici aracCizici = new AracCizici();
    private final HavaCizici havaCizici = new HavaCizici();
    private final EtiketCizici etiketCizici = new EtiketCizici(gorunum);
    private SehirSusleri susler;
    private Harita susHaritasi;      // süsler bu harita için hazırlandı
    private int cizilenGorunum = -1;        // şehir ve ışık tuvalleri bu görünümle çizildi

    public HaritaCizici(Canvas sehirTuvali, Rectangle karanlik, Canvas isikTuvali, Canvas hareketTuvali) {
        this.sehirTuvali = sehirTuvali;
        this.karanlik = karanlik;
        this.isikTuvali = isikTuvali;
        karanlik.setFill(KARANLIK);
        this.hareketTuvali = hareketTuvali;
    }

    Gorunum getGorunum() { return gorunum; }

    /** hedefSeciliyor: seçili araca yeni hedef seçiliyor; seçilebilecek kapı ve otoparklar işaretlenir. */
    public void ciz(Simulasyon sim, Arac secili, Insan seciliInsan, boolean hedefSeciliyor, double zaman) {
        double w = hareketTuvali.getWidth();
        double h = hareketTuvali.getHeight();
        Harita harita = sim.getHarita();
        if (harita != susHaritasi) {
            susler = new SehirSusleri(harita);
            susHaritasi = harita;
        }
        gorunum.ayarla(harita, w, h);

        if (gorunum.getSurum() != cizilenGorunum) {
            cizilenGorunum = gorunum.getSurum();
            GraphicsContext alt = sehirTuvali.getGraphicsContext2D();
            alt.setFill(ARKA);
            alt.fillRect(0, 0, w, h);
            haritayaGec(alt);
            sehriCiz(alt, harita);
            alt.restore();
            GraphicsContext isik = isikTuvali.getGraphicsContext2D();
            isik.clearRect(0, 0, w, h);
            haritayaGec(isik);
            isikliPencereleriCiz(isik, harita);
            isik.restore();
        }
        karanlik.setOpacity(karanlikOpakligi(sim));
        isikTuvali.setVisible(!sim.isElektrikKesik());

        GraphicsContext g = hareketTuvali.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        haritayaGec(g);
        hareketlileriCiz(g, sim, secili, seciliInsan, zaman);
        if (hedefSeciliyor) {
            hedefleriIsaretle(g, harita, zaman);
        }
        g.restore();

        havaCizici.ciz(g, sim.getHava(), w, h, zaman);
        etiketCizici.ciz(g, sim, hedefSeciliyor ? secili + " nereye gitsin? Bir kapıya ya da otoparka tıkla (vazgeçmek için boş yere tıkla)"
                : "Tekerlek: yakınlaş   ·   Sürükle: kaydır   ·   Tıkla: insan, araç, otopark, yaya geçidi ya da yol", hedefSeciliyor);
    }

    /** Çizim koordinatlarını haritanınkine çevirir (g.restore ile geri döner). */
    private void haritayaGec(GraphicsContext g) {
        g.save();
        g.translate(gorunum.getKaymaX(), gorunum.getKaymaY());
        g.scale(gorunum.getOlcek(), gorunum.getOlcek());
    }

    /** Gece ve kesinti ayrı ayrı ışığın bir payını keser; kalan ışık ikisinin çarpımıdır. */
    private static double karanlikOpakligi(Simulasyon sim) {
        double geceIsigi = 1 - KARANLIK_PAYI * Takvim.karanlik(sim.getSure());
        double kesintiIsigi = sim.isElektrikKesik() ? 1 - KARANLIK_PAYI : 1;
        return 1 - geceIsigi * kesintiIsigi;
    }

    /** Yerinde duranlar: zemin, süsler, yollar, otoparklar, binalar. */
    private void sehriCiz(GraphicsContext g, Harita harita) {
        Rectangle2D butun = new Rectangle2D(0, 0, harita.getGenislik(), harita.getYukseklik());
        Cizim.kutu(g, butun, ZEMIN);
        susler.ciz(g, gorunum.gorunenAlan());
        yolCizici.yollariCiz(g, harita);
        for (Otopark o : harita.getOtoparklar()) {
            BinaCizici.yurumeYoluCiz(g, o);
            OtoparkCizici.ciz(g, o);
        }
        for (Bina b : harita.getBinalar()) {
            BinaCizici.ciz(g, b);
        }
    }

    private void isikliPencereleriCiz(GraphicsContext g, Harita harita) {
        susler.isiklariCiz(g, gorunum.gorunenAlan());
        for (Bina b : harita.getBinalar()) {
            BinaCizici.isiklariCiz(g, b);
        }
    }

    /** Değişenler: kapalı yollar, rezervasyonlar, seçili aracın rotası, araçlar, insanlar, ışıklar. */
    private void hareketlileriCiz(GraphicsContext g, Simulasyon sim, Arac secili, Insan seciliInsan, double zaman) {
        yolCizici.engelleriCiz(g, sim.getHarita());
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            OtoparkCizici.durumuCiz(g, o);
        }
        if (secili != null) {
            rotaCiz(g, secili, zaman);
            frenMesafesiCiz(g, secili);
        }
        for (Arac a : sim.getAraclar()) {
            if (!a.ustKattaMi()) {
                aracCizici.ciz(g, a, zaman);
            }
        }
        if (secili != null) {
            Cizim.cember(g, secili.getMerkez(), SECIM_HALKASI_YARICAPI, SECIM_HALKASI_KALINLIGI, Cizim.AMBER);
        }
        yolCizici.isiklariCiz(g, sim.getHarita(), gorunum.gorunenAlan());
        for (YayaGecidi gecit : sim.getHarita().getYayaGecitleri()) {
            yolCizici.yayaIsigiCiz(g, gecit, sim.isElektrikKesik());
        }
        for (Insan i : sim.gorunenInsanlar()) {
            InsanCizici.ciz(g, i);
        }
        if (seciliInsan != null) {
            Cizim.cember(g, seciliInsan.getKonum(), INSAN_HALKASI_YARICAPI, SECIM_HALKASI_KALINLIGI / 2, Cizim.AMBER);
        }
    }

    /**
     * Seçili aracın izleyeceği rota (araçta saklanan rota): kayan kesikli çizgi ve hedefte nabız gibi atan halka.
     * Araç hedefine ulaşamıyorsa (yollar kapalı) rota hedefin şeridinde bitmez; o zaman son şeridin sonu gösterilir.
     */
    private void rotaCiz(GraphicsContext g, Arac a, double zaman) {
        if (a.getDurum() != AracDurumu.YOLDA) {
            return;
        }
        List<Nokta> noktalar = new ArrayList<>();
        noktalar.add(a.getMerkez());
        Serit son = a.getSerit();
        for (Serit r : a.getRota()) {
            noktalar.add(son.getBitisNoktasi());
            noktalar.add(r.getBaslangicNoktasi());
            son = r;
        }
        Nokta hedef = (a.getHedef().getSerit() == son)
                ? son.konumHesapla(a.getHedef().getSeritKonumu()) : son.getBitisNoktasi();
        noktalar.add(hedef);

        double[] xs = new double[noktalar.size()];
        double[] ys = new double[noktalar.size()];
        for (int i = 0; i < noktalar.size(); i++) {
            xs[i] = noktalar.get(i).getX();
            ys[i] = noktalar.get(i).getY();
        }
        g.setStroke(Cizim.AMBER);
        g.setLineWidth(ROTA_KALINLIGI);
        g.setLineDashes(ROTA_KESIGI, ROTA_BOSLUGU);
        g.setLineDashOffset(-zaman * ROTA_AKIS_HIZI);
        g.strokePolyline(xs, ys, xs.length);
        g.setLineDashes();
        g.setLineDashOffset(0);
        hedefNoktasiCiz(g, hedef, 1, zaman);
    }

    /** Nabız gibi atan halka ve ortasında nokta; kat: normal boyunun kaç katı. */
    private static void hedefNoktasiCiz(GraphicsContext g, Nokta p, double kat, double zaman) {
        double nabiz = (zaman * NABIZ_HIZI) % 1;      // 0'dan 1'e büyür, sonra başa döner
        Cizim.cember(g, p, kat * (NABIZ_EN_KUCUK + NABIZ_BUYUMESI * nabiz), NABIZ_KALINLIGI,
                Cizim.AMBER.deriveColor(0, 1, 1, 1 - nabiz));
        Cizim.daire(g, p, HEDEF_NOKTASI_YARICAPI, Cizim.AMBER);
    }

    /** Kullanıcı hedef seçerken tıklayabileceği kapıları ve otoparkları gösterir. */
    private static void hedefleriIsaretle(GraphicsContext g, Harita harita, double zaman) {
        for (SehirGirisi kapi : harita.getGirisler()) {
            hedefNoktasiCiz(g, kapi.getKonum(), SECENEK_HALKASI_KATI, zaman);
        }
        for (Otopark o : harita.getOtoparklar()) {
            hedefNoktasiCiz(g, o.getSerit().kenarNoktasi(o.getSeritKonumu(), Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2),
                    SECENEK_HALKASI_KATI, zaman);
        }
    }

    /** Seçili aracın önünde, şu anki hızıyla frene bassa duracağı yere kadar uzanan şerit: kötü havada uzar. */
    private static void frenMesafesiCiz(GraphicsContext g, Arac a) {
        if (a.getDurum() == AracDurumu.YOLDA && a.getKonum() >= 0) {
            Cizim.kutu(g, Cizim.seritKutusu(a.getSerit(), a.getKonum(), a.getKonum() + a.durmaMesafesi(),
                    -FREN_SERIDI_YARI_ENI, FREN_SERIDI_YARI_ENI), FREN_SERIDI);
        }
    }
}
