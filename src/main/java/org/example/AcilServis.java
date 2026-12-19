package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

public class AcilServis {

    private final ArrayList<AcilKayit> kayitlar;

    // Constructor
    public AcilServis() {
        kayitlar = new ArrayList<>();
    }

    // Yeni acil kayit ekleme
    public void kayitEkle(AcilKayit kayit) {

        if (kayit == null) {
            throw new IllegalArgumentException(
                    "Kayit bos olamaz!");
        }

        for (AcilKayit mevcut : kayitlar) {

            if (mevcut.getKayitNo().equals(kayit.getKayitNo())) {
                throw new IllegalArgumentException(
                        "Bu kayit numarasi zaten mevcut!");
            }

            boolean ayniHasta = java.util.Objects.equals(
                    mevcut.getHasta().getHastaNo(),
                    kayit.getHasta().getHastaNo());

            boolean aktifKayit =
                    mevcut.getDurum() == AcilKayit.Durum.BEKLIYOR ||
                            mevcut.getDurum() == AcilKayit.Durum.TEDAVIDE;

            if (ayniHasta && aktifKayit) {
                throw new IllegalStateException(
                        "Hastanin aktif acil kaydi bulunuyor!");
            }
        }

        kayitlar.add(kayit);
    }

    // Overloading - Hasta bilgileriyle kayit olusturma
    public AcilKayit kayitEkle(String kayitNo, Hasta hasta,
                               String sikayet,
                               AcilKayit.Oncelik oncelik) {

        AcilKayit kayit = new AcilKayit(
                kayitNo, hasta, sikayet, oncelik);

        kayitEkle(kayit);

        return kayit;
    }

    // Kayit numarasina gore hasta arama
    public AcilKayit kayitBul(String kayitNo) {

        for (AcilKayit kayit : kayitlar) {

            if (kayit.getKayitNo().equals(kayitNo)) {
                return kayit;
            }
        }

        throw new NoSuchElementException(
                "Acil hasta kaydi bulunamadi!");
    }

    // Doktor atama
    public void doktorAta(String kayitNo, String doktorNo) {
        kayitBul(kayitNo).doktorAta(doktorNo);
    }

    // Tedavi baslatma
    public void tedaviBaslat(String kayitNo) {
        kayitBul(kayitNo).tedaviBaslat();
    }

    // Tedavi tamamlama
    public void tedaviTamamla(String kayitNo) {
        kayitBul(kayitNo).tedaviTamamla();
    }

    // Kayit iptal etme
    public void kayitIptalEt(String kayitNo) {
        kayitBul(kayitNo).kayitIptalEt();
    }

    // Butun kayitlari getirme
    public List<AcilKayit> getKayitlar() {
        return new ArrayList<>(kayitlar);
    }

    // Duruma gore listeleme
    public List<AcilKayit> durumaGoreListele(
            AcilKayit.Durum durum) {

        List<AcilKayit> sonuc = new ArrayList<>();

        for (AcilKayit kayit : kayitlar) {

            if (kayit.getDurum() == durum) {
                sonuc.add(kayit);
            }
        }

        return sonuc;
    }

    // Bekleyen hastalari oncelige gore siralama
    public List<AcilKayit> bekleyenHastalar() {

        List<AcilKayit> bekleyenler =
                durumaGoreListele(AcilKayit.Durum.BEKLIYOR);

        bekleyenler.sort(
                Comparator.comparing(AcilKayit::getOncelik)
                        .thenComparing(AcilKayit::getKayitZamani)
        );

        return bekleyenler;
    }

    // Toplam kayit sayisi
    public int getToplamKayitSayisi() {
        return kayitlar.size();
    }

    // Bekleyen hasta sayisi
    public int getBekleyenHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.BEKLIYOR).size();
    }

    // Tedavideki hasta sayisi
    public int getTedavidekiHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.TEDAVIDE).size();
    }

    // Tamamlanan tedavi sayisi
    public int getTamamlananHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.TAMAMLANDI).size();
    }

    // Iptal edilen kayit sayisi
    public int getIptalKayitSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.IPTAL).size();
    }

    // Acil servis istatistiklerini gosterme
    public void istatistikGoster() {

        System.out.println("=== ACIL SERVIS ISTATISTIKLERI ===");
        System.out.println("Toplam kayit: " + getToplamKayitSayisi());
        System.out.println("Bekleyen hasta: " + getBekleyenHastaSayisi());
        System.out.println("Tedavideki hasta: " + getTedavidekiHastaSayisi());
        System.out.println("Tamamlanan: " + getTamamlananHastaSayisi());
        System.out.println("Iptal edilen: " + getIptalKayitSayisi());
    }

    // ACIL_V4_SERVIS_ISLEMLERI
    private AcilKayit cikisKaydiBul(String kayitNo) {
        return getKayitlar().stream()
                .filter(k -> k.getKayitNo().equals(kayitNo))
                .findFirst()
                .orElseThrow(() -> new java.util.NoSuchElementException("Acil kayıt bulunamadı."));
    }

    public void kayitGuncelle(String kayitNo, String sikayet, AcilKayit.Oncelik oncelik) {
        cikisKaydiBul(kayitNo).kayitGuncelle(sikayet, oncelik);
    }

    public void taburcuEt(String kayitNo) {
        cikisKaydiBul(kayitNo).taburcuEt();
    }

    public void sevkEt(String kayitNo, String hedef) {
        cikisKaydiBul(kayitNo).sevkEt(hedef);
    }

}