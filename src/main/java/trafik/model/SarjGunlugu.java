package trafik.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Elektrikli araçların şarj harcamaları. Günlük, haftalık ve aylık rapor bu listeden çıkarılır. */
public class SarjGunlugu {
    // shortcut: bütün kayıtlar bellekte durur; simülasyon takvimde aylarca çalışacaksa eskiler silinmeli
    private final List<SarjKaydi> kayitlar = new ArrayList<>();

    public void ekle(SarjKaydi k) {
        kayitlar.add(k);
    }

    /** sure anını içeren dönemdeki kayıtlar, en yenisi başta. */
    public List<SarjKaydi> donemdekiler(Donem donem, double sure) {
        LocalDateTime simdi = Takvim.an(sure);
        List<SarjKaydi> sonuc = new ArrayList<>();
        for (int i = kayitlar.size() - 1; i >= 0; i--) {
            if (donem.icindeMi(Takvim.an(kayitlar.get(i).getZaman()), simdi)) {
                sonuc.add(kayitlar.get(i));
            }
        }
        return sonuc;
    }

    /** Dönemin her dilimindeki (saat ya da gün) toplam harcama (₺). */
    public double[] dilimToplamlari(Donem donem, double sure) {
        double[] toplamlar = new double[donem.dilimSayisi(Takvim.an(sure))];
        for (SarjKaydi k : donemdekiler(donem, sure)) {
            toplamlar[donem.dilim(Takvim.an(k.getZaman()))] += k.getTutar();
        }
        return toplamlar;
    }

    public List<SarjKaydi> getKayitlar() { return kayitlar; }
}
