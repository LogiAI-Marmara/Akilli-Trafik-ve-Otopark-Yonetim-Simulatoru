package simulator.arayuz;

import java.util.ArrayList;
import java.util.Locale;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import simulator.model.Arac;
import simulator.model.Kavsak;
import simulator.model.TrafikIsigi;

// Kavşağı, kuyrukları ve trafik ışıklarını JavaFX şekilleriyle çizen görünüm.
public class KavsakGorunumu extends Pane {
    private static final double KENAR_BOSLUGU = 16;
    private static final double BASLIK_ALANI = 32;
    private static final double YOL_GENISLIGI = 48;
    private static final double ARAC_BOYUTU = 24;
    private static final double ARAC_ARALIGI = 6;
    private static final double ISIK_YARICAPI = 10;

    private Kavsak kavsak;

    public KavsakGorunumu() {
        getStyleClass().add("kart");

        ChangeListener<Number> boyutDinleyici = new ChangeListener<Number>() {
            @Override
            public void changed(ObservableValue<? extends Number> obs, Number eski, Number yeni) {
                ciz();
            }
        };
        widthProperty().addListener(boyutDinleyici);
        heightProperty().addListener(boyutDinleyici);
    }

    // Kavşağı modeldeki güncel duruma göre baştan çizer.
    public void guncelle(Kavsak k) {
        this.kavsak = k;
        ciz();
    }

    private void ciz() {
        getChildren().clear();
        if (kavsak == null) {
            return;
        }

        double genislik = getWidth();
        double yukseklik = getHeight();
        if (genislik <= 0 || yukseklik <= 0) {
            return;
        }

        baslikCiz();

        double merkezX = genislik / 2.0;
        double merkezY = BASLIK_ALANI + (yukseklik - BASLIK_ALANI) / 2.0;

        yollariCiz(genislik, yukseklik, merkezX, merkezY);
        isiklariCiz(merkezX, merkezY);
        kgKuyrugunuCiz(merkezX, merkezY);
        dbKuyrugunuCiz(merkezX, merkezY);
        etiketleriCiz(genislik, merkezX, merkezY);
    }

    private void baslikCiz() {
        Label baslik = new Label("KAVŞAK");
        baslik.getStyleClass().add("bolum-basligi");
        baslik.setLayoutX(KENAR_BOSLUGU);
        baslik.setLayoutY(8);
        getChildren().add(baslik);
    }

    private void yollariCiz(double genislik, double yukseklik, double merkezX, double merkezY) {
        double yariYol = YOL_GENISLIGI / 2.0;

        Rectangle kgYolu = new Rectangle(
                merkezX - yariYol,
                BASLIK_ALANI,
                YOL_GENISLIGI,
                yukseklik - BASLIK_ALANI - KENAR_BOSLUGU
        );
        kgYolu.getStyleClass().add("yol");

        Rectangle dbYolu = new Rectangle(
                KENAR_BOSLUGU,
                merkezY - yariYol,
                genislik - 2 * KENAR_BOSLUGU,
                YOL_GENISLIGI
        );
        dbYolu.getStyleClass().add("yol");

        Line kgDurmaCizgisi = new Line(
                merkezX - yariYol,
                merkezY - yariYol,
                merkezX + yariYol,
                merkezY - yariYol
        );

        Line dbDurmaCizgisi = new Line(
                merkezX - yariYol,
                merkezY - yariYol,
                merkezX - yariYol,
                merkezY + yariYol
        );

        getChildren().addAll(kgYolu, dbYolu, kgDurmaCizgisi, dbDurmaCizgisi);
    }

    private void isiklariCiz(double merkezX, double merkezY) {
        TrafikIsigi isik = kavsak.getIsik();
        boolean kgYesil = isik.kuzeyGuneyYesilMi();
        double yariYol = YOL_GENISLIGI / 2.0;

        Circle kgIsik = new Circle(
                merkezX - yariYol - ISIK_YARICAPI - 8,
                merkezY - yariYol - ISIK_YARICAPI - 4,
                ISIK_YARICAPI
        );
        kgIsik.getStyleClass().add(kgYesil ? "isik-yesil" : "isik-kirmizi");

        Circle dbIsik = new Circle(
                merkezX - yariYol - ISIK_YARICAPI - 4,
                merkezY + yariYol + ISIK_YARICAPI + 8,
                ISIK_YARICAPI
        );
        dbIsik.getStyleClass().add(kgYesil ? "isik-kirmizi" : "isik-yesil");

        getChildren().addAll(kgIsik, dbIsik);

        Label sureEtiketi = new Label(String.valueOf(isik.getKalanSure()));
        sureEtiketi.getStyleClass().add("kuyruk-etiketi");
        if (kgYesil) {
            sureEtiketi.setLayoutX(kgIsik.getCenterX() - ISIK_YARICAPI - 20);
            sureEtiketi.setLayoutY(kgIsik.getCenterY() - 9);
        } else {
            sureEtiketi.setLayoutX(dbIsik.getCenterX() - ISIK_YARICAPI - 20);
            sureEtiketi.setLayoutY(dbIsik.getCenterY() - 9);
        }
        getChildren().add(sureEtiketi);
    }

