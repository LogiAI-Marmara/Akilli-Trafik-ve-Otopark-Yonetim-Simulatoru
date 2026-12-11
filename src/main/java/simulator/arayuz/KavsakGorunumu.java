package simulator.arayuz;

import java.util.ArrayList;
import java.util.Locale;

import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.util.Duration;
import simulator.model.Arac;
import simulator.model.Kavsak;
import simulator.model.TrafikIsigi;

// Kavşağı, farklı araç şekillerini, lejantı ve geçiş animasyonlarını çizen görünüm.
public class KavsakGorunumu extends Pane {
    private static final double KENAR_BOSLUGU = 16;
    private static final double BASLIK_ALANI = 32;
    private static final double YOL_GENISLIGI = 52;
    private static final double ARAC_SLOT = 28;
    private static final double ARAC_ARALIGI = 6;
    private static final double ISIK_YARICAPI = 10;

    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private Kavsak kavsak;
    private boolean lejantGoster = false;
    private ArrayList<Arac> oncekiKgKuyruk = new ArrayList<Arac>();
    private ArrayList<Arac> oncekiDbKuyruk = new ArrayList<Arac>();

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

    // Araç tiplerini gösteren açıklama kutusunun bu görünümde çizilip çizilmeyeceğini belirler.
    public void setLejantGoster(boolean goster) {
        lejantGoster = goster;
        ciz();
    }

    // Kavşağı güncel duruma göre baştan çizer ve bu adımda geçen araçları kaydırarak gösterir.
    public void guncelle(Kavsak k) {
        ArrayList<Arac> gecenKg = new ArrayList<Arac>();
        ArrayList<Arac> gecenDb = new ArrayList<Arac>();

        if (k != null) {
            ArrayList<Arac> yeniKg = k.getKuzeyGuney().getKuyruk();
            ArrayList<Arac> yeniDb = k.getDoguBati().getKuyruk();

            if (k == this.kavsak) {
                gecenKg = gecenleriBul(oncekiKgKuyruk, yeniKg);
                gecenDb = gecenleriBul(oncekiDbKuyruk, yeniDb);
            }

            oncekiKgKuyruk = new ArrayList<Arac>(yeniKg);
            oncekiDbKuyruk = new ArrayList<Arac>(yeniDb);
        } else {
            oncekiKgKuyruk.clear();
            oncekiDbKuyruk.clear();
        }

        this.kavsak = k;
        ciz();

        if (!gecenKg.isEmpty() || !gecenDb.isEmpty()) {
            gecisAnimasyonuOynat(gecenKg, gecenDb);
        }
    }

    // Önceki kuyrukta olup yeni kuyrukta olmayan ve geçiş adımı atanmış araçları döndürür.
    private ArrayList<Arac> gecenleriBul(ArrayList<Arac> onceki, ArrayList<Arac> yeni) {
        ArrayList<Arac> gecenler = new ArrayList<Arac>();
        for (int i = 0; i < onceki.size(); i++) {
            Arac a = onceki.get(i);
            if (!yeni.contains(a) && a.getGecisAdimi() != -1) {
                gecenler.add(a);
            }
        }
        return gecenler;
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
        if (lejantGoster) {
            lejantCiz();
        }
    }

