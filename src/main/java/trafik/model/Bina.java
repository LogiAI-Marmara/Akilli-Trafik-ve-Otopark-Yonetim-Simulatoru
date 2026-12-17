package trafik.model;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Bir şeridin sağ kenarındaki bina. İnsanlar otopark tarafındaki arka kapısından girip çıkar; acil araçlar yol
 * tarafından çıkar ve görevleri bitince buraya döner (bu yüzden bir hedeftir).
 */
public class Bina implements Hedef {
    /** Binanın şerit boyunca uzunluğu. */
    public static final double GENISLIK = 76;
    /** Bina şerit ortasından bu kadar sağda başlar ve bu derinlikte uzanır. */
    public static final double YOLA_UZAKLIK = 13;
    public static final double DERINLIK = 40;

    private final BinaTuru tur;
    private final Serit serit;
    private final double konum;          // binanın ortasının şerit üzerindeki yeri; araçlar buradan çıkar
    private final List<Insan> iceridekiler = new ArrayList<>();
    private final LinkedList<AcilArac> cikisBekleyenler = new LinkedList<>();   // ilk gelen önce çıkar

    Bina(BinaTuru tur, Serit serit) {
        this.tur = tur;
        this.serit = serit;
        this.konum = serit.getUzunluk() / 2;
    }

    void girdiler(List<Insan> insanlar) {
        iceridekiler.addAll(insanlar);
    }

    void ciktilar(List<Insan> insanlar) {
        iceridekiler.removeAll(insanlar);
    }

    /** Acil araç göreve hazırdır; önündeki yol boşalınca çıkar. */
    void cikisBekle(AcilArac a) {
        cikisBekleyenler.add(a);
    }

    /** Çıkmayı bekleyen ilk acil araç; yoksa null. */
    AcilArac siradakiAcil() {
        return cikisBekleyenler.peekFirst();
    }

    void siradakiCikti() {
        cikisBekleyenler.removeFirst();
    }

    /** Binanın şerit boyunca başladığı konum. */
    public double alanBaslangici() {
        return konum - GENISLIK / 2;
    }

    /** İnsanların kullandığı kapı: yoldan uzaktaki kenarın ortası. */
    public Nokta getKapi() {
        return serit.kenarNoktasi(konum, YOLA_UZAKLIK + DERINLIK);
    }

    public Nokta getOrta() {
        return serit.kenarNoktasi(konum, YOLA_UZAKLIK + DERINLIK / 2);
    }

    @Override
    public String getAd() { return tur.getAd(); }
    @Override
    public Serit getSerit() { return serit; }
    @Override
    public double getSeritKonumu() { return konum; }
    @Override
    public boolean durulurMu() { return true; }
    public BinaTuru getTur() { return tur; }
    public List<Insan> getIceridekiler() { return iceridekiler; }
}
