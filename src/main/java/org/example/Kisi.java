
package org.example;

public abstract class Kisi {

    private String ad;
    private String soyad;
    private String tcNo;
    private String telefon;

    // Constructor
    public Kisi(String ad, String soyad,
                String tcNo, String telefon) {
        this.ad = ad;
        this.soyad = soyad;
        this.tcNo = tcNo;
        this.telefon = telefon;
    }

    // Getter ve Setter metotlari

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = soyad;
    }

    public String getTcNo() {
        return tcNo;
    }

    public void setTcNo(String tcNo) {
        this.tcNo = tcNo;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    // Ortak metot
    public String getAdSoyad() {
        return ad + " " + soyad;
    }

    // Soyut metot
    public abstract void bilgiGoster();
}
