package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import trafik.model.Bildirim;
import trafik.model.Bina;
import trafik.model.Harita;
import trafik.model.Kavsak;
import trafik.model.Kaza;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.SehirGirisi;
import trafik.model.Serit;
import trafik.model.Simulasyon;
import trafik.model.Takvim;
import trafik.model.YayaGecidi;
import trafik.model.Yol;

/**
 * Haritanın üstündeki bütün yazılar. Yeri haritadan, boyu ekrandan gelir: ne kadar uzaktan bakılırsa bakılsın yazı
 * aynı büyüklükte ve okunur kalır. Ayrıntı etiketleri (bekleyen sayısı, bildirim, bina adı) yalnızca yakından görünür.
 * Etiketler önem sırasıyla yazılır; yeri doluysa yakındaki ilk boş yere kayar, boş yer yoksa o karede yazılmaz.
 */
class EtiketCizici {
    private static final Color ZEMIN = Color.web("#10151b", 0.92);
    private static final Color YAZI = Color.web("#ffffff");
    private static final Color SOLUK = Color.web("#c3ccd6");
    private static final Color UYARI_ZEMINI = Color.web("#a8231b");
    private static final Color BILDIRIM_ZEMINI = Color.web("#ffffff");
    private static final Color BILDIRIM_YAZISI = Color.web("#10151b");
    private static final Color KAPALI_RENGI = Color.web("#9aa5b1");

