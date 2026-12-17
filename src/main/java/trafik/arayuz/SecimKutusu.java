package trafik.arayuz;

import javafx.geometry.Point2D;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import trafik.model.Arac;
import trafik.model.Insan;

/** Haritada seçilen aracın ya da insanın yanında duran ve onu izleyen açılır kutu: araç balonu ve profil kartları yan yana. */
class SecimKutusu extends HBox {
    /** Kutu seçilenin bu kadar yanında ve üstünde durur; haritanın dışına taşacaksa içeri kaydırılır. */
    private static final double YANA = 22;
    private static final double YUKARI = 14;

    private final AracBalonu balon;
    private final ProfilKutusu profil = new ProfilKutusu();

    /** hedefSec: balondaki "Hedefini değiştir" düğmesine basılınca yapılacak iş. */
    SecimKutusu(Runnable hedefSec) {
        super(6);
        balon = new AracBalonu(hedefSec);
        getChildren().addAll(balon, profil);
        setFillHeight(false);
        setPickOnBounds(false);          // iki kutunun arasındaki boşluk haritaya aittir
        setVisible(false);
    }

    void aracGoster(Arac a, boolean hedefiDegisebilir, Point2D yer) {
        balon.setVisible(true);
        balon.guncelle(a, hedefiDegisebilir);
        profil.aracGoster(a);
        yerlestir(yer);
    }

    void insanGoster(Insan i, Point2D yer) {
        balon.setVisible(false);
        profil.insanGoster(i);
        yerlestir(yer);
    }

    void gizle() {
        setVisible(false);
    }

    /** yer: seçilenin ekrandaki yeri. Sağda yer yoksa kutu sola geçer, böylece seçileni örtmez. */
    private void yerlestir(Point2D yer) {
        setVisible(true);
        autosize();
        Pane harita = (Pane) getParent();
        double x = yer.getX() + YANA;
        if (x + getWidth() > harita.getWidth()) {
            x = Math.max(0, yer.getX() - YANA - getWidth());
        }
        setLayoutX(x);
        setLayoutY(Math.max(0, Math.min(yer.getY() - YUKARI - getHeight(), harita.getHeight() - getHeight())));
    }
}
