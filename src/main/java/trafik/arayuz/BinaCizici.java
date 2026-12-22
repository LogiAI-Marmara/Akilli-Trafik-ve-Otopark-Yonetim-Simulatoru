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

/** Modeldeki binaları (hastane, karakol...) çatısı, işareti ve cephesiyle çizer; otoparktan onlara giden yolu da. */
class BinaCizici {
    private static final Color YURUME_YOLU = Color.web("#d3c9b2");
    private static final Color PENCERE = Color.web("#ffe7a8");
    private static final Color SONUK_PENCERE = Color.web("#252d37");
    private static final double YURUME_YOLU_ENI = 9;
    private static final double CEPHE_BOYU = 10;
    private static final double GOLGE_KAYMASI = 5;
    private static final double PARAPET = 2;
    private static final double PENCERE_ENI = 4;
    private static final double PENCERE_ARALIGI = 7.5;
    /** Hastanenin çatısındaki kırmızı artının kolu ve kalınlığı. */
    private static final double ARTI_BOYU = 20;
    private static final double ARTI_KALINLIGI = 6;
    private static final Font ISARET_FONTU = Font.font("Segoe UI Symbol", FontWeight.BOLD, 17);

    static void ciz(GraphicsContext g, Bina b) {
        if (acilUsMu(b.getTur())) {
            Serit s = b.getSerit();
            Cizim.cizgi(g, s.kenarNoktasi(b.getSeritKonumu(), Serit.GENISLIK / 2), b.getOrta(), Serit.GENISLIK, Cizim.ASFALT);
        }
        Rectangle2D k = kutu(b);
        Color cati = catiRengi(b.getTur());
        g.setFill(Cizim.GOLGE);
        g.fillRect(k.getMinX() + GOLGE_KAYMASI, k.getMinY() + GOLGE_KAYMASI, k.getWidth(), k.getHeight());

        Rectangle2D catiKutusu = new Rectangle2D(k.getMinX(), k.getMinY(), k.getWidth(), k.getHeight() - CEPHE_BOYU);
        Cizim.kutu(g, catiKutusu, cati.brighter());
        Cizim.kutu(g, Cizim.genislet(catiKutusu, -PARAPET), cati);
        isaretCiz(g, b.getTur(), new Nokta(k.getMinX() + k.getWidth() / 2, k.getMinY() + catiKutusu.getHeight() / 2));

        double cepheY = k.getMaxY() - CEPHE_BOYU;
        Cizim.kutu(g, new Rectangle2D(k.getMinX(), cepheY, k.getWidth(), CEPHE_BOYU), cati.deriveColor(0, 1, 0.6, 1));
        pencereleriCiz(g, k, SONUK_PENCERE);
    }

    /** Binanın bütün pencerelerinde ışık yanar. */
    static void isiklariCiz(GraphicsContext g, Bina b) {
        pencereleriCiz(g, kutu(b), PENCERE);
    }

    private static void pencereleriCiz(GraphicsContext g, Rectangle2D k, Color renk) {
        double cepheY = k.getMaxY() - CEPHE_BOYU;
        g.setFill(renk);
        for (double x = k.getMinX() + PENCERE_ENI / 2; x + PENCERE_ENI < k.getMaxX(); x += PENCERE_ARALIGI) {
            g.fillRect(x, cepheY + CEPHE_BOYU * 0.25, PENCERE_ENI, CEPHE_BOYU / 2);
        }
    }

    private static void isaretCiz(GraphicsContext g, BinaTuru tur, Nokta orta) {
        if (tur == BinaTuru.HASTANE) {
            g.setFill(Cizim.KIRMIZI);
            g.fillRect(orta.getX() - ARTI_BOYU / 2, orta.getY() - ARTI_KALINLIGI / 2, ARTI_BOYU, ARTI_KALINLIGI);
            g.fillRect(orta.getX() - ARTI_KALINLIGI / 2, orta.getY() - ARTI_BOYU / 2, ARTI_KALINLIGI, ARTI_BOYU);
            return;
        }
        g.setFont(ISARET_FONTU);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFill(Color.WHITE);
        g.fillText(isaret(tur), orta.getX(), orta.getY());
    }

    /** Otoparkın arkasından binanın kapısına giden yürüme yolu. */
    static void yurumeYoluCiz(GraphicsContext g, Otopark o) {
        g.setLineCap(StrokeLineCap.ROUND);
        Cizim.cizgi(g, o.arkaOrta(), o.getBina().getKapi(), YURUME_YOLU_ENI, YURUME_YOLU);
        g.setLineCap(StrokeLineCap.BUTT);
    }

    /** Binanın kapladığı alan. */
    static Rectangle2D kutu(Bina b) {
        return Cizim.seritKutusu(b.getSerit(), b.alanBaslangici(), b.alanBaslangici() + Bina.GENISLIK,
                Bina.YOLA_UZAKLIK, Bina.YOLA_UZAKLIK + Bina.DERINLIK);
    }

    private static boolean acilUsMu(BinaTuru tur) {
        return tur == BinaTuru.HASTANE || tur == BinaTuru.KARAKOL || tur == BinaTuru.ITFAIYE;
    }

    private static Color catiRengi(BinaTuru tur) {
        return switch (tur) {
            case HASTANE -> Color.web("#e8ebee");
            case KARAKOL -> Color.web("#2f5fae");
            case ITFAIYE -> Color.web("#b5291f");
            case AVM -> Color.web("#c77d1a");
            case OKUL -> Color.web("#7a4f9c");
        };
    }

    private static String isaret(BinaTuru tur) {
        return switch (tur) {
            case KARAKOL -> "★";
            case ITFAIYE -> "112";
            case AVM -> "AVM";
            case OKUL -> "OKUL";
            case HASTANE -> "";        // işareti yazı değil, çizilen artıdır
        };
    }
}
