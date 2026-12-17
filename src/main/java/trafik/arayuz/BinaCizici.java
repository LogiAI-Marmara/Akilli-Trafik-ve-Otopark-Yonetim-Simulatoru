package trafik.arayuz;

import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import trafik.model.Bina;
import trafik.model.BinaTuru;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.Serit;

/** Modeldeki binaları (hastane, karakol...) ve otoparktan onlara giden yürüme yolunu çizer. */
class BinaCizici {
    private static final Color CATI = Color.web("#36414e");
    private static final Color GOLGE = Color.web("#000000", 0.4);
    private static final Color GARAJ_YOLU = Color.web("#2b313a");
    private static final Color YURUME_YOLU = Color.web("#39434e");
    private static final Color YAZI = Color.web("#e6ebf1");
    private static final double GOLGE_KAYMASI = 3;
    private static final double KENAR_KALINLIGI = 2;
    private static final double YURUME_YOLU_ENI = 8;
    private static final Font ISARET_FONTU = Font.font("Segoe UI Symbol", FontWeight.BOLD, 15);
    private static final Font AD_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 9);
    /** İşaret binanın ortasından bu kadar yukarıda, adı bu kadar aşağıdadır. */
    private static final double ISARET_YUKARIDA = 6;
    private static final double AD_ASAGIDA = 10;

    static void ciz(GraphicsContext g, Bina b) {
        Color renk = renk(b.getTur());
        Rectangle2D k = kutu(b, 0);
        if (acilUsMu(b.getTur())) {
            Serit s = b.getSerit();
            HaritaCizici.cizgi(g, s.kenarNoktasi(b.getSeritKonumu(), Serit.GENISLIK / 2), b.getOrta(), Serit.GENISLIK, GARAJ_YOLU);
        }
        g.setFill(GOLGE);
        g.fillRect(k.getMinX() + GOLGE_KAYMASI, k.getMinY() + GOLGE_KAYMASI, k.getWidth(), k.getHeight());
        g.setFill(CATI);
        g.fillRect(k.getMinX(), k.getMinY(), k.getWidth(), k.getHeight());
        g.setStroke(renk);
        g.setLineWidth(KENAR_KALINLIGI);
        g.strokeRect(k.getMinX(), k.getMinY(), k.getWidth(), k.getHeight());

        Nokta orta = b.getOrta();
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFont(ISARET_FONTU);
        g.setFill(renk);
        g.fillText(isaret(b.getTur()), orta.getX(), orta.getY() - ISARET_YUKARIDA);
        g.setFont(AD_FONTU);
        g.setFill(YAZI);
        int iceride = b.getIceridekiler().size();
        g.fillText(b.getAd() + (iceride > 0 ? ": " + iceride + " kişi" : ""), orta.getX(), orta.getY() + AD_ASAGIDA);
        g.setTextBaseline(VPos.BASELINE);
    }

    /** Otoparkın arkasındaki kaldırım ve oradan binanın kapısına giden yol. */
    static void yurumeYoluCiz(GraphicsContext g, Otopark o) {
        g.setLineCap(StrokeLineCap.ROUND);
        HaritaCizici.cizgi(g, o.arkaNokta(0), o.arkaNokta(o.getKatKapasitesi() - 1), YURUME_YOLU_ENI, YURUME_YOLU);
        HaritaCizici.cizgi(g, o.arkaOrta(), o.getBina().getKapi(), YURUME_YOLU_ENI, YURUME_YOLU);
        g.setLineCap(StrokeLineCap.BUTT);
    }

    /** Binanın kapladığı alan, her yandan pay kadar genişletilmiş. */
    static Rectangle2D kutu(Bina b, double pay) {
        return HaritaCizici.kenarKutusu(b.getSerit(), b.alanBaslangici(), Bina.GENISLIK, Bina.YOLA_UZAKLIK, Bina.DERINLIK, pay);
    }

    private static boolean acilUsMu(BinaTuru tur) {
        return tur == BinaTuru.HASTANE || tur == BinaTuru.KARAKOL || tur == BinaTuru.ITFAIYE;
    }

    private static Color renk(BinaTuru tur) {
        return switch (tur) {
            case HASTANE -> Color.web("#f4f4f2");
            case KARAKOL -> Color.web("#5b8def");
            case ITFAIYE -> HaritaCizici.KIRMIZI;
            case AVM -> HaritaCizici.AMBER;
            case OKUL -> Color.web("#b58ae0");
        };
    }

    private static String isaret(BinaTuru tur) {
        return switch (tur) {
            case HASTANE -> "H";
            case KARAKOL -> "★";
            case ITFAIYE -> "112";
            case AVM -> "AVM";
            case OKUL -> "ABC";
        };
    }
}
