package simulator.model;

// Trafik ışığının yeşil kalma süresine karar veren arayüz.
public interface IsikKontrolcusu {
    int yesilSuresiBelirle(int yesilOlacakKuyruk, int kirmiziOlacakKuyruk);

    String ad();
}
