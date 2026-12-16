package org.example;

public abstract class Kisi {

    private String ad;
    private String soyad;
    private String tcNo;
    private String telefon;

    public Kisi(String ad, String soyad,
                String tcNo, String telefon) {

        this.ad = ad;
        this.soyad = soyad;
        this.tcNo = tcNo;
        this.telefon = telefon;
    }

    public abstract void bilgiGoster();
}