    private void baslikCiz() {
        String olasilik = String.format(TR, "%.2f", kavsak.getGelmeOlasiligi());
        Label baslik = new Label(kavsak.getAd().toUpperCase(TR) + " · GELME OLASILIĞI " + olasilik);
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
        int maxArac = (int) (kullanilabilirUzunluk / (ARAC_SLOT + ARAC_ARALIGI));
        if (maxArac <= 0 || kuyruk.isEmpty()) {
            return;
        }

        double x = merkezX - ARAC_SLOT / 2.0;
        boolean tasmaVar = kuyruk.size() > maxArac;
        int cizilecekSayi = tasmaVar ? maxArac - 1 : kuyruk.size();

        for (int i = 0; i < cizilecekSayi; i++) {
            double y = durmaY - ARAC_ARALIGI - ARAC_SLOT - i * (ARAC_SLOT + ARAC_ARALIGI);
            StackPane dugum = aracDugumu(kuyruk.get(i).tipAdi(), false);
            dugum.setLayoutX(x);
            dugum.setLayoutY(y);
            getChildren().add(dugum);
        }

        if (tasmaVar) {
            int kalan = kuyruk.size() - cizilecekSayi;
            double y = durmaY - ARAC_ARALIGI - ARAC_SLOT - cizilecekSayi * (ARAC_SLOT + ARAC_ARALIGI);
            Label tasma = tasmaKutusu(kalan);
            tasma.setLayoutX(x);
            tasma.setLayoutY(y);
            getChildren().add(tasma);
        }
    }

