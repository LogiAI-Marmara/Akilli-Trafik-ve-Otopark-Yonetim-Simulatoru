package simulator.model;

// Yeşil olacak yönün kuyruk uzunluğuna göre yeşil süresini belirleyen kontrolcü.
public class AkilliKontrolcu implements IsikKontrolcusu {
    private int minSure;
    private int maxSure;

    public AkilliKontrolcu(int minSure, int maxSure) {
        this.minSure = minSure;
        this.maxSure = maxSure;
    }

    @Override
    public int yesilSuresiBelirle(int yesilOlacakKuyruk, int kirmiziOlacakKuyruk) {
        int sure = minSure + yesilOlacakKuyruk / 2;
        if (sure < minSure) {
            sure = minSure;
        }
        if (sure > maxSure) {
            sure = maxSure;
        }
        return sure;
    }

    @Override
    public String ad() {
        return "Akıllı";
    }

    public int getMinSure() {
        return minSure;
    }

    public int getMaxSure() {
        return maxSure;
    }
}
