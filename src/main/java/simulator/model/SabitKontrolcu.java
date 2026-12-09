package simulator.model;

// Kuyruk uzunluğuna bakmadan her zaman sabit bir yeşil süresi döndüren kontrolcü.
public class SabitKontrolcu implements IsikKontrolcusu {
    private int sure;

    public SabitKontrolcu(int sure) {
        this.sure = sure;
    }

    @Override
    public int yesilSuresiBelirle(int yesilOlacakKuyruk, int kirmiziOlacakKuyruk) {
        return sure;
    }

    @Override
    public String ad() {
        return "Sabit";
    }
}
