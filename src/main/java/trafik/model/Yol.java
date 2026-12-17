package trafik.model;

/** İki düğüm arasındaki çift yönlü yol: her yöne bir şerit. Kullanıcı kapatabilir ya da süreli yol çalışması başlatabilir. */
public class Yol {
    private final Dugum a;
    private final Dugum b;
    private final Serit gidis;   // a -> b
    private final Serit donus;   // b -> a
    private boolean kapali = false;
    private double calismaKalanSure = 0;   // 0 ise yol çalışması yok

    public Yol(Dugum a, Dugum b) {
        this.a = a;
        this.b = b;
        this.gidis = new Serit(this, a, b);
        this.donus = new Serit(this, b, a);
    }

    /** Nokta bu yolun orta çizgisine ne kadar uzak? (fareyle tıklanan yolu bulmak için) */
    public double noktayaUzaklik(Nokta p) {
        Nokta p1 = a.getKonum();
        Nokta p2 = b.getKonum();
        double dx = p2.getX() - p1.getX();
        double dy = p2.getY() - p1.getY();
        // p'nin doğru parçası üzerindeki izdüşümü, uçlara sıkıştırılmış
        double t = ((p.getX() - p1.getX()) * dx + (p.getY() - p1.getY()) * dy) / (dx * dx + dy * dy);
        t = Math.max(0, Math.min(1, t));
        return p.uzaklik(p1.arasinda(p2, t));
    }

    public String getAd() { return a.getAd() + "-" + b.getAd(); }
    public Dugum getA() { return a; }
    public Dugum getB() { return b; }
    public Serit getGidis() { return gidis; }
    public Serit getDonus() { return donus; }
    public double getCalismaKalanSure() { return calismaKalanSure; }
    public boolean isCalismaVar() { return calismaKalanSure > 0; }
    /** Yol çalışması da yolu kapatır; araçlar ikisinde de aynı şekilde başka yoldan gider. */
    public boolean isKapali() { return kapali || isCalismaVar(); }

    /** Yolu kapatır ya da açar; açılırsa yol çalışması da biter. */
    public void setKapali(boolean kapali) {
        this.kapali = kapali;
        calismaKalanSure = 0;
    }

    void calismaBaslat(double sure) {
        calismaKalanSure = sure;
    }

    /** Çalışmayı dt saniye ilerletir; bu adımda bittiyse true. */
    boolean calismayiIlerlet(double dt) {
        if (!isCalismaVar()) {
            return false;
        }
        calismaKalanSure -= dt;
        return !isCalismaVar();
    }

    @Override
    public String toString() { return getAd(); }
}
