package simulator.veri;

public class ParkKaydi {
    private String plaka;
    private String aracTipi;
    private String otopark;
    private int girisAdimi;
    private Integer cikisAdimi;
    private Double ucret;

    public ParkKaydi(String plaka, String aracTipi, String otopark, int girisAdimi, Integer cikisAdimi, Double ucret) {
        this.plaka = plaka;
        this.aracTipi = aracTipi;
        this.otopark = otopark;
        this.girisAdimi = girisAdimi;
        this.cikisAdimi = cikisAdimi;
        this.ucret = ucret;
    }

    public String getPlaka() {
        return plaka;
    }

    public String getAracTipi() {
        return aracTipi;
    }

    public String getOtopark() {
        return otopark;
    }

    public int getGirisAdimi() {
        return girisAdimi;
    }

    public Integer getCikisAdimi() {
        return cikisAdimi;
    }

    public Double getUcret() {
        return ucret;
    }
}
