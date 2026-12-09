package simulator.model;

// Kavşaktaki trafik ışığının yönünü ve kalan yeşil süresini yönetir.
public class TrafikIsigi {
    private IsikKontrolcusu kontrolcu;
    private boolean kuzeyGuneyYesil;
    private int kalanSure;

    public TrafikIsigi(IsikKontrolcusu kontrolcu) {
        this.kontrolcu = kontrolcu;
        this.kuzeyGuneyYesil = true;
        this.kalanSure = kontrolcu.yesilSuresiBelirle(0, 0);
    }

    // Kalan süreyi 1 azaltır; 0 olunca yönü değiştirir ve yeni süreyi kontrolcüden alır.
    public void adimIlerle(int kgKuyruk, int dbKuyruk) {
        kalanSure--;
        if (kalanSure <= 0) {
            kuzeyGuneyYesil = !kuzeyGuneyYesil;
            if (kuzeyGuneyYesil) {
                kalanSure = kontrolcu.yesilSuresiBelirle(kgKuyruk, dbKuyruk);
            } else {
                kalanSure = kontrolcu.yesilSuresiBelirle(dbKuyruk, kgKuyruk);
            }
        }
    }

    public boolean kuzeyGuneyYesilMi() {
        return kuzeyGuneyYesil;
    }

    public int getKalanSure() {
        return kalanSure;
    }

    public IsikKontrolcusu getKontrolcu() {
        return kontrolcu;
    }
}
