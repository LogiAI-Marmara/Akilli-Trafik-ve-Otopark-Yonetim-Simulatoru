package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import trafik.model.AracDurumu;
import trafik.model.Arac;
import trafik.model.Harita;
import trafik.model.IsikRengi;
import trafik.model.Kavsak;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.SehirGirisi;
import trafik.model.Serit;
import trafik.model.Simulasyon;
import trafik.model.Yol;

/**
 * Simülasyonu Canvas'a çizer. Model koordinatları (1140 x 740) pencereye sığacak şekilde ölçeklenir.
 * Binalar, ağaçlar ve gölet yalnızca süstür; modelde yoktur.
 */
public class HaritaCizici {
    // Gece şehir paleti: koyu zemin, açık gri, tek vurgu amber
    private static final Color ARKA = Color.web("#0d1116");
    private static final Color ZEMIN = Color.web("#141a21");
    private static final Color KALDIRIM = Color.web("#222a33");
    private static final Color ASFALT = Color.web("#2b313a");
    private static final Color AMBER = Color.web("#f2a93b");
    private static final Color YAZI = Color.web("#d5dbe3");
    private static final Color SOLUK_YAZI = Color.web("#8b97a5");
    private static final Color YESIL = Color.web("#4cc38a");
    private static final Color SARI = Color.web("#f2c94c");
    private static final Color KIRMIZI = Color.web("#e5534b");
    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    private final Canvas canvas;
    private double olcek = 1;
    private double kaymaX = 0;
    private double kaymaY = 0;

    // süsler (harita değişince yeniden hazırlanır)
    private Harita dekorHaritasi;
    private final List<double[]> bloklar = new ArrayList<>();     // x, y, w, h
    private final List<double[]> binalar = new ArrayList<>();     // x, y, w, h, ton
    private final List<double[]> pencereler = new ArrayList<>();  // x, y, sıcak mı (1/0)
    private final List<double[]> agaclar = new ArrayList<>();     // x, y, yarıçap
    private double[] parkAlani;

    public HaritaCizici(Canvas canvas) {
        this.canvas = canvas;
    }

    /** Fare koordinatını harita koordinatına çevirir. */
    public Nokta ekrandanHaritaya(double x, double y) {
        return new Nokta((x - kaymaX) / olcek, (y - kaymaY) / olcek);
    }

    public void ciz(Simulasyon sim, Arac secili, double zaman) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        g.setFill(ARKA);
        g.fillRect(0, 0, w, h);

        Harita harita = sim.getHarita();
        if (harita != dekorHaritasi) {
            dekorHazirla(harita);
        }
        olcek = Math.min(w / Harita.GENISLIK, h / Harita.YUKSEKLIK);
        kaymaX = (w - Harita.GENISLIK * olcek) / 2;
        kaymaY = (h - Harita.YUKSEKLIK * olcek) / 2;

        g.save();
        g.translate(kaymaX, kaymaY);
        g.scale(olcek, olcek);
        g.setFill(ZEMIN);
        g.fillRect(0, 0, Harita.GENISLIK, Harita.YUKSEKLIK);

        zeminCiz(g);
        yollariCiz(g, harita);
        sokakLambalariCiz(g, harita);
        for (Otopark o : harita.getOtoparklar()) {
            otoparkCiz(g, o, sim.getSure());
        }
        if (secili != null) {
            rotaCiz(g, harita, secili, zaman);
        }
        for (Arac a : sim.getAraclar()) {
            aracCiz(g, a, zaman);
        }
        if (secili != null && secili.getDurum() != AracDurumu.AYRILDI) {
            Nokta m = secili.getMerkez();
            g.setStroke(AMBER);
            g.setLineWidth(1.6);
            g.setLineDashes();
            g.strokeOval(m.getX() - 15, m.getY() - 15, 30, 30);
        }
        isiklariCiz(g, harita, sim.isAkilliTrafik());
        kapiEtiketleriCiz(g, harita);
        g.restore();

