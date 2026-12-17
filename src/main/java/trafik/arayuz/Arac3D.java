package trafik.arayuz;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.DrawMode;
import javafx.scene.transform.Rotate;
import trafik.model.Otomobil;

/**
 * Otoparkın 3D görünümündeki otomobil: uzun ve alçak gövde, geride duran küçük camlı kabin, dört tekerlek, farlar.
 * Burnu +z yönüne bakar, tekerlekleri y = 0 düzlemine basar (y aşağı doğru büyür).
 */
class Arac3D extends Group {
    private static final Color LASTIK = Color.web("#121212");
    private static final Color CAM = Color.web("#1c2733");
    private static final Color FAR = Color.web("#f5f1dc");
    private static final Color STOP = Color.web("#8f1a1a");

    private static final double BOY = Otomobil.UZUNLUK;
    private static final double EN = 8;
    private static final double GOVDE_YUKSEKLIGI = 2.6;
    /** Gövdenin altı yerden bu kadar yüksektedir. */
    private static final double YERDEN = 1.1;
    private static final double KABIN_BOYU = 8.5;
    private static final double KABIN_ENI = 6.8;
    private static final double CAM_YUKSEKLIGI = 1.9;
    private static final double TAVAN_KALINLIGI = 0.5;
    /** Kabinin ortası gövdenin ortasından bu kadar geridedir. */
    private static final double KABIN_GERISI = 1.6;
    private static final double TEKERLEK_YARICAPI = 1.6;
    private static final double TEKERLEK_ENI = 1.2;
    /** Tekerlekler gövdenin iki ucundan bu kadar içeridedir. */
    private static final double TEKERLEK_PAYI = 3.4;
    private static final double LAMBA_ENI = 1.8;
    private static final double LAMBA_BOYU = 0.9;

    Arac3D(Color renk) {
        double govdeY = -YERDEN - GOVDE_YUKSEKLIGI / 2;
        double camY = -YERDEN - GOVDE_YUKSEKLIGI - CAM_YUKSEKLIGI / 2;
        double tavanY = -YERDEN - GOVDE_YUKSEKLIGI - CAM_YUKSEKLIGI - TAVAN_KALINLIGI / 2;
        getChildren().addAll(
                KatGorunumu3D.kutu(EN, GOVDE_YUKSEKLIGI, BOY, renk, 0, govdeY, 0),
                KatGorunumu3D.kutu(KABIN_ENI, CAM_YUKSEKLIGI, KABIN_BOYU, CAM, 0, camY, -KABIN_GERISI),
                KatGorunumu3D.kutu(KABIN_ENI, TAVAN_KALINLIGI, KABIN_BOYU * 0.8, renk, 0, tavanY, -KABIN_GERISI));
        for (int x = -1; x <= 1; x += 2) {
            double lambaX = x * (EN / 2 - LAMBA_ENI / 2 - 0.3);
            getChildren().add(KatGorunumu3D.kutu(LAMBA_ENI, LAMBA_BOYU, 0.4, FAR, lambaX, govdeY, BOY / 2));
            getChildren().add(KatGorunumu3D.kutu(LAMBA_ENI, LAMBA_BOYU, 0.4, STOP, lambaX, govdeY, -BOY / 2));
            for (int z = -1; z <= 1; z += 2) {
                getChildren().add(tekerlek(x * (EN / 2 - TEKERLEK_ENI / 4), z * (BOY / 2 - TEKERLEK_PAYI)));
            }
        }
    }

    private static Cylinder tekerlek(double x, double z) {
        Cylinder c = new Cylinder(TEKERLEK_YARICAPI, TEKERLEK_ENI);
        c.setMaterial(KatGorunumu3D.mat(LASTIK));
        c.setRotationAxis(Rotate.Z_AXIS);       // silindirin ekseni aracın enine döner
        c.setRotate(90);
        c.setTranslateX(x);
        c.setTranslateY(-TEKERLEK_YARICAPI);
        c.setTranslateZ(z);
        return c;
    }

    /** Rezerve yerde duran, yalnızca kenar çizgileri görünen kutu. */
    static Box rezerveKutusu() {
        double boy = YERDEN + GOVDE_YUKSEKLIGI + CAM_YUKSEKLIGI;
        Box b = KatGorunumu3D.kutu(EN, boy, BOY, Cizim.AMBER, 0, -boy / 2, 0);
        b.setDrawMode(DrawMode.LINE);
        return b;
    }
}