    private void dbKuyrugunuCiz(double merkezX, double merkezY) {
        ArrayList<Arac> kuyruk = kavsak.getDoguBati().getKuyruk();
        double durmaX = merkezX - YOL_GENISLIGI / 2.0;
        double kullanilabilirUzunluk = durmaX - KENAR_BOSLUGU - ARAC_ARALIGI;
        int maxArac = (int) (kullanilabilirUzunluk / (ARAC_SLOT + ARAC_ARALIGI));
        if (maxArac <= 0 || kuyruk.isEmpty()) {
            return;
        }

        double y = merkezY - ARAC_SLOT / 2.0;
        boolean tasmaVar = kuyruk.size() > maxArac;
        int cizilecekSayi = tasmaVar ? maxArac - 1 : kuyruk.size();

        for (int i = 0; i < cizilecekSayi; i++) {
            double x = durmaX - ARAC_ARALIGI - ARAC_SLOT - i * (ARAC_SLOT + ARAC_ARALIGI);
            StackPane dugum = aracDugumu(kuyruk.get(i).tipAdi(), true);
            dugum.setLayoutX(x);
            dugum.setLayoutY(y);
            getChildren().add(dugum);
        }

        if (tasmaVar) {
            int kalan = kuyruk.size() - cizilecekSayi;
            double x = durmaX - ARAC_ARALIGI - ARAC_SLOT - cizilecekSayi * (ARAC_SLOT + ARAC_ARALIGI);
            Label tasma = tasmaKutusu(kalan);
            tasma.setLayoutX(x);
            tasma.setLayoutY(y);
            getChildren().add(tasma);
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

    // Sol üst köşeye, başlığın altına araç tiplerini ve şekillerini gösteren açıklama kutusunu çizer.
    private void lejantCiz() {
        VBox lejant = new VBox(2);
        lejant.getChildren().addAll(
                lejantSatiri("Otomobil"),
                lejantSatiri("Motosiklet"),
                lejantSatiri("Kamyon"),
                lejantSatiri("Ambulans")
        );
        lejant.setLayoutX(KENAR_BOSLUGU);
        lejant.setLayoutY(BASLIK_ALANI);
        getChildren().add(lejant);
    }

    private HBox lejantSatiri(String tipAdi) {
        StackPane simge = aracDugumu(tipAdi, true);
        simge.setScaleX(0.75);
        simge.setScaleY(0.75);
        Label etiket = new Label(tipAdi);
        etiket.getStyleClass().add("kuyruk-etiketi");
        // Group, küçültülmüş şeklin satırda da küçük yer kaplamasını sağlar.
        HBox satir = new HBox(6, new Group(simge), etiket);
        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    // Geçen araçları durma çizgisinden kavşak merkezine, oradan doğu koluna (otoparka) kaydırır.
    private void gecisAnimasyonuOynat(ArrayList<Arac> gecenKg, ArrayList<Arac> gecenDb) {
        double genislik = getWidth();
        double yukseklik = getHeight();
        if (genislik <= 0 || yukseklik <= 0) {
            return;
        }

        double merkezX = genislik / 2.0;
        double merkezY = BASLIK_ALANI + (yukseklik - BASLIK_ALANI) / 2.0;
        double durmaY = merkezY - YOL_GENISLIGI / 2.0;
        double durmaX = merkezX - YOL_GENISLIGI / 2.0;
        double hedefX = genislik - KENAR_BOSLUGU - ARAC_SLOT;

        for (int i = 0; i < gecenKg.size(); i++) {
            StackPane dugum = aracDugumu(gecenKg.get(i).tipAdi(), false);
            double baslangicX = merkezX - ARAC_SLOT / 2.0;
            double baslangicY = durmaY - ARAC_SLOT;
            dugum.setLayoutX(baslangicX);
            dugum.setLayoutY(baslangicY);
            getChildren().add(dugum);

            TranslateTransition merkeze = new TranslateTransition(Duration.millis(150), dugum);
            merkeze.setToY((merkezY - ARAC_SLOT / 2.0) - baslangicY);

            TranslateTransition otoparka = new TranslateTransition(Duration.millis(220), dugum);
            otoparka.setToX(hedefX - baslangicX);

            SequentialTransition sira = new SequentialTransition(merkeze, otoparka);
            sira.setDelay(Duration.millis(i * 70));
            sira.setOnFinished(e -> getChildren().remove(dugum));
            sira.play();
        }

        for (int i = 0; i < gecenDb.size(); i++) {
            StackPane dugum = aracDugumu(gecenDb.get(i).tipAdi(), true);
            double baslangicX = durmaX - ARAC_SLOT;
            double baslangicY = merkezY - ARAC_SLOT / 2.0;
            dugum.setLayoutX(baslangicX);
            dugum.setLayoutY(baslangicY);
            getChildren().add(dugum);

            TranslateTransition gecis = new TranslateTransition(Duration.millis(340), dugum);
            gecis.setDelay(Duration.millis(i * 70));
            gecis.setToX(hedefX - baslangicX);
            gecis.setOnFinished(e -> getChildren().remove(dugum));
            gecis.play();
        }
    }

    // Araç tipine göre farklı JavaFX şekli ve içinde tip harfi içeren düğüm oluşturur.
    private StackPane aracDugumu(String tipAdi, boolean yatay) {
        Shape sekil;
        if ("Motosiklet".equals(tipAdi)) {
            sekil = new Circle(10);
        } else if ("Kamyon".equals(tipAdi)) {
            Rectangle kamyon = yatay ? new Rectangle(28, 20) : new Rectangle(20, 28);
            kamyon.setArcWidth(3);
            kamyon.setArcHeight(3);
            sekil = kamyon;
        } else if ("Ambulans".equals(tipAdi)) {
            Polygon elmas = new Polygon(
                    13.0, 0.0,
                    26.0, 13.0,
                    13.0, 26.0,
                    0.0, 13.0
            );
            sekil = elmas;
        } else {
            Rectangle otomobil = yatay ? new Rectangle(24, 18) : new Rectangle(18, 24);
            otomobil.setArcWidth(8);
            otomobil.setArcHeight(8);
            sekil = otomobil;
        }

        sekil.getStyleClass().add("arac-" + tipAdi.toLowerCase(Locale.ENGLISH));

        Label harf = new Label(tipAdi.substring(0, 1));
        StackPane dugum = new StackPane(sekil, harf);
        dugum.setMinSize(ARAC_SLOT, ARAC_SLOT);
        dugum.setPrefSize(ARAC_SLOT, ARAC_SLOT);
        dugum.setAlignment(Pos.CENTER);
        return dugum;
    }

    private Label tasmaKutusu(int kalan) {
        Label kutu = new Label("+" + kalan);
        kutu.setMinSize(ARAC_SLOT, ARAC_SLOT);
        kutu.setPrefSize(ARAC_SLOT, ARAC_SLOT);
        kutu.setAlignment(Pos.CENTER);
        kutu.getStyleClass().add("kuyruk-etiketi");
        return kutu;
    }
}