        ustBilgiCiz(g, sim);
        ipucuCiz(g, h);
    }

    // ---------------- Süsler ----------------

    /** Kavşak ızgarasından blokları çıkarır; bloklara bina, park bloğuna ağaç yerleştirir. */
    private void dekorHazirla(Harita harita) {
        dekorHaritasi = harita;
        bloklar.clear();
        binalar.clear();
        pencereler.clear();
        agaclar.clear();
        parkAlani = null;

        List<Double> xler = new ArrayList<>(List.of(0.0, Harita.GENISLIK));
        List<Double> yler = new ArrayList<>(List.of(0.0, Harita.YUKSEKLIK));
        for (Kavsak k : harita.getKavsaklar()) {
            if (!xler.contains(k.getKonum().getX())) xler.add(k.getKonum().getX());
            if (!yler.contains(k.getKonum().getY())) yler.add(k.getKonum().getY());
        }
        xler.sort(null);
        yler.sort(null);

        List<double[]> otoparkKutulari = new ArrayList<>();
        for (Otopark o : harita.getOtoparklar()) {
            otoparkKutulari.add(otoparkKutusu(o, 30));
        }

        Random r = new Random(7);
        for (int i = 0; i + 1 < xler.size(); i++) {
            for (int j = 0; j + 1 < yler.size(); j++) {
                double x1 = xler.get(i) + (i == 0 ? 6 : 21);
                double x2 = xler.get(i + 1) - (i + 2 == xler.size() ? 6 : 21);
                double y1 = yler.get(j) + (j == 0 ? 6 : 21);
                double y2 = yler.get(j + 1) - (j + 2 == yler.size() ? 6 : 21);
                double[] blok = {x1, y1, x2 - x1, y2 - y1};
                bloklar.add(blok);
                // ortadaki blok (2. sütun, 2. satır arası) şehir parkı
                if (i == 2 && j == 2) {
                    parkAlani = blok;
                    agacDik(r, blok);
                } else {
                    binaDik(r, blok, otoparkKutulari);
                }
            }
        }
    }

    private void binaDik(Random r, double[] blok, List<double[]> engeller) {
        double y = blok[1] + 3;
        while (y < blok[1] + blok[3] - 18) {
            double satirYuksekligi = Math.min(30 + r.nextInt(26), blok[1] + blok[3] - 3 - y);
            double x = blok[0] + 3;
            while (x < blok[0] + blok[2] - 18) {
                double gen = Math.min(28 + r.nextInt(30), blok[0] + blok[2] - 3 - x);
                double[] bina = {x + 2, y + 2, gen - 4, satirYuksekligi - 4, r.nextDouble()};
                boolean cakisiyor = false;
                for (double[] e : engeller) {
                    if (bina[0] < e[0] + e[2] && bina[0] + bina[2] > e[0] && bina[1] < e[1] + e[3] && bina[1] + bina[3] > e[1]) {
                        cakisiyor = true;
                    }
                }
                if (!cakisiyor && bina[2] > 10 && bina[3] > 10) {
                    binalar.add(bina);
                    int pencereSayisi = r.nextInt(5);
                    for (int p = 0; p < pencereSayisi; p++) {
                        pencereler.add(new double[] {
                            bina[0] + 3 + r.nextDouble() * (bina[2] - 7),
                            bina[1] + 3 + r.nextDouble() * (bina[3] - 7),
                            r.nextDouble() < 0.7 ? 1 : 0});
                    }
                }
                x += gen;
            }
            y += satirYuksekligi;
        }
    }

    private void agacDik(Random r, double[] blok) {
        double cx = blok[0] + blok[2] / 2;
        double cy = blok[1] + blok[3] / 2;
        for (int i = 0; i < 70; i++) {
            double x = blok[0] + 8 + r.nextDouble() * (blok[2] - 16);
            double y = blok[1] + 8 + r.nextDouble() * (blok[3] - 16);
            double dx = (x - cx) / 62;
            double dy = (y - cy) / 40;
            if (dx * dx + dy * dy > 1) {      // gölette ağaç olmaz
                agaclar.add(new double[] {x, y, 5 + r.nextDouble() * 5});
            }
        }
    }

    /** Otoparkın kapladığı alanın kutusu (pay kadar genişletilmiş): x, y, w, h. */
    private double[] otoparkKutusu(Otopark o, double pay) {
        Nokta[] k = otoparkKoseleri(o);
        double minX = k[0].getX(), maxX = minX, minY = k[0].getY(), maxY = minY;
        for (Nokta n : k) {
            minX = Math.min(minX, n.getX());
            maxX = Math.max(maxX, n.getX());
            minY = Math.min(minY, n.getY());
            maxY = Math.max(maxY, n.getY());
        }
        return new double[] {minX - pay, minY - pay, maxX - minX + 2 * pay, maxY - minY + 2 * pay};
    }

    private Nokta[] otoparkKoseleri(Otopark o) {
        Serit s = o.getSerit();
        double bas = o.alanBaslangici();
        double son = bas + o.getKapasite() * Otopark.YER_GENISLIGI;
        double ic = Otopark.YOLA_UZAKLIK;
        double dis = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK;
        return new Nokta[] {s.kenarNoktasi(bas, ic), s.kenarNoktasi(son, ic), s.kenarNoktasi(son, dis), s.kenarNoktasi(bas, dis)};
    }

    private void zeminCiz(GraphicsContext g) {
        for (double[] b : bloklar) {
            g.setFill(Color.web("#181f27"));
            g.fillRoundRect(b[0], b[1], b[2], b[3], 10, 10);
        }
        if (parkAlani != null) {
            double[] p = parkAlani;
            g.setFill(Color.web("#14231b"));
            g.fillRoundRect(p[0], p[1], p[2], p[3], 14, 14);
            double cx = p[0] + p[2] / 2;
            double cy = p[1] + p[3] / 2;
            g.setFill(Color.web("#12283a"));
            g.fillOval(cx - 55, cy - 33, 110, 66);
            g.setStroke(Color.web("#1d3d55"));
            g.setLineWidth(2);
            g.strokeOval(cx - 55, cy - 33, 110, 66);
            g.setFill(Color.web("#8b97a5", 0.5));
            g.setFont(Font.font(10));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText("Şehir Parkı", cx, cy + 4);
            for (double[] a : agaclar) {
                g.setFill(Color.web("#000000", 0.3));
                g.fillOval(a[0] - a[2] + 2, a[1] - a[2] + 2, a[2] * 2, a[2] * 2);
                g.setFill(Color.web("#1c3a28"));
                g.fillOval(a[0] - a[2], a[1] - a[2], a[2] * 2, a[2] * 2);
                g.setFill(Color.web("#27503a"));
                g.fillOval(a[0] - a[2] * 0.6, a[1] - a[2] * 0.7, a[2] * 1.1, a[2] * 1.1);
            }
        }
        for (double[] b : binalar) {
            g.setFill(Color.web("#000000", 0.35));
            g.fillRect(b[0] + 3, b[1] + 3, b[2], b[3]);
            Color ton = Color.web("#202833").interpolate(Color.web("#2e3947"), b[4]);
            g.setFill(ton);
            g.fillRect(b[0], b[1], b[2], b[3]);
            g.setFill(ton.brighter().deriveColor(0, 1, 1, 0.25));
            g.fillRect(b[0] + 2, b[1] + 2, b[2] - 4, b[3] - 4);
        }
        for (double[] p : pencereler) {
            g.setFill(p[2] == 1 ? Color.web("#f2c46b", 0.75) : Color.web("#9fc3e8", 0.5));
            g.fillRect(p[0], p[1], 2.2, 2.2);
        }
    }

    // ---------------- Yollar ----------------

    private void yollariCiz(GraphicsContext g, Harita harita) {
        g.setLineCap(StrokeLineCap.BUTT);
        g.setLineDashes();
        // önce kaldırım, sonra asfalt: kenarda ince kaldırım şeridi kalır
        for (Yol y : harita.getYollar()) {
            cizgi(g, y.getA().getKonum(), y.getB().getKonum(), 36, KALDIRIM);
        }
        for (Kavsak k : harita.getKavsaklar()) {
            g.setFill(KALDIRIM);
            g.fillRect(k.getKonum().getX() - 18, k.getKonum().getY() - 18, 36, 36);
        }
        for (Yol y : harita.getYollar()) {
            cizgi(g, y.getA().getKonum(), y.getB().getKonum(), 28, ASFALT);
        }
        for (Kavsak k : harita.getKavsaklar()) {
            g.setFill(ASFALT);
            g.fillRect(k.getKonum().getX() - 14, k.getKonum().getY() - 14, 28, 28);
        }
        // orta çizgi (kesikli), durma çizgileri, yaya geçitleri
        for (Yol y : harita.getYollar()) {
            Serit s = y.getGidis();
            Nokta a = s.kenarNoktasi(0, -Serit.YOL_ORTASINA_UZAKLIK);
            Nokta b = s.kenarNoktasi(s.getUzunluk(), -Serit.YOL_ORTASINA_UZAKLIK);
            g.setLineDashes(9, 7);
            cizgi(g, a, b, 1.2, Color.web("#e0b450", 0.45));
            g.setLineDashes();
        }
        for (Kavsak k : harita.getKavsaklar()) {
            for (Serit s : k.getGelenSeritler()) {
                Nokta sol = s.kenarNoktasi(s.getUzunluk() - 1, -Serit.YOL_ORTASINA_UZAKLIK + 0.5);
                Nokta sag = s.kenarNoktasi(s.getUzunluk() - 1, Serit.YOL_ORTASINA_UZAKLIK - 0.5);
                cizgi(g, sol, sag, 2, Color.web("#ffffff", 0.55));
            }
            for (Serit s : k.getCikanSeritler()) {
                // kavşaktan çıkan her kolda yaya geçidi (şeridin başlangıcından geriye doğru 7 birim)
                for (double t = -12; t <= 12; t += 4) {
                    Nokta p1 = s.kenarNoktasi(-7.5, t - Serit.YOL_ORTASINA_UZAKLIK);
                    Nokta p2 = s.kenarNoktasi(-1.5, t - Serit.YOL_ORTASINA_UZAKLIK);
                    cizgi(g, p1, p2, 2, Color.web("#ffffff", 0.16));
                }
            }
        }
        // kapalı yollar
        for (Yol y : harita.getYollar()) {
            if (y.isKapali()) {
                kapaliYolCiz(g, y);
            }
        }
    }

    private void kapaliYolCiz(GraphicsContext g, Yol y) {
        Serit s = y.getGidis();
        cizgi(g, s.kenarNoktasi(0, -Serit.YOL_ORTASINA_UZAKLIK), s.kenarNoktasi(s.getUzunluk(), -Serit.YOL_ORTASINA_UZAKLIK),
                28, Color.web("#3a1618", 0.55));
        // iki uçta kırmızı-beyaz bariyer
        for (double konum : new double[] {6, s.getUzunluk() - 6}) {
            for (int i = 0; i < 6; i++) {
                double t1 = -14 + i * 4.67 - Serit.YOL_ORTASINA_UZAKLIK;
                Nokta p1 = s.kenarNoktasi(konum, t1);
                Nokta p2 = s.kenarNoktasi(konum, t1 + 4.67);
                cizgi(g, p1, p2, 4, i % 2 == 0 ? KIRMIZI : Color.web("#f0f0f0"));
            }
        }
        Nokta orta = s.kenarNoktasi(s.getUzunluk() / 2, -Serit.YOL_ORTASINA_UZAKLIK);
        etiket(g, "KAPALI", orta.getX(), orta.getY(), KIRMIZI, Color.web("#1a0b0c", 0.9));
    }

    private void sokakLambalariCiz(GraphicsContext g, Harita harita) {
        for (Kavsak k : harita.getKavsaklar()) {
            double x = k.getKonum().getX();
            double y = k.getKonum().getY();
            g.setFill(new RadialGradient(0, 0, x, y, 75, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#f2a93b", 0.11)), new Stop(1, Color.web("#f2a93b", 0))));
            g.fillOval(x - 75, y - 75, 150, 150);
        }
    }

    // ---------------- Işıklar ----------------

    private void isiklariCiz(GraphicsContext g, Harita harita, boolean akilli) {
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 9));
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        for (Kavsak k : harita.getKavsaklar()) {
            for (Serit s : k.getGelenSeritler()) {
                Nokta p = s.kenarNoktasi(s.getUzunluk() - 2, Serit.YOL_ORTASINA_UZAKLIK + 6);
                Color renk = isikRengi(k.isikRengi(s));
                g.setFill(new RadialGradient(0, 0, p.getX(), p.getY(), 10, false, CycleMethod.NO_CYCLE,
                        new Stop(0, renk.deriveColor(0, 1, 1, 0.55)), new Stop(1, renk.deriveColor(0, 1, 1, 0))));
                g.fillOval(p.getX() - 10, p.getY() - 10, 20, 20);
                g.setFill(Color.web("#0a0d11"));
                g.fillOval(p.getX() - 4.2, p.getY() - 4.2, 8.4, 8.4);
                g.setFill(renk);
                g.fillOval(p.getX() - 2.9, p.getY() - 2.9, 5.8, 5.8);

                int bekleyen = s.bekleyenAracSayisi();
                if (bekleyen > 0) {
                    Nokta r = s.kenarNoktasi(s.getUzunluk() - 16, Serit.YOL_ORTASINA_UZAKLIK + 15);
                    g.setFill(Color.web("#0a0d11", 0.85));
                    g.fillRoundRect(r.getX() - 7, r.getY() - 6, 14, 12, 6, 6);
                    g.setStroke(akilli ? AMBER : SOLUK_YAZI);
                    g.setLineWidth(1);
                    g.strokeRoundRect(r.getX() - 7, r.getY() - 6, 14, 12, 6, 6);
                    g.setFill(YAZI);
                    g.fillText(String.valueOf(bekleyen), r.getX(), r.getY() + 0.5);
                }
            }
        }
        g.setTextBaseline(VPos.BASELINE);
    }

    private static Color isikRengi(IsikRengi r) {
        if (r == IsikRengi.YESIL) return YESIL;
        if (r == IsikRengi.SARI) return SARI;
        return KIRMIZI;
    }

    // ---------------- Otoparklar ----------------

    private void otoparkCiz(GraphicsContext g, Otopark o, double sure) {
        Serit s = o.getSerit();
        Nokta[] k = otoparkKoseleri(o);
        Color durumRengi = dolulukRengi(o);

        // girişten otoparka giden kısa bağlantı yolu
        Nokta g1 = s.kenarNoktasi(o.getKonum() - 7, Serit.YOL_ORTASINA_UZAKLIK);
        Nokta g2 = s.kenarNoktasi(o.getKonum() + 7, Otopark.YOLA_UZAKLIK + 1);
        g.setFill(ASFALT);
        g.fillRect(Math.min(g1.getX(), g2.getX()), Math.min(g1.getY(), g2.getY()),
                Math.abs(g1.getX() - g2.getX()), Math.abs(g1.getY() - g2.getY()));

        double[] xs = {k[0].getX(), k[1].getX(), k[2].getX(), k[3].getX()};
        double[] ys = {k[0].getY(), k[1].getY(), k[2].getY(), k[3].getY()};
        g.setFill(Color.web("#1d232c"));
        g.fillPolygon(xs, ys, 4);
        g.setStroke(durumRengi);
        g.setLineWidth(1.5);
        g.setLineDashes();
        g.strokePolygon(xs, ys, 4);

        // park yeri çizgileri
        for (int i = 1; i < o.getKapasite(); i++) {
            double d = o.alanBaslangici() + i * Otopark.YER_GENISLIGI;
            cizgi(g, s.kenarNoktasi(d, Otopark.YOLA_UZAKLIK + 5), s.kenarNoktasi(d, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK - 2),
                    1, Color.web("#ffffff", 0.22));
        }
        // rezerve yerler: sahibinin renginde kesikli çerçeve
        for (int i = 0; i < o.getKapasite(); i++) {
            if (o.rezerveMi(i)) {
                double d = o.alanBaslangici() + i * Otopark.YER_GENISLIGI;
                Nokta[] y = {
                    s.kenarNoktasi(d + 3, Otopark.YOLA_UZAKLIK + 5), s.kenarNoktasi(d + Otopark.YER_GENISLIGI - 3, Otopark.YOLA_UZAKLIK + 5),
                    s.kenarNoktasi(d + Otopark.YER_GENISLIGI - 3, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK - 4), s.kenarNoktasi(d + 3, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK - 4)};
                g.setStroke(Color.web(o.getYer(i).getRenk()));
                g.setLineWidth(1.4);
                g.setLineDashes(3, 3);
                g.strokePolygon(new double[] {y[0].getX(), y[1].getX(), y[2].getX(), y[3].getX()},
                        new double[] {y[0].getY(), y[1].getY(), y[2].getY(), y[3].getY()}, 4);
                g.setLineDashes();
            }
        }

        // etiket: ad ve doluluk/ücret; yatay otoparkta dış kenarın ötesinde, dikeyde otoparkın başında
        Nokta e = s.yatayMi()
                ? s.kenarNoktasi(o.getKonum(), Otopark.YOLA_UZAKLIK + Otopark.DERINLIK + 15)
                : s.kenarNoktasi(o.alanBaslangici() - 14, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2);
        String yazi = o.getAd() + "   " + o.doluYerSayisi() + "/" + o.getKapasite() + "  ·  " + (int) o.guncelUcret() + " ₺";
        etiket(g, yazi, e.getX(), e.getY(), durumRengi, Color.web("#0d1116", 0.85));

        Nokta orta = s.kenarNoktasi(o.getKonum(), Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2);
        if (o.isKapali()) {
            g.setFill(Color.web("#000000", 0.55));
            g.fillPolygon(xs, ys, 4);
            etiket(g, "KAPALI", orta.getX(), orta.getY(), KIRMIZI, Color.web("#1a0b0c", 0.9));
        }
        double gecen = sure - o.getSonGeriCevirme();
        if (gecen < 2.5) {
            Nokta d = s.kenarNoktasi(o.getKonum(), -20 - gecen * 6);
            g.setGlobalAlpha(1 - gecen / 2.5);
            etiket(g, o.isKapali() ? "KAPALI!" : "DOLU!", d.getX(), d.getY(), Color.web("#ffffff"), KIRMIZI);
            g.setGlobalAlpha(1);
        }
    }

    private static Color dolulukRengi(Otopark o) {
        if (o.isKapali()) return SOLUK_YAZI;
        double d = o.doluluk();
        if (d >= 1) return KIRMIZI;
        if (d >= 0.7) return SARI;
        return YESIL;
    }

    // ---------------- Araçlar ----------------

    private void aracCiz(GraphicsContext g, Arac a, double zaman) {
        Nokta m = a.getMerkez();
        double l = a.getUzunluk();
        double w = a.oncelikliMi() ? 10 : 9;
        boolean yolda = a.getDurum() == AracDurumu.YOLDA;
        Color renk = Color.web(a.getRenk());

        g.save();
        g.translate(m.getX(), m.getY());
        g.rotate(Math.toDegrees(a.getAci()));

        if (yolda) {
            // farların yola düşen ışığı
            g.setFill(Color.web("#ffe6aa", 0.07));
            g.fillPolygon(new double[] {l / 2, l / 2 + 30, l / 2 + 30, l / 2},
                    new double[] {-w / 2 + 1, -w / 2 - 7, w / 2 + 7, w / 2 - 1}, 4);
        }
        if (a.oncelikliMi()) {
            boolean kirmizi = (zaman % 0.5) < 0.25;
            Color cakar = kirmizi ? Color.web("#ff3b3b") : Color.web("#3b7bff");
            g.setFill(new RadialGradient(0, 0, 0, 0, 26, false, CycleMethod.NO_CYCLE,
                    new Stop(0, cakar.deriveColor(0, 1, 1, 0.45)), new Stop(1, cakar.deriveColor(0, 1, 1, 0))));
            g.fillOval(-26, -26, 52, 52);
        }
        // gölge ve gövde
        g.setFill(Color.web("#000000", 0.4));
        g.fillRoundRect(-l / 2 + 1.5, -w / 2 + 1.5, l, w, 4, 4);
        g.setFill(renk);
        g.fillRoundRect(-l / 2, -w / 2, l, w, 4, 4);
        // tavan, ön ve arka cam
        g.setFill(renk.brighter().deriveColor(0, 0.9, 1, 0.55));
        g.fillRoundRect(-l / 2 + 4.6, -w / 2 + 1.5, l - 11.6, w - 3, 2, 2);
        g.setFill(Color.web("#121821", 0.9));
        g.fillRoundRect(l / 2 - 7, -w / 2 + 1.2, 3.2, w - 2.4, 1.5, 1.5);
        g.fillRoundRect(-l / 2 + 2.2, -w / 2 + 1.5, 2.2, w - 3, 1, 1);
        // farlar
        g.setFill(Color.web("#fff3c4"));
        g.fillOval(l / 2 - 1.9, -w / 2 + 0.6, 1.8, 1.8);
        g.fillOval(l / 2 - 1.9, w / 2 - 2.4, 1.8, 1.8);
        // fren lambaları
        if (yolda && a.isFrenliyor()) {
            g.setFill(Color.web("#ff3b30", 0.35));
            g.fillOval(-l / 2 - 4, -w / 2 - 2, 7, 6);
            g.fillOval(-l / 2 - 4, w / 2 - 4, 7, 6);
            g.setFill(Color.web("#ff3b30"));
            g.fillRect(-l / 2 - 0.4, -w / 2 + 0.6, 1.4, 2.2);
            g.fillRect(-l / 2 - 0.4, w / 2 - 2.8, 1.4, 2.2);
        }
        // sinyal (yanıp söner); yerel koordinatta +y aracın sağıdır
        int sinyal = a.sinyal();
        if (sinyal != 0 && (zaman % 0.7) < 0.35) {
            double y = sinyal > 0 ? w / 2 - 1 : -w / 2 + 1;
            g.setFill(Color.web("#ffae1a", 0.45));
            g.fillOval(l / 2 - 5, y - 3.5, 7, 7);
            g.fillOval(-l / 2 - 2, y - 3.5, 7, 7);
            g.setFill(Color.web("#ffae1a"));
            g.fillOval(l / 2 - 2.6, y - 1.1, 2.2, 2.2);
            g.fillOval(-l / 2 + 0.4, y - 1.1, 2.2, 2.2);
        }
        if (a.oncelikliMi()) {
            g.setFill(KIRMIZI);
            g.fillRect(-l / 2 + 1.5, -1, l - 3, 2);
            boolean kirmizi = (zaman % 0.5) < 0.25;
            g.setFill(kirmizi ? Color.web("#ff3b3b") : Color.web("#1f5bff"));
            g.fillRect(-1, -w / 2 + 1, 3, w / 2 - 1);
            g.setFill(kirmizi ? Color.web("#1f5bff") : Color.web("#ff3b3b"));
            g.fillRect(-1, 0, 3, w / 2 - 1);
        }
        g.restore();
    }

    /** Seçili aracın hedefine kadar kalan rotası: kayan kesikli çizgi ve hedefte nabız gibi atan halka. */
    private void rotaCiz(GraphicsContext g, Harita harita, Arac a, double zaman) {
        if (a.getDurum() != AracDurumu.YOLDA) {
            return;
        }
        List<Nokta> noktalar = new ArrayList<>();
        noktalar.add(a.getMerkez());
        Serit s = a.getSerit();
        Otopark o = a.getHedefOtopark();
        Nokta hedef;
        if (o != null && o.getSerit() == s && a.getKonum() <= o.getKonum()) {
            hedef = o.girisNoktasi(0);
        } else {
            noktalar.add(s.getBitisNoktasi());
            List<Serit> rota = (o != null) ? harita.rotaBul(s, o) : harita.rotaBul(s, a.getHedefGiris());
            if (rota == null) {
                return;
            }
            for (int i = 0; i < rota.size(); i++) {
                Serit r = rota.get(i);
                noktalar.add(r.getBaslangicNoktasi());
                if (i < rota.size() - 1 || o == null) {
                    noktalar.add(r.getBitisNoktasi());
                }
            }
            hedef = (o != null) ? o.girisNoktasi(0) : a.getHedefGiris().getKonum();
        }
        noktalar.add(hedef);

        double[] xs = new double[noktalar.size()];
        double[] ys = new double[noktalar.size()];
        for (int i = 0; i < noktalar.size(); i++) {
            xs[i] = noktalar.get(i).getX();
            ys[i] = noktalar.get(i).getY();
        }
        g.setStroke(AMBER.deriveColor(0, 1, 1, 0.9));
        g.setLineWidth(2.4);
        g.setLineDashes(7, 6);
        g.setLineDashOffset(-zaman * 24);
        g.strokePolyline(xs, ys, xs.length);
        g.setLineDashes();
        g.setLineDashOffset(0);

        double nabiz = 6 + 5 * ((zaman * 1.5) % 1);
        g.setStroke(AMBER.deriveColor(0, 1, 1, 1 - ((zaman * 1.5) % 1)));
        g.setLineWidth(2);
        g.strokeOval(hedef.getX() - nabiz, hedef.getY() - nabiz, nabiz * 2, nabiz * 2);
        g.setFill(AMBER);
        g.fillOval(hedef.getX() - 3, hedef.getY() - 3, 6, 6);
    }

    // ---------------- Yazılar ----------------

    private void kapiEtiketleriCiz(GraphicsContext g, Harita harita) {
        for (SehirGirisi kapi : harita.getGirisler()) {
            Serit giden = kapi.getCikanSeritler().get(0);
            Nokta p = giden.kenarNoktasi(46, -38);
            etiket(g, kapi.getAd().toUpperCase(TURKCE) + " GİRİŞİ", p.getX(), p.getY(), AMBER, Color.web("#0d1116", 0.85));
        }
    }

    /** Ortası (x, y) olan, arka planlı küçük yazı kutusu. */
    private void etiket(GraphicsContext g, String yazi, double x, double y, Color yaziRengi, Color zemin) {
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        double gen = yazi.length() * 5.6 + 12;
        g.setFill(zemin);
        g.fillRoundRect(x - gen / 2, y - 8, gen, 16, 8, 8);
        g.setFill(yaziRengi);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, x, y + 0.5);
        g.setTextBaseline(VPos.BASELINE);
    }

    /** Sol üstte iki modun durumu (ekran görüntülerinde de görünsün diye haritanın üzerinde). */
    private void ustBilgiCiz(GraphicsContext g, Simulasyon sim) {
        String yazi = "IŞIKLAR: " + (sim.isAkilliTrafik() ? "AKILLI" : "SABİT SÜRELİ")
                + "     OTOPARK: " + (sim.isAkilliOtopark() ? "AKILLI" : "KLASİK");
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        double gen = yazi.length() * 6.6 + 20;
        g.setFill(Color.web("#0d1116", 0.85));
        g.fillRoundRect(12, 10, gen, 24, 12, 12);
        g.setFill(AMBER);
        g.setTextAlign(TextAlignment.LEFT);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, 22, 22.5);
        g.setTextBaseline(VPos.BASELINE);
    }

    private void ipucuCiz(GraphicsContext g, double h) {
        String yazi = "Araca tıkla: rotasını izle   ·   Otoparka tıkla: kapat / aç   ·   Yola tıkla: kapat / aç";
        g.setFont(Font.font("Segoe UI", 11));
        g.setFill(Color.web("#0d1116", 0.8));
        g.fillRoundRect(12, h - 32, yazi.length() * 5.5 + 20, 22, 11, 11);
        g.setFill(SOLUK_YAZI);
        g.setTextAlign(TextAlignment.LEFT);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, 22, h - 21);
        g.setTextBaseline(VPos.BASELINE);
    }

    private static void cizgi(GraphicsContext g, Nokta a, Nokta b, double kalinlik, Color renk) {
        g.setStroke(renk);
        g.setLineWidth(kalinlik);
        g.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
    }
}
