package trafik.arayuz;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.layout.StackPane;
import trafik.model.Otopark;

/** Otoparkın bütün katlarını gösteren bölüm. Ekran kartı 3D çizebiliyorsa 3D, çizemiyorsa 2D alt sınıfı kullanılır. */
abstract class KatGorunumu extends StackPane {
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
}
