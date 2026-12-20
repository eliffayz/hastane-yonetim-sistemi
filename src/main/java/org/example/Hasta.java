
package org.example;

import java.time.LocalDateTime;

public class Hasta extends Kisi {

    private String hastaNo;
    private int yas;
    private String kanGrubu;
    private String hastalikBilgisi;
    private final LocalDateTime kayitTarihi;
    // Hasta Yönetimi'ne ait ek kayıtlar; ortak hasta numarasıyla saklanır.
    private final java.util.Map<String, String> hastaYonetimBilgileri =
            new java.util.LinkedHashMap<>();

    public java.util.Map<String, String> getHastaYonetimBilgileri() {
        return java.util.Map.copyOf(hastaYonetimBilgileri);
    }

    public void setHastaYonetimBilgileri(java.util.Map<String, String> bilgiler) {
        java.util.Map<String, String> kopya = java.util.Map.copyOf(bilgiler);
        hastaYonetimBilgileri.clear();
        hastaYonetimBilgileri.putAll(kopya);
    }

    // Constructor
    public Hasta(String ad, String soyad,
                 String tcNo, String telefon,
                 String hastaNo, int yas,
                 String kanGrubu, String hastalikBilgisi) {

        this(ad, soyad, tcNo, telefon, hastaNo, yas,
                kanGrubu, hastalikBilgisi, LocalDateTime.now());
    }

    // Kayit tarihi belirtilen constructor
    public Hasta(String ad, String soyad,
                 String tcNo, String telefon,
                 String hastaNo, int yas,
                 String kanGrubu, String hastalikBilgisi,
                 LocalDateTime kayitTarihi) {

        super(ad, soyad, tcNo, telefon);

        if (kayitTarihi == null) {
            throw new IllegalArgumentException(
                    "Kayit tarihi bos olamaz!");
        }

        this.hastaNo = hastaNo;
        setYas(yas);
        this.kanGrubu = kanGrubu;
        this.hastalikBilgisi = hastalikBilgisi;
        this.kayitTarihi = kayitTarihi;
    }

    public LocalDateTime getKayitTarihi() {
        return kayitTarihi;
    }

    // Getter ve Setter metotlari

    public String getHastaNo() {
        return hastaNo;
    }

    public void setHastaNo(String hastaNo) {
        this.hastaNo = hastaNo;
    }

    public int getYas() {
        return yas;
    }

    public void setYas(int yas) {
        if (yas < 0 || yas > 120) {
            throw new IllegalArgumentException(
                    "Gecersiz yas bilgisi!"
            );
        }
        this.yas = yas;
    }

    public String getKanGrubu() {
        return kanGrubu;
    }

    public void setKanGrubu(String kanGrubu) {
        this.kanGrubu = kanGrubu;
    }

    public String getHastalikBilgisi() {
        return hastalikBilgisi;
    }

    public void setHastalikBilgisi(String hastalikBilgisi) {
        this.hastalikBilgisi = hastalikBilgisi;
    }

    // Override edilen metot
    @Override
    public void bilgiGoster() {
        System.out.println("Hasta No: " + hastaNo);
        System.out.println("Ad Soyad: " + getAdSoyad());
        System.out.println("TC No: " + getTcNo());
        System.out.println("Telefon: " + getTelefon());
        System.out.println("Yas: " + yas);
        System.out.println("Kan Grubu: " + kanGrubu);
        System.out.println("Hastalik: " + hastalikBilgisi);
    }
}
