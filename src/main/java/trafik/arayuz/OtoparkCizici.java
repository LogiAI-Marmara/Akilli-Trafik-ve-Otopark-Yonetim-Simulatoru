package trafik.arayuz;

import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.ParkYeri;
import trafik.model.Serit;
import trafik.model.YerTipi;

/** Otoparkın haritada görünen zemin katı: ortada koridor, iki yanında çizgili yerler. Üst katlar otopark penceresindedir. */
class OtoparkCizici {
    private static final Color ZEMIN = Color.web("#565c64");
    private static final Color DUVAR = Color.web("#8b9097");
    private static final Color CIZGI = Color.web("#ffffff", 0.85);
    private static final Color KORIDOR_CIZGISI = Color.web("#ffffff", 0.4);
    private static final Color KARARTMA = Color.web("#000000", 0.5);
    private static final double DUVAR_KALINLIGI = 2;
    private static final double CIZGI_KALINLIGI = 0.8;
    /** Özel yerin boyalı zemini çizgilerden bu kadar içeridedir. */
    private static final double BOYA_PAYI = 1;
    private static final double REZERVE_PAYI = 2;
    private static final double REZERVE_KALINLIGI = 1.4;
    private static final Font ISARET_FONTU = Font.font("Segoe UI Symbol", 11);

    static void ciz(GraphicsContext g, Otopark o) {
        Serit s = o.getSerit();
        Rectangle2D alan = kutu(o);
        Cizim.kutu(g, new Rectangle2D(alan.getMinX() + 2, alan.getMinY() + 2, alan.getWidth(), alan.getHeight()), Cizim.GOLGE);
        Cizim.kutu(g, alan, ZEMIN);
        g.setStroke(DUVAR);
        g.setLineWidth(DUVAR_KALINLIGI);
        g.strokeRect(alan.getMinX(), alan.getMinY(), alan.getWidth(), alan.getHeight());
        // giriş: yoldan koridora uzanan, duvarı kesen asfalt
        double yariGiris = Otopark.GIRIS_GENISLIGI / 2 - DUVAR_KALINLIGI;
        Cizim.kutu(g, Cizim.seritKutusu(s, o.getSeritKonumu() - yariGiris, o.getSeritKonumu() + yariGiris,
                Serit.GENISLIK / 2, Otopark.YOLA_UZAKLIK + Otopark.YER_BOYU), ZEMIN);

        double koridorOrtasi = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2;
        g.setLineDashes(5, 4);
        Cizim.cizgi(g, s.kenarNoktasi(o.alanBaslangici() + DUVAR_KALINLIGI, koridorOrtasi),
                s.kenarNoktasi(o.alanBaslangici() + o.alanUzunlugu() - DUVAR_KALINLIGI, koridorOrtasi), CIZGI_KALINLIGI, KORIDOR_CIZGISI);
        g.setLineDashes();
        for (int i = 0; i < o.getKatKapasitesi(); i++) {
            yerCiz(g, o, i);
        }
    }

    /** Sürekli değişenler: rezerve yerlerin kesikli amber çerçevesi ve kapalı otoparkın kararması. */
    static void durumuCiz(GraphicsContext g, Otopark o) {
        g.setStroke(Cizim.AMBER);
        g.setLineWidth(REZERVE_KALINLIGI);
        g.setLineDashes(3, 2);
        for (int i = 0; i < o.getKatKapasitesi(); i++) {
            if (o.getYer(i).rezerveMi()) {
                Rectangle2D k = Cizim.genislet(yerKutusu(o, i), -REZERVE_PAYI);
                g.strokeRect(k.getMinX(), k.getMinY(), k.getWidth(), k.getHeight());
            }
        }
        g.setLineDashes();
        if (o.isKapali()) {
            Cizim.kutu(g, kutu(o), KARARTMA);
        }
    }

    /** Yerin iki yan çizgisi, özel yerse boyası ve işareti. */
    private static void yerCiz(GraphicsContext g, Otopark o, int i) {
        Serit s = o.getSerit();
        ParkYeri yer = o.getYer(i);
        double bas = o.getSeritKonumu() + o.yerIleri(i) - Otopark.YER_GENISLIGI / 2;
        double son = bas + Otopark.YER_GENISLIGI;
        double ic = Otopark.YOLA_UZAKLIK + o.yerIceri(i) - Otopark.YER_BOYU / 2;
        double dis = ic + Otopark.YER_BOYU;
        if (yer.getTip() != YerTipi.NORMAL) {
            Cizim.kutu(g, Cizim.genislet(yerKutusu(o, i), -BOYA_PAYI), yer.getTip() == YerTipi.SARJ ? Cizim.SARJ_YESILI : Cizim.ENGELLI_MAVISI);
            g.setFont(ISARET_FONTU);
            g.setTextAlign(TextAlignment.CENTER);
            g.setTextBaseline(VPos.CENTER);
            g.setFill(Color.WHITE);
            Nokta orta = o.yerKonumu(i);
            g.fillText(yer.getTip() == YerTipi.SARJ ? "⚡" : "♿", orta.getX(), orta.getY());
        }
        Cizim.cizgi(g, s.kenarNoktasi(bas, ic), s.kenarNoktasi(bas, dis), CIZGI_KALINLIGI, CIZGI);
        Cizim.cizgi(g, s.kenarNoktasi(son, ic), s.kenarNoktasi(son, dis), CIZGI_KALINLIGI, CIZGI);
    }

    private static Rectangle2D yerKutusu(Otopark o, int i) {
        double bas = o.getSeritKonumu() + o.yerIleri(i) - Otopark.YER_GENISLIGI / 2;
        double ic = Otopark.YOLA_UZAKLIK + o.yerIceri(i) - Otopark.YER_BOYU / 2;
        return Cizim.seritKutusu(o.getSerit(), bas, bas + Otopark.YER_GENISLIGI, ic, ic + Otopark.YER_BOYU);
    }

    /** Otoparkın kapladığı alan. */
    static Rectangle2D kutu(Otopark o) {
        return Cizim.seritKutusu(o.getSerit(), o.alanBaslangici(), o.alanBaslangici() + o.alanUzunlugu(),
                Otopark.YOLA_UZAKLIK, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK);
    }
}
