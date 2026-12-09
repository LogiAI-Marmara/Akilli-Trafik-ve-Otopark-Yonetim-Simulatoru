package simulator.model;

public class SabitKontrolcu implements IsikKontrolcusu {
    private int sure;

    public SabitKontrolcu(int sure) {
        this.sure = sure;
    }

    public int yesilSuresiBelirle(int yesilOlacakKuyruk, int kirmiziOlacakKuyruk) {
        return sure;
    }

    public String ad() {
        return "Sabit";
    }
}
