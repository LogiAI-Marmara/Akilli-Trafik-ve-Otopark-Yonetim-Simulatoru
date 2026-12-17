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
    private static final Color RAMPA_DUVARI = Color.web("#8b9097");
    /** Rampa bir üst kata vardığında bu renge ulaşır. */
    private static final Color RAMPA_TEPESI = Color.web("#b4bac1");
    /** Rampanın eğimi bu kadar parçada açılan renkle gösterilir. */
    private static final int RAMPA_PARCASI = 7;
    private static final double OK_BOYU = 5;
    private static final double OK_KALINLIGI = 1;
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
        if (o.rampaVarMi()) {
            Cizim.kutu(g, rampaKutusu(o), RAMPA_DUVARI);
        }
        Cizim.kutu(g, alan, ZEMIN);
        g.setStroke(DUVAR);
        g.setLineWidth(DUVAR_KALINLIGI);
        g.strokeRect(alan.getMinX(), alan.getMinY(), alan.getWidth(), alan.getHeight());
        // giriş: yoldan koridora uzanan, duvarı kesen asfalt
        double yariGiris = Otopark.GIRIS_GENISLIGI / 2 - DUVAR_KALINLIGI;
        Cizim.kutu(g, Cizim.seritKutusu(s, o.getSeritKonumu() - yariGiris, o.getSeritKonumu() + yariGiris,
                Serit.GENISLIK / 2, Otopark.YOLA_UZAKLIK + Otopark.YER_BOYU), ZEMIN);

        if (o.rampaVarMi()) {
            rampaCiz(g, o, 1);
            rampaCiz(g, o, -1);
        }
        double koridorOrtasi = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2;
        g.setLineDashes(5, 4);
        Cizim.cizgi(g, s.kenarNoktasi(o.alanBaslangici() + DUVAR_KALINLIGI, koridorOrtasi),
                s.kenarNoktasi(o.alanBaslangici() + o.alanUzunlugu() - DUVAR_KALINLIGI, koridorOrtasi), CIZGI_KALINLIGI, KORIDOR_CIZGISI);
        g.setLineDashes();
        for (int i = 0; i < o.getKatKapasitesi(); i++) {
            yerCiz(g, o, i);
        }
    }

    /**
     * Koridorun ucundaki rampa; yon 1: ilerideki (yukarı çıkan), -1: gerideki (aşağı inen). İki kolu ve dönüş düzlüğü vardır.
     * Yükseldikçe rengi açılır, oklar araçların gidişini gösterir. Duvarın rampaya açılan yeri de burada kesilir.
     */
    private static void rampaCiz(GraphicsContext g, Otopark o, int yon) {
        Serit s = o.getSerit();
        double uc = yon > 0 ? o.alanBaslangici() + o.alanUzunlugu() : o.alanBaslangici();
        double orta = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2;
        double yari = Otopark.KORIDOR / 2 - DUVAR_KALINLIGI / 2;
        double egim = Otopark.RAMPA_BOYU - Otopark.RAMPA_DUZLUGU;
        double parca = egim / RAMPA_PARCASI;
        for (int i = 0; i < RAMPA_PARCASI; i++) {
            double bas = uc + yon * i * parca;
            double yukseklik = (i + 0.5) / RAMPA_PARCASI / 2;        // alt kol 0'dan yarım kata, üst kol yarım kattan bir kata
            Cizim.kutu(g, Cizim.seritKutusu(s, bas, bas + yon * parca, orta, orta + yari), ZEMIN.interpolate(RAMPA_TEPESI, yukseklik));
            Cizim.kutu(g, Cizim.seritKutusu(s, bas, bas + yon * parca, orta - yari, orta), ZEMIN.interpolate(RAMPA_TEPESI, 1 - yukseklik));
        }
        Cizim.kutu(g, Cizim.seritKutusu(s, uc + yon * egim, uc + yon * (Otopark.RAMPA_BOYU - DUVAR_KALINLIGI / 2), orta - yari, orta + yari),
                ZEMIN.interpolate(RAMPA_TEPESI, 0.5));
        Cizim.kutu(g, Cizim.seritKutusu(s, uc - DUVAR_KALINLIGI, uc + DUVAR_KALINLIGI, orta, orta + yari), ZEMIN);
        Cizim.cizgi(g, s.kenarNoktasi(uc, orta), s.kenarNoktasi(uc + yon * egim, orta), DUVAR_KALINLIGI, RAMPA_DUVARI);
        // yukarı çıkan önce uzak koldan ileri gider, yakın koldan döner; aşağı inen aynı biçimde yakın koldan çıkıp uzak koldan gelir
        okCiz(g, s, uc + yon * egim / 2, orta + Otopark.RAMPA_KOLU, 1);
        okCiz(g, s, uc + yon * egim / 2, orta - Otopark.RAMPA_KOLU, -1);
    }

    /** Şeridin yönüne (yon 1) ya da tersine (-1) bakan beyaz ok. */
    private static void okCiz(GraphicsContext g, Serit s, double ileri, double sag, int yon) {
        Nokta uc = s.kenarNoktasi(ileri + yon * OK_BOYU / 2, sag);
        for (int yan = -1; yan <= 1; yan += 2) {
            Cizim.cizgi(g, s.kenarNoktasi(ileri - yon * OK_BOYU / 2, sag + yan * OK_BOYU / 2), uc, OK_KALINLIGI, CIZGI);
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

    /** Rampalar dahil, koridor boyunca uzanan alan. */
    static Rectangle2D rampaKutusu(Otopark o) {
        double orta = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2;
        return Cizim.seritKutusu(o.getSerit(), o.tamBaslangic(), o.tamBaslangic() + o.tamUzunluk(),
                orta - Otopark.KORIDOR / 2 - DUVAR_KALINLIGI / 2, orta + Otopark.KORIDOR / 2 + DUVAR_KALINLIGI / 2);
    }

    /** Otoparkın kapladığı alan (rampalar hariç). */
    static Rectangle2D kutu(Otopark o) {
        return Cizim.seritKutusu(o.getSerit(), o.alanBaslangici(), o.alanBaslangici() + o.alanUzunlugu(),
                Otopark.YOLA_UZAKLIK, Otopark.YOLA_UZAKLIK + Otopark.DERINLIK);
    }
}
