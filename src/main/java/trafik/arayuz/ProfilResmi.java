package trafik.arayuz;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Insan;

/**
 * Bir insanın piksel profil resmi. Resim dosyası yoktur: 16 x 16 karelik yüz, saç, sakal ve gözlük desenleri üst üste
 * çizilir, renkleri insanın özelliklerinden gelir. Desende her harf bir renktir: T ten, G gölgeli ten, B göz beyazı,
 * E göz, A ağız, K kıyafet, Y kıyafetin yakası, S saç (ya da örtü), C gözlük; nokta boştur, alttaki görünür.
 */
class ProfilResmi extends Canvas {
    private static final int KARE_SAYISI = 16;
    /** Bir desen karesinin ekrandaki kenarı (piksel). */
    private static final int KARE = 4;

    private static final String[] YUZ = {
        "................",
        "................",
        ".....TTTTTT.....",
        "....TTTTTTTT....",
        "....TTTTTTTT....",
        "....TTTTTTTT....",
        "...TTTTTTTTTT...",
        "...TTBETTEBTT...",
        "....TTTTTTTT....",
        "....TTTGGTTT....",
        "....TTTTTTTT....",
        "....TTAAAATT....",
        ".....TTTTTT.....",
        "......GGGG......",
        "...KKKYGGYKKK...",
        "..KKKKKYYKKKKK..",
    };
    private static final String[] KISA = {
        "................",
        ".....SSSSSS.....",
        "....SSSSSSSS....",
        "...SSSSSSSSSS...",
        "...SSS.SS..SS...",
        "...S........S...",
    };
    private static final String[] KIVIRCIK = {
        "....SS.SS.SS....",
        "...SSSSSSSSSS...",
        "..SSSSSSSSSSSS..",
        "..SSSSSSSSSSSS..",
        "...SS.SS.SS.SS..",
        "..SS........SS..",
        "..S..........S..",
    };
    private static final String[] UZUN = {
        "................",
        ".....SSSSSS.....",
        "...SSSSSSSSSS...",
        "..SSSSSSSSSSSS..",
        "..SSSSSS..SSSS..",
        "..SSS......SSS..",
        "..SS........SS..",
        "..SS........SS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSSS....SSSS..",
        "..SSSS....SSSS..",
    };
    private static final String[] TOPUZ = {
        "......SSSS......",
        ".....SSSSSS.....",
        "....SSSSSSSS....",
        "...SSSSSSSSSS...",
        "...SSSS..SSSS...",
        "...S........S...",
    };
    private static final String[] KEL = {};
    private static final String[] BASORTULU = {
        "................",
        ".....SSSSSS.....",
        "...SSSSSSSSSS...",
        "..SSSSSSSSSSSS..",
        "..SSSS....SSSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSS......SSS..",
        "..SSSS....SSSS..",
        "..SSSSS..SSSSS..",
        "...SSSSSSSSSS...",
        "...SSSSSSSSSS...",
    };
    private static final String[] SAKAL = {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....S......S....",
        "....S......S....",
        "....SSSSSSSS....",
        "....SS....SS....",
        ".....SSSSSS.....",
    };
    private static final String[] GOZLUK = {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....CCCCCCCC....",
        "...CC..CC..CC...",
        "....CCC..CCC....",
    };

    ProfilResmi(Insan i) {
        super(KARE_SAYISI * KARE, KARE_SAYISI * KARE);
        GraphicsContext g = getGraphicsContext2D();
        // zemin kıyafetin açık tonu: her kartın rengi kişiye göre değişir
        g.setFill(Color.web(i.getKiyafetRengi()).interpolate(Color.WHITE, 0.65));
        g.fillRect(0, 0, getWidth(), getHeight());
        desenCiz(g, YUZ, i);
        if (i.isSakalli()) {
            desenCiz(g, SAKAL, i);
        }
        desenCiz(g, sacDeseni(i), i);
        if (i.isGozluklu()) {
            desenCiz(g, GOZLUK, i);
        }
    }

    private static String[] sacDeseni(Insan i) {
        return switch (i.getSacSekli()) {
            case KISA -> KISA;
            case KIVIRCIK -> KIVIRCIK;
            case UZUN -> UZUN;
            case TOPUZ -> TOPUZ;
            case KEL -> KEL;
            case BASORTULU -> BASORTULU;
        };
    }

    private static void desenCiz(GraphicsContext g, String[] desen, Insan i) {
        for (int satir = 0; satir < desen.length; satir++) {
            for (int sutun = 0; sutun < KARE_SAYISI; sutun++) {
                char harf = desen[satir].charAt(sutun);
                if (harf != '.') {
                    g.setFill(renk(harf, i));
                    g.fillRect(sutun * KARE, satir * KARE, KARE, KARE);
                }
            }
        }
    }

    private static Color renk(char harf, Insan i) {
        return switch (harf) {
            case 'T' -> Color.web(i.getTen());
            case 'G' -> Color.web(i.getTen()).deriveColor(0, 1.1, 0.82, 1);
            case 'B' -> Color.WHITE;
            case 'E' -> Color.web(i.getGozRengi());
            case 'A' -> Color.web(i.getTen()).interpolate(Color.web("#a3282c"), 0.6);
            case 'K' -> Color.web(i.getKiyafetRengi());
            case 'Y' -> Color.web(i.getKiyafetRengi()).darker();
            case 'S' -> Color.web(i.getSacRengi());
            default -> Color.web("#20242a");        // gözlük çerçevesi
        };
    }
}
