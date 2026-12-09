package simulator.veri;

import java.util.ArrayList;
import simulator.model.Arac;
import simulator.model.Ayarlar;
import simulator.model.SimulasyonSonucu;

// ISKELET (Kisi 2)
public class VeritabaniYoneticisi {
    public VeritabaniYoneticisi(String dosyaYolu) throws VeriErisimException {
    }

    public int simulasyonKaydet(SimulasyonSonucu s, Ayarlar a) throws VeriErisimException {
        return 0;
    }

    public void parkKayitlariniKaydet(int simulasyonId, ArrayList<Arac> araclar) throws VeriErisimException {
    }

    public ArrayList<SimulasyonSonucu> gecmisiGetir() throws VeriErisimException {
        return new ArrayList<SimulasyonSonucu>();
    }

    public ArrayList<ParkKaydi> parkKayitlariniGetir(int simulasyonId) throws VeriErisimException {
        return new ArrayList<ParkKaydi>();
    }

    public void ayarlariKaydet(Ayarlar a) throws VeriErisimException {
    }

    public Ayarlar sonAyarlariGetir() throws VeriErisimException {
        return null;
    }

    public void kapat() {
    }
}
