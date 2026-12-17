package trafik.arayuz;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import trafik.model.Otopark;
import trafik.model.ParkYeri;

/** Otoparkın bütün katlarını gösteren bölüm. Ekran kartı 3D çizebiliyorsa 3D, çizemiyorsa 2D alt sınıfı kullanılır. */
abstract class KatGorunumu extends StackPane {
    private static final Color BOS_YER = Color.web("#3a4450");

    protected final Otopark otopark;

    protected KatGorunumu(Otopark otopark) {
        this.otopark = otopark;
    }

    /** Katları otoparkın şu anki hâline göre yeniden çizer. */
    abstract void guncelle();

    static KatGorunumu olustur(Otopark otopark) {
        if (Platform.isSupported(ConditionalFeature.SCENE3D)) {
            return new KatGorunumu3D(otopark);
        }
        return new KatGorunumu2D(otopark);
    }

    /** Yerin zemin rengi: haritadaki gibi engelli yeri mavi, şarj yeri yeşil. */
    protected static Color zeminRengi(ParkYeri yer) {
        return switch (yer.getTip()) {
            case NORMAL -> BOS_YER;
            case ENGELLI -> HaritaCizici.ENGELLI_MAVISI;
            case SARJ -> HaritaCizici.SARJ_YESILI;
        };
    }
}
