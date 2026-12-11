package simulator.arayuz;

import java.util.ArrayList;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import simulator.model.Kavsak;
import simulator.model.Otopark;
import simulator.model.Simulasyon;

// Kavşak kuyruklarının ve otopark doluluğunun adımlara göre değişimini iki çizgi grafikte gösterir.
public class GrafikGorunumu extends VBox {
    private LineChart<Number, Number> kuyrukGrafigi;
    private LineChart<Number, Number> dolulukGrafigi;
    private ArrayList<XYChart.Series<Number, Number>> kuyrukSerileri = new ArrayList<XYChart.Series<Number, Number>>();
    private XYChart.Series<Number, Number> dolulukSerisi = new XYChart.Series<Number, Number>();
    private Simulasyon sim;
    private int sonAdim = -1;

    public GrafikGorunumu() {
        super(16);
        getStyleClass().add("panel");

        kuyrukGrafigi = grafikOlustur("Kuyruk uzunluğu (KG + DB, kavşak başına)", "Bekleyen araç");
        dolulukGrafigi = grafikOlustur("Otopark doluluğu (bütün otoparklar)", "Doluluk (%)");

        NumberAxis dolulukEkseni = (NumberAxis) dolulukGrafigi.getYAxis();
        dolulukEkseni.setAutoRanging(false);
        dolulukEkseni.setLowerBound(0);
        dolulukEkseni.setUpperBound(100);
        dolulukEkseni.setTickUnit(20);

        dolulukSerisi.setName("Doluluk");
        dolulukGrafigi.getData().add(dolulukSerisi);

        getChildren().addAll(kuyrukGrafigi, dolulukGrafigi);
    }

    // Simülasyonun o anki durumunu grafiklere yeni bir nokta olarak ekler.
    // Yeni bir simülasyon geldiğinde eski çizgileri siler.
    public void guncelle(Simulasyon s) {
        if (s != sim) {
            temizle();
            sim = s;
        }
        int adim = s.getAdimNo();
        if (adim == sonAdim) {
            return;
        }
        sonAdim = adim;

        ArrayList<Kavsak> kavsaklar = s.getKavsaklar();
        for (int i = 0; i < kavsaklar.size(); i++) {
            Kavsak k = kavsaklar.get(i);
            if (i >= kuyrukSerileri.size()) {
                XYChart.Series<Number, Number> seri = new XYChart.Series<Number, Number>();
                seri.setName(k.getAd());
                kuyrukSerileri.add(seri);
                kuyrukGrafigi.getData().add(seri);
            }
            int kuyruk = k.getKuzeyGuney().kuyrukUzunlugu() + k.getDoguBati().kuyrukUzunlugu();
            kuyrukSerileri.get(i).getData().add(new XYChart.Data<Number, Number>(adim, kuyruk));
        }

        int dolu = 0;
        int kapasite = 0;
        ArrayList<Otopark> otoparklar = s.getOtoparklar();
        for (int i = 0; i < otoparklar.size(); i++) {
            dolu += otoparklar.get(i).doluYerSayisi();
            kapasite += otoparklar.get(i).getKapasite();
        }
        dolulukSerisi.getData().add(new XYChart.Data<Number, Number>(adim, 100.0 * dolu / kapasite));
    }

    private void temizle() {
        kuyrukGrafigi.getData().clear();
        kuyrukSerileri.clear();
        dolulukSerisi.getData().clear();
        sonAdim = -1;
    }

    private LineChart<Number, Number> grafikOlustur(String baslik, String yEkseniAdi) {
        NumberAxis xEkseni = new NumberAxis();
        xEkseni.setLabel("Adım");
        xEkseni.setForceZeroInRange(true);
        NumberAxis yEkseni = new NumberAxis();
        yEkseni.setLabel(yEkseniAdi);
        yEkseni.setForceZeroInRange(true);

        LineChart<Number, Number> grafik = new LineChart<Number, Number>(xEkseni, yEkseni);
        grafik.setTitle(baslik);
        grafik.setAnimated(false);
        grafik.setCreateSymbols(false);
        grafik.getStyleClass().add("kart");
        grafik.setMinHeight(0);
        VBox.setVgrow(grafik, Priority.ALWAYS);
        return grafik;
    }
}
