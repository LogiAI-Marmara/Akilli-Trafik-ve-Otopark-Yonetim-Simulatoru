package simulator.model;

// ISKELET (Kisi 1): govdeleri Kisi 1 yazacak.
public class TrafikIsigi {
    private IsikKontrolcusu kontrolcu;

    public TrafikIsigi(IsikKontrolcusu kontrolcu) {
        this.kontrolcu = kontrolcu;
    }

    public void adimIlerle(int kgKuyruk, int dbKuyruk) {
    }

    public boolean kuzeyGuneyYesilMi() {
        return true;
    }

    public int getKalanSure() {
        return 0;
    }

    public IsikKontrolcusu getKontrolcu() {
        return kontrolcu;
    }
}
