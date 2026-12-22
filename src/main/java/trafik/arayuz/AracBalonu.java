package trafik.arayuz;

import java.util.List;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import trafik.model.Arac;
import trafik.model.ElektrikliOtomobil;
import trafik.model.Otomobil;
import trafik.model.Insan;
import trafik.model.Otopark;
import trafik.model.SehirGirisi;
import trafik.model.Ziyaret;

/** Seçili aracın bilgi balonu: nereye gidiyor, ne yapıyor, ne kadar bekledi. Yerini SecimKutusu belirler. */
class AracBalonu extends VBox {
    private final Label baslik = new Label();
    private final Label bilgi = new Label();
    private final Button hedefDugmesi = new Button("Hedefini değiştir");

    /** hedefSec: "Hedefini değiştir" düğmesine basılınca yapılacak iş. */
    AracBalonu(Runnable hedefSec) {
        super(4);
        getStyleClass().add("balon");
        baslik.getStyleClass().add("balon-baslik");
        hedefDugmesi.getStyleClass().add("dugme");
        hedefDugmesi.setOnAction(e -> hedefSec.run());
        // düğme gizliyken balonda yer kaplamasın
        hedefDugmesi.managedProperty().bind(hedefDugmesi.visibleProperty());
        getChildren().addAll(baslik, bilgi, hedefDugmesi);
        // yalnızca insan seçiliyken balon gizlidir, yer de kaplamaz
        managedProperty().bind(visibleProperty());
    }

    /** Aracın bilgilerini yazar. hedefiDegisebilir: "Hedefini değiştir" düğmesi görünsün mü? */
    void guncelle(Arac a, boolean hedefiDegisebilir) {
        hedefDugmesi.setVisible(hedefiDegisebilir);
        baslik.setText(a + (a.isEngelli() ? "  (engelli aracı)" : ""));
        bilgi.setText("Hedef: " + hedefYazisi(a) + "\nDurum: " + durumYazisi(a)
                + String.format("\nBekleme: %.0f sn", a.getBeklemeSuresi())
                + String.format("\nFren mesafesi: %.0f birim", a.durmaMesafesi())
                + bataryaYazisi(a) + bakiyeYazisi(a) + inenlerYazisi(a));
    }

    /** Park edip inenler varsa nerede oldukları; araçtakiler zaten profil kartlarında görünür. */
    private static String inenlerYazisi(Arac a) {
        Ziyaret z = a.getZiyaret();
        if (z == null) {
            return "";
        }
        return switch (z.getAsama()) {
            case BINAYA_GIDIYOR -> "\n" + z.getBina().getAd() + " yolunda:" + adlar(z.getInsanlar());
            case BINADA -> "\n" + z.getBina().getAd() + " içinde:" + adlar(z.getInsanlar());
            case ARACA_DONUYOR -> "\nAraca dönüyor:" + adlar(z.getInsanlar());
            case BITTI -> "";
        };
    }

    /** Her ad kendi satırında. */
    private static String adlar(List<Insan> insanlar) {
        String yazi = "";
        for (Insan i : insanlar) {
            yazi += "\n   " + i.getAd();
        }
        return yazi;
    }

    private static String bakiyeYazisi(Arac a) {
        return a instanceof Otomobil o ? String.format("\nBakiye: %.0f ₺", o.getBakiye()) : "";
    }

    private static String bataryaYazisi(Arac a) {
        if (a instanceof ElektrikliOtomobil e) {
            return String.format("\nBatarya: %%%.0f%s", 100 * e.doluluk(), a.sarjIstiyorMu() ? " (şarj yeri istiyor)" : "");
        }
        return "";
    }

    private static String hedefYazisi(Arac a) {
        String ad = a.getHedef().getAd();
        if (a.getHedef() instanceof Otopark) {
            return ad + " otoparkı";
        }
        return a.getHedef() instanceof SehirGirisi ? ad + " çıkışı" : ad;
    }

    private static String durumYazisi(Arac a) {
        return switch (a.getDurum()) {
            case YOLDA -> yoldaYazisi(a);
            case PARKA_GIRIYOR -> "otoparka giriyor";
            case PARKTA -> katYazisi(a) + (a.getParkKalanSure() > 0
                    ? String.format(", %.0f sn sonra çıkacak", a.getParkKalanSure()) : ", yolcularını bekliyor");
            case PARKTAN_CIKIYOR -> "otoparktan çıkıyor";
            case AYRILDI -> "şehirden ayrıldı";
        };
    }

    private static String katYazisi(Arac a) {
        Otopark o = a.getHedefOtopark();
        return Otopark.katAdi(o.katNo(o.yerIndeksi(a))) + "ta park etti";
    }

    private static String yoldaYazisi(Arac a) {
        if (a.isKazali()) {
            return "kaza yaptı, " + (a.getSerit().getKaza().mudahaleBittiMi() ? "çekici bekliyor" : "ekip bekliyor");
        }
        String hareket = a.getHiz() < Arac.BEKLEME_HIZI ? "bekliyor" : String.format("yolda, %.0f birim/sn", a.getHiz());
        if (a.isKenarda()) {
            return hareket + ", acil araca yol veriyor";
        }
        if (a.isParkEtmekIstiyor()) {
            return hareket + (a.getHedefOtopark() == null ? ", park yeri arıyor" : ", park edecek");
        }
        return hareket;
    }
}
