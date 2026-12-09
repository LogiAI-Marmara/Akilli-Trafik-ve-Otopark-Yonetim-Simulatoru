package simulator.model;

public class ParkYeri {
    private int no;
    private Arac arac;

    public ParkYeri(int no) {
        this.no = no;
        this.arac = null;
    }

    public boolean bosMu() {
        return arac == null;
    }

    public void aracYerlestir(Arac a) {
        if (arac != null) {
            throw new IllegalStateException("Park yeri " + no + " dolu.");
        }
        arac = a;
    }

    public Arac aracCikar() {
        Arac cikan = arac;
        arac = null;
        return cikan;
    }

    public Arac getArac() {
        return arac;
    }

    public int getNo() {
        return no;
    }
}
