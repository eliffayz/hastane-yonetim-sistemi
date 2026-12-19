package org.example;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AcilKayit {

    public enum Oncelik {
        KIRMIZI, SARI, YESIL
    }

    public enum Durum {
        BEKLIYOR, TEDAVIDE, TAMAMLANDI, IPTAL
    }

    private final String kayitNo;
    private final Hasta hasta;
    private String sikayet;
    private Oncelik oncelik;
    private String doktorNo;
    private Durum durum;
    private final LocalDateTime kayitZamani;

    // Normal constructor
    public AcilKayit(String kayitNo, Hasta hasta,
                     String sikayet, Oncelik oncelik) {
        this(kayitNo, hasta, sikayet, oncelik,
                LocalDateTime.now());
    }

    // Tarihli constructor
    public AcilKayit(String kayitNo, Hasta hasta,
                     String sikayet, Oncelik oncelik,
                     LocalDateTime kayitZamani) {

        if (kayitNo == null || kayitNo.isBlank()) {
            throw new IllegalArgumentException(
                    "Kayit numarasi bos olamaz!");
        }

        if (hasta == null) {
            throw new IllegalArgumentException(
                    "Hasta secilmelidir!");
        }

        if (kayitZamani == null) {
            throw new IllegalArgumentException(
                    "Kayit zamani bos olamaz!");
        }

        this.kayitNo = kayitNo;
        this.hasta = hasta;
        setSikayet(sikayet);
        setOncelik(oncelik);

        this.durum = Durum.BEKLIYOR;
        this.kayitZamani = kayitZamani;
    }

    // Getter metotlari

    public String getKayitNo() {
        return kayitNo;
    }

    public Hasta getHasta() {
        return hasta;
    }

    public String getSikayet() {
        return sikayet;
    }

    public Oncelik getOncelik() {
        return oncelik;
    }

    public String getDoktorNo() {
        return doktorNo;
    }

    public Durum getDurum() {
        return durum;
    }

    public LocalDateTime getKayitZamani() {
        return kayitZamani;
    }

    // Setter metotlari

    public void setSikayet(String sikayet) {
        if (sikayet == null || sikayet.isBlank()) {
            throw new IllegalArgumentException(
                    "Sikayet bos olamaz!");
        }

        this.sikayet = sikayet;
    }

    public void setOncelik(Oncelik oncelik) {
        if (oncelik == null) {
            throw new IllegalArgumentException(
                    "Oncelik seviyesi secilmelidir!");
        }

        this.oncelik = oncelik;
    }

    // Doktor atama

    public void doktorAta(String doktorNo) {

        if (durum == Durum.TAMAMLANDI ||
                durum == Durum.IPTAL) {
            throw new IllegalStateException(
                    "Kapali kayda doktor atanamaz!");
        }

        if (doktorNo == null || doktorNo.isBlank()) {
            throw new IllegalArgumentException(
                    "Doktor numarasi bos olamaz!");
        }

        this.doktorNo = doktorNo;
    }

    // Tedavi baslatma

    public void tedaviBaslat() {

        if (durum != Durum.BEKLIYOR) {
            throw new IllegalStateException(
                    "Hasta bekleme durumunda degil!");
        }

        if (doktorNo == null) {
            throw new IllegalStateException(
                    "Once doktor atanmalidir!");
        }

        durum = Durum.TEDAVIDE;
    }

    // Tedavi tamamlama

    public void tedaviTamamla() {

        if (durum != Durum.TEDAVIDE) {
            throw new IllegalStateException(
                    "Hasta tedavi durumunda degil!");
        }

        durum = Durum.TAMAMLANDI;
    }

    // Kayit iptal etme

    public void kayitIptalEt() {

        if (durum != Durum.BEKLIYOR) {
            throw new IllegalStateException(
                    "Sadece bekleyen kayit iptal edilebilir!");
        }

        durum = Durum.IPTAL;
    }

    // Kayit bilgilerini gosterme

    public void bilgiGoster() {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        System.out.println("Ac il Kayit No: " + kayitNo);
        System.out.println("Hasta No: " + hasta.getHastaNo());
        System.out.println("Hasta: " + hasta.getAdSoyad());
        System.out.println("Sikayet: " + sikayet);
        System.out.println("Oncelik: " + oncelik);

        System.out.println("Doktor No: " +
                (doktorNo == null ? "Atanmadi" : doktorNo));

        System.out.println("Durum: " + durum);

        System.out.println("Kayit Zamani: " +
                kayitZamani.format(formatter));
    }
}