    private void kgKuyrugunuCiz(double merkezX, double merkezY) {
        ArrayList<Arac> kuyruk = kavsak.getKuzeyGuney().getKuyruk();
        double durmaY = merkezY - YOL_GENISLIGI / 2.0;
        double kullanilabilirUzunluk = durmaY - BASLIK_ALANI - ARAC_ARALIGI;
        int maxArac = (int) (kullanilabilirUzunluk / (ARAC_BOYUTU + ARAC_ARALIGI));
        if (maxArac <= 0 || kuyruk.isEmpty()) {
            return;
        }

        double x = merkezX - ARAC_BOYUTU / 2.0;
        boolean tasmaVar = kuyruk.size() > maxArac;
        int cizilecekSayi = tasmaVar ? maxArac - 1 : kuyruk.size();

        for (int i = 0; i < cizilecekSayi; i++) {
            double y = durmaY - ARAC_ARALIGI - ARAC_BOYUTU - i * (ARAC_BOYUTU + ARAC_ARALIGI);
            Label kutu = aracKutusu(kuyruk.get(i));
            kutu.setLayoutX(x);
            kutu.setLayoutY(y);
            getChildren().add(kutu);
        }

        if (tasmaVar) {
            int kalan = kuyruk.size() - cizilecekSayi;
            double y = durmaY - ARAC_ARALIGI - ARAC_BOYUTU - cizilecekSayi * (ARAC_BOYUTU + ARAC_ARALIGI);
            Label tasmaKutusu = tasmaKutusu(kalan);
            tasmaKutusu.setLayoutX(x);
            tasmaKutusu.setLayoutY(y);
            getChildren().add(tasmaKutusu);
        }
    }

    private void dbKuyrugunuCiz(double merkezX, double merkezY) {
        ArrayList<Arac> kuyruk = kavsak.getDoguBati().getKuyruk();
        double durmaX = merkezX - YOL_GENISLIGI / 2.0;
        double kullanilabilirUzunluk = durmaX - KENAR_BOSLUGU - ARAC_ARALIGI;
        int maxArac = (int) (kullanilabilirUzunluk / (ARAC_BOYUTU + ARAC_ARALIGI));
        if (maxArac <= 0 || kuyruk.isEmpty()) {
            return;
        }

        double y = merkezY - ARAC_BOYUTU / 2.0;
        boolean tasmaVar = kuyruk.size() > maxArac;
        int cizilecekSayi = tasmaVar ? maxArac - 1 : kuyruk.size();

        for (int i = 0; i < cizilecekSayi; i++) {
            double x = durmaX - ARAC_ARALIGI - ARAC_BOYUTU - i * (ARAC_BOYUTU + ARAC_ARALIGI);
            Label kutu = aracKutusu(kuyruk.get(i));
            kutu.setLayoutX(x);
            kutu.setLayoutY(y);
            getChildren().add(kutu);
        }

        if (tasmaVar) {
            int kalan = kuyruk.size() - cizilecekSayi;
            double x = durmaX - ARAC_ARALIGI - ARAC_BOYUTU - cizilecekSayi * (ARAC_BOYUTU + ARAC_ARALIGI);
            Label tasmaKutusu = tasmaKutusu(kalan);
            tasmaKutusu.setLayoutX(x);
            tasmaKutusu.setLayoutY(y);
            getChildren().add(tasmaKutusu);
        }
    }

    private void etiketleriCiz(double genislik, double merkezX, double merkezY) {
        double yariYol = YOL_GENISLIGI / 2.0;

        Label kgEtiketi = new Label("KG: " + kavsak.getKuzeyGuney().kuyrukUzunlugu() + " araç");
        kgEtiketi.getStyleClass().add("kuyruk-etiketi");
        kgEtiketi.setLayoutX(merkezX + yariYol + 12);
        kgEtiketi.setLayoutY(BASLIK_ALANI + 8);

        Label dbEtiketi = new Label("DB: " + kavsak.getDoguBati().kuyrukUzunlugu() + " araç");
        dbEtiketi.getStyleClass().add("kuyruk-etiketi");
        dbEtiketi.setLayoutX(KENAR_BOSLUGU + 4);
        dbEtiketi.setLayoutY(merkezY + yariYol + 8);

        Label otoparkYonu = new Label("→ Otopark");
        otoparkYonu.getStyleClass().add("kuyruk-etiketi");
        otoparkYonu.setLayoutX(genislik - KENAR_BOSLUGU - 76);
        otoparkYonu.setLayoutY(merkezY - yariYol - 22);

        getChildren().addAll(kgEtiketi, dbEtiketi, otoparkYonu);
    }

    private Label aracKutusu(Arac a) {
        Label kutu = new Label(a.tipAdi().substring(0, 1));
        kutu.setMinSize(ARAC_BOYUTU, ARAC_BOYUTU);
        kutu.setPrefSize(ARAC_BOYUTU, ARAC_BOYUTU);
        kutu.setAlignment(Pos.CENTER);
        kutu.getStyleClass().add("arac-" + a.tipAdi().toLowerCase(Locale.ENGLISH));
        return kutu;
    }

    private Label tasmaKutusu(int kalan) {
        Label kutu = new Label("+" + kalan);
        kutu.setMinSize(ARAC_BOYUTU, ARAC_BOYUTU);
        kutu.setPrefSize(ARAC_BOYUTU, ARAC_BOYUTU);
        kutu.setAlignment(Pos.CENTER);
        kutu.getStyleClass().add("kuyruk-etiketi");
        return kutu;
    }
}
