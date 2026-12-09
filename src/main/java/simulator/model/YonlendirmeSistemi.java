package simulator.model;

import java.util.ArrayList;

public class YonlendirmeSistemi {

    // Boş yeri olanlar arasından doluluk oranı en düşük otoparkı seçer; hepsi doluysa null döner.
    public Otopark otoparkSec(ArrayList<Otopark> otoparklar) {
        Otopark secilen = null;
        double enDusukOran = 0;
        for (int i = 0; i < otoparklar.size(); i++) {
            Otopark otopark = otoparklar.get(i);
            if (!otopark.bosYerVarMi()) {
                continue;
            }
            double oran = (double) otopark.doluYerSayisi() / otopark.getKapasite();
            if (secilen == null || oran < enDusukOran) {
                secilen = otopark;
                enDusukOran = oran;
            }
        }
        return secilen;
    }
}