    private static final Font ETIKET_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 13);
    private static final Font UST_BILGI_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 14);
    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    /** Ayrıntı etiketleri bu ölçekten (piksel/birim) yakında görünür. */
    private static final double YAKIN_OLCEK = 0.8;
    private static final double YAN_PAY = 8;
    private static final double BOY = 21;
    private static final double KENAR_KALINLIGI = 1.6;
    /** Üst üste gelen etiketler arasında bırakılan boşluk (piksel). */
    private static final double ETIKET_ARASI = 3;
    /** Etiketin ait olduğu şeye uzaklığı (piksel). */
    private static final double ARALIK = 6;
    /** Bekleyen araç sayısı: ışığın gerisinde ve dışında (harita birimi). */
    private static final double SAYI_GERISI = 18;
    private static final double SAYI_YANDA = 24;
    /** Bekleyen yaya sayısı: bekleyenlerin ötesinde (harita birimi). */
    private static final double YAYA_SAYISI_ILERISI = 46;
    /** Bildirim balonu bu kadar saniye görünür, son BILDIRIM_SONME_SURESI içinde söner. */
    private static final double BILDIRIM_SURESI = 5;
    private static final double BILDIRIM_SONME_SURESI = 1;
    /** Balon girişin karşısında, yolun öbür tarafındadır (harita birimi). */
    private static final double BILDIRIM_UZAKLIGI = 46;
    private static final double KUYRUK_YARI_ENI = 6;
    /** Doluluk bu oranı geçince otoparkın çerçevesi sarı, tam dolunca kırmızı olur. */
    private static final double DOLULUK_UYARI_ORANI = 0.7;
    private static final double KOSE_BOSLUGU = 12;

    private final Gorunum gorunum;
    private GraphicsContext g;       // o an çizilen kare
    private final List<Rectangle2D> doluYerler = new ArrayList<>();   // bu karede yazılmış etiketler

    EtiketCizici(Gorunum gorunum) {
        this.gorunum = gorunum;
    }

    /** ipucu: sol altta ne yapılabileceğini söyleyen yazı; onemli ise amberdir. */
    void ciz(GraphicsContext g, Simulasyon sim, String ipucu, boolean onemli) {
        this.g = g;
        doluYerler.clear();
        Harita harita = sim.getHarita();
        ustBilgi(sim);
        koseYazisi(ipucu, gorunum.getYukseklik() - KOSE_BOSLUGU - BOY / 2, ETIKET_FONTU, onemli ? Cizim.AMBER : YAZI);
        for (Yol y : harita.getYollar()) {
            yolEtiketleri(y);
        }
        for (SehirGirisi kapi : harita.getGirisler()) {
            kapiEtiketi(kapi);
        }
        for (Otopark o : harita.getOtoparklar()) {
            otoparkEtiketi(o);
        }
        if (gorunum.getOlcek() >= YAKIN_OLCEK) {
            etiket("Şehir Parkı", gorunum.ekrana(harita.getPark().getOrta()), YAZI, ZEMIN, null);
            for (Bina b : harita.getBinalar()) {
                binaEtiketi(b);
            }
            for (Otopark o : harita.getOtoparklar()) {
                bildirimler(o, sim.getSure());
            }
            for (Kavsak k : harita.getKavsaklar()) {
                bekleyenSayilari(k, sim.isAkilliTrafik());
            }
        }
    }

    // ---------------- Haritadaki şeylerin etiketleri ----------------

    /** Ad, doluluk ve ücret; çerçevesi doluluğa göre renklidir. Yola değil, bloğun içine bakan kenara yazılır. */
    private void otoparkEtiketi(Otopark o) {
        Rectangle2D k = OtoparkCizici.kutu(o);
        double ortaX = k.getMinX() + k.getWidth() / 2;
        boolean yolUstte = o.getSerit().yatayMi() && o.getSerit().getBaslangicNoktasi().getY() < k.getMinY();
        Point2D p = gorunum.ekrana(new Nokta(ortaX, yolUstte ? k.getMaxY() : k.getMinY()));
        double kayma = ARALIK + BOY / 2;
        String yazi = o.getAd() + "  " + o.doluYerSayisi() + "/" + o.getKapasite()
                + (o.isKapali() ? "  KAPALI" : "  ·  " + (int) o.guncelUcret() + " ₺");
        etiket(yazi, p.add(0, yolUstte ? kayma : -kayma), YAZI, ZEMIN, dolulukRengi(o));
    }

    private static Color dolulukRengi(Otopark o) {
        if (o.isKapali()) {
            return KAPALI_RENGI;
        }
        if (o.doluluk() >= 1) {
            return Cizim.KIRMIZI;
        }
        return o.doluluk() >= DOLULUK_UYARI_ORANI ? Cizim.SARI : Cizim.YESIL;
    }

    private void binaEtiketi(Bina b) {
        Rectangle2D k = BinaCizici.kutu(b);
        int iceride = b.getIceridekiler().size();
        if (iceride == 0) {
            return;                  // türü çatısındaki işaretten anlaşılır
        }
        Point2D p = gorunum.ekrana(new Nokta(k.getMinX() + k.getWidth() / 2, k.getMaxY()));
        etiket(b.getAd() + "  ·  " + iceride + " kişi", p, YAZI, ZEMIN, null);
    }

    /** Kapının adı: haritanın kenarında, yolun hemen yanında. */
    private void kapiEtiketi(SehirGirisi kapi) {
        Point2D p = gorunum.ekrana(kapi.getKonum());
        double yolYarisi = YolCizici.KALDIRIMLI_YOL_GENISLIGI / 2 * gorunum.getOlcek();
        double en = etiketEni(kapi.getAd(), ETIKET_FONTU);
        Serit giren = kapi.getCikanSeritler().get(0);
        Point2D yer = giren.yatayMi()
                ? p.add(giren.getYonX() * (en / 2 + ARALIK), -yolYarisi - ARALIK - BOY / 2)
                : p.add(-yolYarisi - ARALIK - en / 2, giren.getYonY() * (BOY / 2 + ARALIK));
        etiket(kapi.getAd(), yer, Cizim.AMBER, ZEMIN, null);
    }

    private void bekleyenSayilari(Kavsak k, boolean akilli) {
        for (Serit s : k.getGelenSeritler()) {
            int bekleyen = s.bekleyenAracSayisi();
            if (bekleyen > 0 && s.getKaza() == null) {      // kaza şeridindekiler ışığı beklemiyor
                etiket(String.valueOf(bekleyen), gorunum.ekrana(s.kenarNoktasi(s.getUzunluk() - SAYI_GERISI, SAYI_YANDA)),
                        YAZI, ZEMIN, akilli ? Cizim.AMBER : SOLUK);
            }
        }
        YayaGecidi gecit = k.getYayaGecidi();
        if (gecit != null && !gecit.getBekleyenler().isEmpty()) {
            etiket(gecit.getBekleyenler().size() + " yaya",
                    gorunum.ekrana(gecit.nokta(YAYA_SAYISI_ILERISI, YayaGecidi.KALDIRIM_UZAKLIGI)),
                    YAZI, ZEMIN, gecit.istekVarMi() ? Cizim.AMBER : null);
        }
    }

    private void yolEtiketleri(Yol y) {
        if (y.isKapali()) {
            Serit s = y.getGidis();
            String yazi = y.isCalismaVar() ? "YOL ÇALIŞMASI  " + (int) Math.ceil(y.getCalismaKalanSure()) + " dk" : "KAPALI";
            etiket(yazi, gorunum.ekrana(YolCizici.yolOrtasi(s, s.getUzunluk() / 2)), YAZI, ZEMIN, Cizim.KIRMIZI);
        }
        kazaEtiketi(y.getGidis());
        kazaEtiketi(y.getDonus());
    }

    /** Kazalı aracın sağında, yolun dışında: aracı ve alevleri örtmesin diye etiketin kendi boyu kadar da uzaklaşır. */
    private void kazaEtiketi(Serit s) {
        Kaza k = s.getKaza();
        if (k != null) {
            String yazi = "KAZA  ·  " + (k.mudahaleBittiMi() ? "çekici yolda"
                    : k.ekipVardiMi() ? "müdahale " + (int) Math.ceil(k.getKalanSure()) + " sn" : "ekip yolda");
            double uzaklik = YolCizici.KALDIRIMLI_YOL_GENISLIGI / 2 * gorunum.getOlcek() + ARALIK
                    + (s.yatayMi() ? BOY : etiketEni(yazi, ETIKET_FONTU)) / 2;
            Point2D p = gorunum.ekrana(s.konumHesapla(k.getArac().getKonum()));
            etiket(yazi, p.add(-s.getYonY() * uzaklik, s.getYonX() * uzaklik), YAZI, UYARI_ZEMINI, null);
        }
    }

    /** Otoparkın son bildirimleri: girişin karşısında üst üste, zamanla sönen balonlar. En yenisinin kuyruğu girişi gösterir. */
    private void bildirimler(Otopark o, double sure) {
        Point2D giris = gorunum.ekrana(o.girisNoktasi(0));
        Point2D p = gorunum.ekrana(o.getSerit().kenarNoktasi(o.getSeritKonumu(), -BILDIRIM_UZAKLIGI));
        double yon = p.getY() > giris.getY() ? 1 : -1;        // balonlar yoldan uzağa doğru dizilir
        int sira = 0;
        for (Bildirim b : o.getBildirimler()) {
            double gecen = sure - b.getZaman();
            if (gecen >= BILDIRIM_SURESI) {
                return;                       // en yenisi başta: kalanlar daha da eski
            }
            Color zemin = b.isUyari() ? UYARI_ZEMINI : BILDIRIM_ZEMINI;
            Point2D istenen = p.add(0, yon * sira * (BOY + ETIKET_ARASI));
            Point2D yer = gorunum.ekrandaMi(istenen) ? bosYer(istenen, etiketEni(b.getMesaj(), ETIKET_FONTU)) : null;
            if (yer == null) {
                return;
            }
            g.setGlobalAlpha(Math.min(1, (BILDIRIM_SURESI - gecen) / BILDIRIM_SONME_SURESI));
            if (sira == 0) {
                g.setFill(zemin);
                g.fillPolygon(new double[] {yer.getX() - KUYRUK_YARI_ENI, yer.getX() + KUYRUK_YARI_ENI, giris.getX()},
                        new double[] {yer.getY(), yer.getY(), giris.getY()}, 3);
            }
            yaziKutusu(b.getMesaj(), yer, ETIKET_FONTU, b.isUyari() ? YAZI : BILDIRIM_YAZISI, zemin, null);
            g.setGlobalAlpha(1);
            sira++;
        }
    }

    // ---------------- Ekranın köşelerindeki yazılar ----------------

    /** Sol üstte saat, iki modun durumu ve hava. */
    private void ustBilgi(Simulasyon sim) {
        String isiklar = sim.isElektrikKesik() ? "SÖNÜK (İLK DURAN GEÇER)" : sim.isAkilliTrafik() ? "AKILLI" : "SABİT SÜRELİ";
        String yazi = Takvim.saatYazisi(sim.getSure())
                + (Takvim.yogunlukCarpani(sim.getSure()) > 1 ? "  YOĞUN SAAT" : "") + "     IŞIKLAR: " + isiklar
                + "     OTOPARK: " + (sim.isAkilliOtopark() ? "AKILLI" : "KLASİK")
                + "     HAVA: " + sim.getHava().getAd().toUpperCase(TURKCE);
        koseYazisi(yazi, KOSE_BOSLUGU + BOY / 2, UST_BILGI_FONTU, Cizim.AMBER);
    }

    private void koseYazisi(String yazi, double y, Font font, Color renk) {
        yaziKutusu(yazi, new Point2D(KOSE_BOSLUGU + etiketEni(yazi, font) / 2, y), font, renk, ZEMIN, null);
    }

    // ---------------- Yazı kutusu ----------------

    /** Ortası p'de ya da ona en yakın boş yerde olan yazı kutusu; p ekranın dışındaysa çizilmez. kenar null ise çerçevesizdir. */
    private void etiket(String yazi, Point2D p, Color renk, Color zemin, Color kenar) {
        Point2D yer = gorunum.ekrandaMi(p) ? bosYer(p, etiketEni(yazi, ETIKET_FONTU)) : null;
        if (yer != null) {
            yaziKutusu(yazi, yer, ETIKET_FONTU, renk, zemin, kenar);
        }
    }

    /** en genişliğindeki etiketin sığacağı, p'ye en yakın yer: önce kendisi, sonra bir ve iki satır altı ve üstü; hepsi doluysa null. */
    private Point2D bosYer(Point2D p, double en) {
        for (int satir : new int[] {0, 1, -1, 2, -2}) {
            Point2D aday = p.add(0, satir * (BOY + ETIKET_ARASI));
            if (bosMu(kutu(aday, en))) {
                return aday;
            }
        }
        return null;
    }

    private boolean bosMu(Rectangle2D k) {
        for (Rectangle2D dolu : doluYerler) {
            if (k.intersects(dolu)) {
                return false;
            }
        }
        return true;
    }

    /** Ortası p olan etiketin kapladığı yer. */
    private static Rectangle2D kutu(Point2D p, double en) {
        return new Rectangle2D(p.getX() - en / 2, p.getY() - BOY / 2, en, BOY);
    }

    private void yaziKutusu(String yazi, Point2D p, Font font, Color renk, Color zemin, Color kenar) {
        double en = etiketEni(yazi, font);
        double x = p.getX() - en / 2;
        double y = p.getY() - BOY / 2;
        doluYerler.add(Cizim.genislet(kutu(p, en), 1));
        g.setFill(zemin);
        g.fillRoundRect(x, y, en, BOY, YAN_PAY, YAN_PAY);
        if (kenar != null) {
            g.setStroke(kenar);
            g.setLineWidth(KENAR_KALINLIGI);
            g.strokeRoundRect(x, y, en, BOY, YAN_PAY, YAN_PAY);
        }
        g.setFont(font);
        g.setFill(renk);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, p.getX(), p.getY());
    }

    /** Yazının kutusuyla birlikte ekranda kaplayacağı genişlik. */
    private static double etiketEni(String yazi, Font font) {
        Text olcu = new Text(yazi);
        olcu.setFont(font);
        return olcu.getLayoutBounds().getWidth() + 2 * YAN_PAY;
    }
}
