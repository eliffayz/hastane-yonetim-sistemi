package org.example;

public class Personel extends Kisi {

    private String personelNo;
    private String departman;
    private String vardiya;
    private double maas;
    private boolean musait;

    // Constructor
    public Personel(String ad, String soyad,
                    String tcNo, String telefon,
                    String personelNo, String departman,
                    String vardiya, double maas) {

        super(ad, soyad, tcNo, telefon);

        this.personelNo = personelNo;
        this.departman = departman;
        this.vardiya = vardiya;
        setMaas(maas);
        this.musait = true;
    }

    // Getter ve Setter metotlari

    public String getPersonelNo() {
        return personelNo;
    }

    public void setPersonelNo(String personelNo) {
        this.personelNo = personelNo;
    }

    public String getDepartman() {
        return departman;
    }

    public void setDepartman(String departman) {
        this.departman = departman;
    }

    public String getVardiya() {
        return vardiya;
    }

    public void setVardiya(String vardiya) {
        this.vardiya = vardiya;
    }

    public double getMaas() {
        return maas;
    }

    public void setMaas(double maas) {
        if (!Double.isFinite(maas) || maas < 0) {
            throw new IllegalArgumentException(
                    "Maas gecerli bir pozitif deger olmalidir.");
        }

        this.maas = maas;
    }

    public boolean isMusait() {
        return musait;
    }

    public void setMusait(boolean musait) {
        this.musait = musait;
    }

    // Musaitlik durumunu degistirme
    public void musaitlikDegistir() {
        this.musait = !this.musait;
    }

    // Musaitlik durumunu metin olarak getirme
    public String getMusaitlikDurumu() {
        return musait ? "Musait" : "Mesgul";
    }

    // Vardiya degistirme
    public void vardiyaDegistir(String yeniVardiya) {
        setVardiya(yeniVardiya);
    }

    // Kisi sinifindaki soyut metodun uygulanmasi
    @Override
    public void bilgiGoster() {
        System.out.println("Ad Soyad: " + getAdSoyad());
        System.out.println("TC No: " + getTcNo());
        System.out.println("Telefon: " + getTelefon());
        System.out.println("Personel No: " + personelNo);
        System.out.println("Departman: " + departman);
        System.out.println("Vardiya: " + vardiya);
        System.out.println("Maas: " + maas);
        System.out.println("Durum: " + getMusaitlikDurumu());
    }
}