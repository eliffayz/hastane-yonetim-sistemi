package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Hastane {

    private String hastaneAdi;
    private String adres;
    private String telefon;
    private int yatakKapasitesi;

    private final List<Hasta> hastalar;
    private boolean hastaYonetimAktarildi;

    public boolean isHastaYonetimAktarildi() { return hastaYonetimAktarildi; }
    public void setHastaYonetimAktarildi(boolean deger) { hastaYonetimAktarildi = deger; }

    // Kurgusal sistemdeki boş / sıfır kimlik numaraları gerçek kimlik sayılmaz.
    public static boolean gecerliHastaKimligi(String tc) {
        return tc != null && tc.trim().matches("[0-9]{11}")
                && !tc.trim().equals("00000000000");
    }

    public Hasta hastaKimlikAra(String tc) {
        if (!gecerliHastaKimligi(tc)) return null;
        return hastalar.stream()
                .filter(h -> h.getTcNo() != null && tc.trim().equals(h.getTcNo().trim()))
                .findFirst().orElse(null);
    }

    // Yalnızca başarısız işlemden geri dönmek için; nesne kimlikleri korunur.
    void hastaListesiniGeriYukle(List<Hasta> eski) {
        hastalar.clear();
        hastalar.addAll(eski);
    }

    // Constructor
    public Hastane(String hastaneAdi, String adres,
                   String telefon, int yatakKapasitesi) {

        setHastaneAdi(hastaneAdi);
        setAdres(adres);
        setTelefon(telefon);
        setYatakKapasitesi(yatakKapasitesi);

        this.hastalar = new ArrayList<>();
    }

    // Getter ve Setter metotlari
    public String getHastaneAdi() {
        return hastaneAdi;
    }

    public void setHastaneAdi(String hastaneAdi) {
        if (hastaneAdi == null || hastaneAdi.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Hastane adi bos olamaz!"
            );
        }
        this.hastaneAdi = hastaneAdi.trim();
    }

    public String getAdres() {
        return adres;
    }

    public void setAdres(String adres) {
        this.adres = adres;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public int getYatakKapasitesi() {
        return yatakKapasitesi;
    }

    public void setYatakKapasitesi(int yatakKapasitesi) {
        if (yatakKapasitesi < 0) {
            throw new IllegalArgumentException(
                    "Yatak kapasitesi negatif olamaz!"
            );
        }

        this.yatakKapasitesi = yatakKapasitesi;
    }

    // Hasta ekleme
    public void hastaEkle(Hasta hasta) {

        if (hasta == null) {
            throw new IllegalArgumentException(
                    "Hasta bilgisi bos olamaz!"
            );
        }

        if (hasta.getHastaNo() == null ||
                hasta.getHastaNo().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Hasta numarasi bos olamaz!"
            );
        }

        if (hastaAra(hasta.getHastaNo()) != null) {
            throw new IllegalArgumentException(
                    "Bu hasta zaten kayitli!"
            );
        }

        if (hastaKimlikAra(hasta.getTcNo()) != null) {
            throw new IllegalArgumentException("Bu kimlik numarasıyla kayıtlı hasta var!");
        }
        hastalar.add(hasta);
    }

    // Hasta numarasina gore arama
    public Hasta hastaAra(String hastaNo) {

        if (hastaNo == null) {
            return null;
        }

        for (Hasta hasta : hastalar) {
            if (hastaNo.trim().equalsIgnoreCase(
                    hasta.getHastaNo().trim())) {
                return hasta;
            }
        }

        return null;
    }

    // Hasta silme
    public boolean hastaSil(String hastaNo) {

        Hasta hasta = hastaAra(hastaNo);

        if (hasta != null) {
            return hastalar.remove(hasta);
        }

        return false;
    }

    // Hasta listesini getirme
    public List<Hasta> getHastalar() {
        return Collections.unmodifiableList(
                new ArrayList<>(hastalar)
        );
    }

    // Toplam hasta sayisi
    public int getToplamHastaSayisi() {
        return hastalar.size();
    }

    // Hastane bilgilerini guncelleme
    public void bilgiGuncelle(String hastaneAdi,
                              String adres,
                              String telefon,
                              int yatakKapasitesi) {

        setHastaneAdi(hastaneAdi);
        setAdres(adres);
        setTelefon(telefon);
        setYatakKapasitesi(yatakKapasitesi);
    }

    // Hastane bilgilerini gosterme
    public void bilgiGoster() {

        System.out.println("===== HASTANE BILGILERI =====");
        System.out.println("Hastane: " + hastaneAdi);
        System.out.println("Adres: " + adres);
        System.out.println("Telefon: " + telefon);
        System.out.println("Yatak Kapasitesi: " + yatakKapasitesi);
        System.out.println("Toplam Hasta: " + getToplamHastaSayisi());
    }
    public void verileriAktar(Hastane kaynak) {

        List<Hasta> yeniHastalar =
                new ArrayList<>(kaynak.getHastalar());

        bilgiGuncelle(
                kaynak.getHastaneAdi(),
                kaynak.getAdres(),
                kaynak.getTelefon(),
                kaynak.getYatakKapasitesi()
        );

        hastalar.clear();
        hastalar.addAll(yeniHastalar);
        hastaYonetimAktarildi = kaynak.isHastaYonetimAktarildi();
    }
}